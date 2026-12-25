import Foundation

/// Decides which GPS fixes count towards a run, so jitter doesn't add distance.
enum RouteFilter {
    static let maxAccuracyMeters = 20.0
    static let minMoveMeters = 5.0
    /// Faster than any runner, so a jump like this is a GPS error.
    static let maxSpeedMetersPerSecond = 12.0

    /// Core Location reports a negative accuracy for an invalid fix.
    static func isAccurate(_ accuracyMeters: Double) -> Bool {
        accuracyMeters >= 0 && accuracyMeters <= maxAccuracyMeters
    }

    /// Whether a move from the last counted point is real. A rejected fix leaves that point in
    /// place, so slow movement still adds up and a later fix is judged against a longer time.
    static func isRealMove(movedMeters: Double, seconds: Double, accuracyMeters: Double) -> Bool {
        // The less accurate the fix, the further it has to be to count.
        movedMeters >= max(minMoveMeters, accuracyMeters / 2)
            && movedMeters <= maxSpeedMetersPerSecond * max(seconds, 1)
    }
}
