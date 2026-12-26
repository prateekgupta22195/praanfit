import CoreLocation
import CoreMotion
import Foundation
import Observation
import SwiftData

/// Records a run: GPS route, distance and steps. Keeps going with the screen off.
@MainActor
@Observable
final class RunTracker: NSObject {
    private(set) var isRunning = false
    private(set) var startTime = Date()
    private(set) var steps = 0
    private(set) var distanceMeters = 0
    private(set) var route: [CLLocationCoordinate2D] = []
    /// When the last usable fix arrived, to notice a lost signal.
    private(set) var lastFix = Date()
    /// Location is off for the app, or only approximate.
    private(set) var needsSettings = false

    private static let maxRunSeconds: TimeInterval = 12 * 60 * 60
    private static let savePointInterval = 5

    private let context: ModelContext
    private let manager = CLLocationManager()
    private let pedometer = CMPedometer()
    private var record: RunRecord?
    private var points: [RoutePoint] = []
    private var lastLocation: CLLocation?
    private var distance = 0.0
    private var startWhenAllowed = false
    private var runLimit: Task<Void, Never>?

    init(context: ModelContext) {
        self.context = context
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyBest
        manager.activityType = .fitness
        manager.pausesLocationUpdatesAutomatically = false
        closeInterruptedRuns()
    }

    /// Ask on opening the screen too: the map can't show the user without it.
    func requestPermission() {
        if manager.authorizationStatus == .notDetermined { manager.requestWhenInUseAuthorization() }
    }

    func start() {
        guard !isRunning else { return }
        switch manager.authorizationStatus {
        case .notDetermined:
            startWhenAllowed = true
            manager.requestWhenInUseAuthorization()
        case .authorizedWhenInUse, .authorizedAlways:
            guard manager.accuracyAuthorization == .fullAccuracy else {
                needsSettings = true
                return
            }
            begin()
        default:
            needsSettings = true
        }
    }

    func stop() {
        guard isRunning else { return }
        isRunning = false
        runLimit?.cancel()
        manager.stopUpdatingLocation()
        manager.allowsBackgroundLocationUpdates = false
        pedometer.stopUpdates()
        // The app may have been suspended past the limit.
        record?.endTime = min(Date(), startTime.addingTimeInterval(Self.maxRunSeconds))
        save()
        record = nil
    }

    private func begin() {
        startTime = Date()
        lastFix = startTime
        steps = 0
        distance = 0
        distanceMeters = 0
        route = []
        points = []
        lastLocation = nil
        needsSettings = false

        let newRecord = RunRecord(startTime: startTime)
        context.insert(newRecord)
        record = newRecord
        save()
        isRunning = true
        runLimit = Task { [weak self] in
            try? await Task.sleep(for: .seconds(Self.maxRunSeconds))
            if !Task.isCancelled { self?.stop() }
        }

        manager.allowsBackgroundLocationUpdates = true
        manager.showsBackgroundLocationIndicator = true
        manager.startUpdatingLocation()

        // Steps are optional, location is not.
        if CMPedometer.isStepCountingAvailable() {
            let started = startTime
            pedometer.startUpdates(from: started) { @Sendable [weak self] data, _ in
                guard let count = data?.numberOfSteps.intValue else { return }
                Task { @MainActor in
                    guard let self, self.isRunning, self.startTime == started else { return }
                    self.steps = count
                    self.record?.steps = count
                }
            }
        }
    }

    private func add(_ location: CLLocation) {
        guard isRunning, RouteFilter.isAccurate(location.horizontalAccuracy) else { return }
        // A cached fix from before the run would start the route somewhere else.
        guard location.timestamp >= startTime else { return }
        lastFix = Date()

        if let previous = lastLocation {
            let moved = location.distance(from: previous)
            let seconds = location.timestamp.timeIntervalSince(previous.timestamp)
            guard RouteFilter.isRealMove(
                movedMeters: moved, seconds: seconds, accuracyMeters: location.horizontalAccuracy
            ) else { return }
            distance += moved
        }
        lastLocation = location
        distanceMeters = Int(distance.rounded())
        route.append(location.coordinate)
        points.append(RoutePoint(
            latitude: location.coordinate.latitude,
            longitude: location.coordinate.longitude,
            timestamp: location.timestamp
        ))

        record?.distanceMeters = distanceMeters
        // Saved as the run goes, so a killed app keeps what was recorded.
        if points.count % Self.savePointInterval == 1 { save() }
    }

    private func save() {
        record?.route = points
        try? context.save()
    }

    private func closeInterruptedRuns() {
        let unfinished = FetchDescriptor<RunRecord>(predicate: #Predicate { $0.endTime == nil })
        for run in (try? context.fetch(unfinished)) ?? [] {
            run.endTime = run.route.last?.timestamp ?? run.startTime
        }
        try? context.save()
    }

    private func authorizationChanged() {
        switch manager.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            needsSettings = manager.accuracyAuthorization != .fullAccuracy
            if startWhenAllowed {
                startWhenAllowed = false
                start()
            }
        case .denied, .restricted:
            needsSettings = true
            startWhenAllowed = false
            stop()
        default:
            break
        }
    }
}

extension RunTracker: CLLocationManagerDelegate {
    // Core Location calls back on the thread that made the manager, which is the main one.
    nonisolated func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        MainActor.assumeIsolated { authorizationChanged() }
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        MainActor.assumeIsolated { locations.forEach(add) }
    }

    // Updates carry on after an error; the screen notices the missing fixes.
    nonisolated func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {}
}
