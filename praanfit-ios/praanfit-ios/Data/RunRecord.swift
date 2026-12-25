import CoreLocation
import Foundation
import SwiftData

struct RoutePoint: Codable {
    let latitude: Double
    let longitude: Double
    let timestamp: Date

    var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: latitude, longitude: longitude)
    }
}

@Model
final class RunRecord {
    var startTime: Date
    /// nil while the run is in progress.
    var endTime: Date?
    var steps: Int = 0
    var distanceMeters: Int = 0
    @Attribute(.externalStorage) var routeData: Data?

    init(startTime: Date) {
        self.startTime = startTime
    }

    var route: [RoutePoint] {
        get { routeData.flatMap { try? JSONDecoder().decode([RoutePoint].self, from: $0) } ?? [] }
        set { routeData = try? JSONEncoder().encode(newValue) }
    }

    var durationText: String {
        endTime.map { Self.format(duration: $0.timeIntervalSince(startTime)) } ?? "--:--"
    }

    static func format(duration: TimeInterval) -> String {
        let seconds = max(0, Int(duration))
        return String(format: "%02d:%02d", seconds / 60, seconds % 60)
    }
}
