import Foundation

enum ReminderType: String, CaseIterable, Identifiable, Codable {
    case water, eye, stretch, walk

    var id: String { rawValue }

    var title: String {
        switch self {
        case .water: "Stay Hydrated"
        case .eye: "Look Far"
        case .stretch: "Stretch Hard"
        case .walk: "Walk Around"
        }
    }

    var message: String {
        switch self {
        case .water: "Must be thirsty by now, have some water!"
        case .eye: "Relax your eyes by viewing things located far away"
        case .stretch: "Feeling lazy? Why don't you stretch a little!"
        case .walk: "Sitting since long? Let's move around!"
        }
    }

    var systemImage: String {
        switch self {
        case .water: "drop.fill"
        case .eye: "eye.fill"
        case .stretch: "figure.flexibility"
        case .walk: "figure.walk"
        }
    }

    var defaultIntervalMinutes: Int {
        switch self {
        case .water: 120
        case .eye: 30
        case .stretch, .walk: 720
        }
    }

    static let intervalOptions = [15, 30, 60, 120, 180, 240, 360, 720, 1440]
}
