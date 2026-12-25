import SwiftUI
import UserNotifications

struct HomeView: View {
    private struct Reminder: Identifiable {
        let type: ReminderType
        var enabled: Bool
        var interval: Int
        var fullScreen: Bool
        var id: String { type.rawValue }
    }

    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.openURL) private var openURL
    @AppStorage("sleepStartMinutes") private var sleepStart = SleepSchedule.defaultStart
    @AppStorage("sleepEndMinutes") private var sleepEnd = SleepSchedule.defaultEnd
    @State private var reminders = HomeView.saved()
    @State private var editingSleep = false
    @State private var notificationStatus: UNAuthorizationStatus?
    @State private var alarmsAuthorized = AlarmReminders.isAuthorized
    @State private var thinned = false

    var body: some View {
        NavigationStack {
            List {
                setupSection

                Section {
                    Button {
                        editingSleep = true
                    } label: {
                        Label(sleepLabel, systemImage: "moon.zzz.fill")
                    }
                }

                Section {
                    ForEach($reminders) { $reminder in
                        row($reminder)
                    }
                } header: {
                    Text("Health Reminders")
                } footer: {
                    if thinned {
                        Text("iPhone limits how many reminders can be scheduled, so your most frequent ones are spaced further apart.")
                    }
                }
            }
            .navigationTitle("PraanFit")
            .sheet(isPresented: $editingSleep, onDismiss: sync) {
                NavigationStack {
                    Form { SleepTimeFields(start: $sleepStart, end: $sleepEnd) }
                        .navigationTitle("Sleep time")
                        .toolbar { Button("Done") { editingSleep = false } }
                }
                .presentationDetents([.medium])
            }
            .task { await refresh() }
            .onChange(of: scenePhase) { _, phase in
                if phase == .active { Task { await refresh() } }
            }
        }
    }

    private var sleepLabel: String {
        sleepStart == sleepEnd
            ? "No quiet hours"
            : "Quiet \(SleepTimeFields.format(minutes: sleepStart)) – \(SleepTimeFields.format(minutes: sleepEnd))"
    }

    @ViewBuilder
    private var setupSection: some View {
        let needsNotifications = notificationStatus == .denied || notificationStatus == .notDetermined
        let needsAlarms = !alarmsAuthorized && reminders.contains { $0.enabled && $0.fullScreen }
        if needsNotifications || needsAlarms {
            Section("Finish setting up reminders") {
                if needsNotifications {
                    setupRow("Notifications", reason: "Needed to show your reminders.") {
                        if notificationStatus == .notDetermined {
                            Task { await askForNotifications() }
                        } else {
                            openSettings()
                        }
                    }
                }
                if needsAlarms {
                    setupRow(
                        "Full-screen reminders",
                        reason: "Lets reminders ring like an alarm. Without it they show as notifications."
                    ) {
                        if AlarmReminders.isDenied {
                            openSettings()
                        } else {
                            Task { await askForAlarms() }
                        }
                    }
                }
            }
        }
    }

    private func setupRow(_ title: String, reason: String, allow: @escaping () -> Void) -> some View {
        HStack {
            VStack(alignment: .leading) {
                Text(title)
                Text(reason).font(.caption).foregroundStyle(.secondary)
            }
            Spacer()
            Button("Allow", action: allow)
                .buttonStyle(.borderedProminent)
        }
    }

    private func row(_ reminder: Binding<Reminder>) -> some View {
        let value = reminder.wrappedValue
        let type = value.type
        return HStack(spacing: 16) {
            Image(systemName: type.systemImage)
                .font(.title2)
                .foregroundStyle(value.enabled ? Color.accentColor : .gray)
                .frame(width: 36)

            VStack(alignment: .leading, spacing: 6) {
                Text(type.title).font(.headline)
                Text(type.message).font(.caption).foregroundStyle(.secondary)

                Menu {
                    Picker("Interval", selection: Binding(
                        get: { value.interval },
                        set: { minutes in
                            reminder.wrappedValue.interval = minutes
                            ReminderSettings.setInterval(type, minutes)
                            sync()
                        }
                    )) {
                        ForEach(ReminderType.intervalOptions, id: \.self) { minutes in
                            Text(Self.format(interval: minutes)).tag(minutes)
                        }
                    }
                } label: {
                    Label(Self.format(interval: value.interval), systemImage: "clock")
                        .font(.caption)
                }

                if AlarmReminders.isSupported {
                    Toggle("Full screen", isOn: Binding(
                        get: { value.fullScreen },
                        set: { on in
                            reminder.wrappedValue.fullScreen = on
                            ReminderSettings.setFullScreen(type, on)
                            Task {
                                if on && !AlarmReminders.isAuthorized { await askForAlarms() }
                                sync()
                            }
                        }
                    ))
                    .toggleStyle(.button)
                    .font(.caption)
                }
            }

            Spacer()

            Toggle(type.title, isOn: Binding(
                get: { value.enabled },
                set: { on in
                    reminder.wrappedValue.enabled = on
                    ReminderSettings.setEnabled(type, on)
                    Task {
                        // The best moment to ask.
                        if on && notificationStatus == .notDetermined { await askForNotifications() }
                        sync()
                    }
                }
            ))
            .labelsHidden()
        }
        // Keeps a tap on the row from triggering every control in it.
        .buttonStyle(.borderless)
        .padding(.vertical, 4)
    }

    private func sync() {
        Task { thinned = await ReminderScheduler.sync() }
    }

    private func refresh() async {
        notificationStatus = await UNUserNotificationCenter.current().notificationSettings().authorizationStatus
        alarmsAuthorized = AlarmReminders.isAuthorized
        thinned = await ReminderScheduler.sync()
    }

    private func askForNotifications() async {
        _ = try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound])
        await refresh()
    }

    private func askForAlarms() async {
        await AlarmReminders.requestAuthorization()
        await refresh()
    }

    private func openSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
    }

    private static func saved() -> [Reminder] {
        ReminderType.allCases.map {
            Reminder(
                type: $0,
                enabled: ReminderSettings.isEnabled($0),
                interval: ReminderSettings.interval($0),
                fullScreen: ReminderSettings.isFullScreen($0)
            )
        }
    }

    private static func format(interval minutes: Int) -> String {
        switch minutes {
        case ..<60: "Every \(minutes) min"
        case 60: "Every hour"
        case ..<1440: "Every \(minutes / 60)h"
        default: "Daily"
        }
    }
}
