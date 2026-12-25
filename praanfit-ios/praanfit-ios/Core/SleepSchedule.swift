import Foundation

/// The hours in which no reminder may show, as minutes after midnight. The window may cross
/// midnight. Equal values mean there is no window.
struct SleepSchedule: Equatable {
    var startMinutes: Int
    var endMinutes: Int

    static let defaultStart = 23 * 60
    static let defaultEnd = 7 * 60

    var hasWindow: Bool { startMinutes != endMinutes }

    /// How long the user is awake in a day, starting at `endMinutes`.
    var awakeMinutes: Int {
        hasWindow ? (startMinutes - endMinutes + 1440) % 1440 : 1440
    }

    func isAsleep(minute: Int) -> Bool {
        if startMinutes <= endMinutes {
            return minute >= startMinutes && minute < endMinutes
        }
        return minute >= startMinutes || minute < endMinutes
    }
}
