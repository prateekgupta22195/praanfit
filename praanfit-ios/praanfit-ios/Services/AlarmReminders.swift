import AlarmKit
import AppIntents
import Foundation
import SwiftUI

/// "Full screen" reminders, using system alarms. They exist from iOS 26; earlier versions only
/// get notifications.
@MainActor
enum AlarmReminders {
    static var isSupported: Bool {
        if #available(iOS 26.0, *) { return true }
        return false
    }

    static var isAuthorized: Bool {
        if #available(iOS 26.0, *) { return AlarmManager.shared.authorizationState == .authorized }
        return false
    }

    static var isDenied: Bool {
        if #available(iOS 26.0, *) { return AlarmManager.shared.authorizationState == .denied }
        return false
    }

    static func requestAuthorization() async {
        if #available(iOS 26.0, *) { _ = try? await AlarmManager.shared.requestAuthorization() }
    }

    /// Replaces the repeating alarms. Returns the slots that could not be scheduled.
    static func replace(with plan: [ReminderType: [Int]]) async -> [ReminderType: [Int]] {
        guard #available(iOS 26.0, *) else { return plan }

        // Left alone when nothing changed, so a ringing alarm isn't cut off by opening the app.
        let signature = plan.sorted { $0.key.rawValue < $1.key.rawValue }
            .map { "\($0.key.rawValue):\($0.value)" }
            .joined(separator: ";")
        let saved = UserDefaults.standard.stringArray(forKey: Keys.ids) ?? []
        let existing = Set(((try? AlarmManager.shared.alarms) ?? []).map(\.id.uuidString))
        if signature == UserDefaults.standard.string(forKey: Keys.signature), saved.allSatisfy(existing.contains) {
            return [:]
        }

        for id in saved.compactMap(UUID.init) { try? AlarmManager.shared.cancel(id: id) }

        var ids: [String] = []
        var failed: [ReminderType: [Int]] = [:]
        for (type, slots) in plan {
            for minute in slots {
                let id = UUID()
                let time = Alarm.Schedule.Relative.Time(hour: minute / 60, minute: minute % 60)
                let everyDay: [Locale.Weekday] = [.monday, .tuesday, .wednesday, .thursday, .friday, .saturday, .sunday]
                let schedule = Alarm.Schedule.relative(.init(time: time, repeats: .weekly(everyDay)))
                do {
                    try await add(id: id, type: type, schedule: schedule)
                    ids.append(id.uuidString)
                } catch {
                    failed[type, default: []].append(minute)
                }
            }
        }
        UserDefaults.standard.set(ids, forKey: Keys.ids)
        // Not remembered after a failure, so the next sync tries again.
        UserDefaults.standard.set(failed.isEmpty ? signature : nil, forKey: Keys.signature)
        return failed
    }

    static func cancelSnooze(_ type: ReminderType) {
        guard #available(iOS 26.0, *),
              let id = UserDefaults.standard.string(forKey: Keys.snooze(type)).flatMap(UUID.init)
        else { return }
        try? AlarmManager.shared.cancel(id: id)
        UserDefaults.standard.removeObject(forKey: Keys.snooze(type))
    }

    @available(iOS 26.0, *)
    static func snooze(_ type: ReminderType) async {
        cancelSnooze(type)
        let id = UUID()
        let date = Date().addingTimeInterval(TimeInterval(ReminderScheduler.snoozeMinutes * 60))
        do {
            try await add(id: id, type: type, schedule: .fixed(date))
            UserDefaults.standard.set(id.uuidString, forKey: Keys.snooze(type))
        } catch {
            await ReminderScheduler.snooze(type)
        }
    }

    @available(iOS 26.0, *)
    private static func add(id: UUID, type: ReminderType, schedule: Alarm.Schedule) async throws {
        let attributes = AlarmAttributes<ReminderAlarmMetadata>(
            presentation: AlarmPresentation(alert: alert(for: type)),
            tintColor: .green
        )
        let configuration = AlarmManager.AlarmConfiguration<ReminderAlarmMetadata>.alarm(
            schedule: schedule,
            attributes: attributes,
            secondaryIntent: SnoozeReminderIntent(alarmID: id.uuidString, type: type.rawValue)
        )
        _ = try await AlarmManager.shared.schedule(id: id, configuration: configuration)
    }

    /// The system adds the stop button itself from iOS 26.1.
    @available(iOS 26.0, *)
    private static func alert(for type: ReminderType) -> AlarmPresentation.Alert {
        let title = LocalizedStringResource(stringLiteral: type.title)
        let snooze = AlarmButton(
            text: LocalizedStringResource(stringLiteral: "Snooze \(ReminderScheduler.snoozeMinutes) min"),
            textColor: .white,
            systemImageName: "zzz"
        )
        if #available(iOS 26.1, *) {
            return AlarmPresentation.Alert(title: title, secondaryButton: snooze, secondaryButtonBehavior: .custom)
        }
        return AlarmPresentation.Alert(
            title: title,
            stopButton: AlarmButton(text: "Done", textColor: .white, systemImageName: "checkmark"),
            secondaryButton: snooze,
            secondaryButtonBehavior: .custom
        )
    }

    private enum Keys {
        static let ids = "alarm.ids"
        static let signature = "alarm.signature"
        static func snooze(_ type: ReminderType) -> String { "alarm.snooze.\(type.rawValue)" }
    }
}

@available(iOS 26.0, *)
struct ReminderAlarmMetadata: AlarmMetadata {}

@available(iOS 26.0, *)
struct SnoozeReminderIntent: LiveActivityIntent {
    static var title: LocalizedStringResource = "Snooze reminder"
    static var isDiscoverable: Bool = false

    @Parameter(title: "Alarm")
    var alarmID: String

    @Parameter(title: "Reminder")
    var type: String

    init() {}

    init(alarmID: String, type: String) {
        self.alarmID = alarmID
        self.type = type
    }

    @MainActor
    func perform() async throws -> some IntentResult {
        if let id = UUID(uuidString: alarmID) { try? AlarmManager.shared.stop(id: id) }
        if let reminder = ReminderType(rawValue: type) { await AlarmReminders.snooze(reminder) }
        return .result()
    }
}
