import Foundation

/// Works out the times of day at which each reminder repeats.
///
/// iOS can't run code when a reminder is due, so every time of day is scheduled up front as a
/// daily repeating notification. An app may only have 64 of those pending.
enum ReminderPlan {
    /// iOS's limit, less room for one snooze per reminder.
    static let notificationBudget = 60

    /// Minutes after midnight, ascending. None fall in the sleep window.
    static func slots(intervalMinutes: Int, sleep: SleepSchedule) -> [Int] {
        guard intervalMinutes > 0 else { return [] }
        let awake = sleep.awakeMinutes
        let wake = sleep.hasWindow ? sleep.endMinutes : 0

        let offsets: [Int]
        if intervalMinutes >= 360 {
            // "Twice daily" and rarer: spread evenly, away from waking up and going to bed.
            let count = max(1, 1440 / intervalMinutes)
            offsets = (1...count).map { awake * $0 / (count + 1) }
        } else if sleep.hasWindow {
            let steps = Array(stride(from: intervalMinutes, to: awake, by: intervalMinutes))
            offsets = steps.isEmpty ? [awake / 2] : steps
        } else {
            offsets = Array(stride(from: 0, to: awake, by: intervalMinutes))
        }
        return offsets.map { (wake + $0) % 1440 }.sorted()
    }

    /// Thins out the most frequent reminders until everything fits in `budget`. Reminders that
    /// need only a few slots keep all of them.
    static func fit(_ wanted: [ReminderType: [Int]], budget: Int = notificationBudget) -> [ReminderType: [Int]] {
        var remaining = max(0, budget)
        var result: [ReminderType: [Int]] = [:]
        // Fewest first, so what they leave unused goes to the frequent ones.
        let order = wanted.sorted { ($0.value.count, $0.key.rawValue) < ($1.value.count, $1.key.rawValue) }
        for (index, entry) in order.enumerated() {
            let share = remaining / (order.count - index)
            let count = min(entry.value.count, share)
            result[entry.key] = (0..<count).map { entry.value[$0 * entry.value.count / count] }
            remaining -= count
        }
        return result
    }
}
