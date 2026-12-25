import Foundation

/// Reminder choices, saved in UserDefaults.
enum ReminderSettings {
    private static var defaults: UserDefaults { .standard }

    static func isEnabled(_ type: ReminderType) -> Bool {
        defaults.object(forKey: "reminder.\(type.rawValue).enabled") as? Bool ?? true
    }

    static func setEnabled(_ type: ReminderType, _ value: Bool) {
        defaults.set(value, forKey: "reminder.\(type.rawValue).enabled")
    }

    static func interval(_ type: ReminderType) -> Int {
        defaults.object(forKey: "reminder.\(type.rawValue).interval") as? Int ?? type.defaultIntervalMinutes
    }

    static func setInterval(_ type: ReminderType, _ value: Int) {
        defaults.set(value, forKey: "reminder.\(type.rawValue).interval")
    }

    static func isFullScreen(_ type: ReminderType) -> Bool {
        defaults.bool(forKey: "reminder.\(type.rawValue).fullScreen")
    }

    static func setFullScreen(_ type: ReminderType, _ value: Bool) {
        defaults.set(value, forKey: "reminder.\(type.rawValue).fullScreen")
    }

    // The keys onboarding writes with @AppStorage.
    static var sleep: SleepSchedule {
        SleepSchedule(
            startMinutes: defaults.object(forKey: "sleepStartMinutes") as? Int ?? SleepSchedule.defaultStart,
            endMinutes: defaults.object(forKey: "sleepEndMinutes") as? Int ?? SleepSchedule.defaultEnd
        )
    }
}
