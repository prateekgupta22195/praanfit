import Foundation
import UserNotifications

/// Brings the pending notifications (and alarms) in line with the saved settings.
@MainActor
enum ReminderScheduler {
    static let snoozeMinutes = 10
    static let category = "REMINDER"
    static let snoozeAction = "SNOOZE"
    static let typeKey = "type"

    private static let repeatPrefix = "reminder."
    private static var lastSync: Task<Bool, Never>?

    private static var center: UNUserNotificationCenter { .current() }

    static func registerCategory() {
        let done = UNNotificationAction(identifier: "DONE", title: "Done")
        let snooze = UNNotificationAction(identifier: snoozeAction, title: "Snooze \(snoozeMinutes) min")
        center.setNotificationCategories([
            UNNotificationCategory(identifier: category, actions: [done, snooze], intentIdentifiers: [])
        ])
    }

    /// Returns true if iOS's limit meant some reminders had to be spaced further apart.
    /// Calls run one after another, so a quick second change can't interleave with the first.
    @discardableResult
    static func sync() async -> Bool {
        let previous = lastSync
        let task = Task { @MainActor in
            _ = await previous?.value
            return await apply()
        }
        lastSync = task
        return await task.value
    }

    private static func apply() async -> Bool {
        let sleep = ReminderSettings.sleep
        var notifications: [ReminderType: [Int]] = [:]
        var alarms: [ReminderType: [Int]] = [:]

        for type in ReminderType.allCases {
            guard ReminderSettings.isEnabled(type) else {
                center.removePendingNotificationRequests(withIdentifiers: [snoozeIdentifier(type)])
                AlarmReminders.cancelSnooze(type)
                continue
            }
            let slots = ReminderPlan.slots(intervalMinutes: ReminderSettings.interval(type), sleep: sleep)
            if ReminderSettings.isFullScreen(type) && AlarmReminders.isAuthorized {
                alarms[type] = slots
            } else {
                notifications[type] = slots
            }
        }

        // Alarms iOS refuses to schedule fall back to notifications.
        for (type, slots) in await AlarmReminders.replace(with: alarms) {
            notifications[type] = slots
        }

        let fitted = ReminderPlan.fit(notifications)

        let old = await center.pendingNotificationRequests()
            .map(\.identifier)
            .filter { $0.hasPrefix(repeatPrefix) }
        center.removePendingNotificationRequests(withIdentifiers: old)

        for (type, slots) in fitted {
            for minute in slots {
                let trigger = UNCalendarNotificationTrigger(
                    dateMatching: DateComponents(hour: minute / 60, minute: minute % 60),
                    repeats: true
                )
                let request = UNNotificationRequest(
                    identifier: "\(repeatPrefix)\(type.rawValue).\(minute)",
                    content: content(for: type),
                    trigger: trigger
                )
                try? await center.add(request)
            }
        }
        return fitted.contains { $0.value.count < (notifications[$0.key]?.count ?? 0) }
    }

    /// Shows the reminder once more shortly, without moving its regular times.
    static func snooze(_ type: ReminderType) async {
        let trigger = UNTimeIntervalNotificationTrigger(
            timeInterval: TimeInterval(snoozeMinutes * 60),
            repeats: false
        )
        let request = UNNotificationRequest(
            identifier: snoozeIdentifier(type),
            content: content(for: type),
            trigger: trigger
        )
        try? await center.add(request)
    }

    private static func snoozeIdentifier(_ type: ReminderType) -> String { "snooze.\(type.rawValue)" }

    private static func content(for type: ReminderType) -> UNNotificationContent {
        let content = UNMutableNotificationContent()
        content.title = type.title
        content.body = type.message
        content.sound = .default
        content.categoryIdentifier = category
        content.userInfo = [typeKey: type.rawValue]
        return content
    }
}
