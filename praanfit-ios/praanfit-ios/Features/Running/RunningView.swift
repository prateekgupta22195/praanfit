import MapKit
import SwiftUI

struct RunningView: View {
    @Environment(RunTracker.self) private var tracker
    @Environment(\.openURL) private var openURL
    @State private var camera: MapCameraPosition = .userLocation(fallback: .automatic)

    var body: some View {
        NavigationStack {
            Map(position: $camera) {
                UserAnnotation()
                if tracker.route.count >= 2 {
                    MapPolyline(coordinates: tracker.route)
                        .stroke(.green, lineWidth: 5)
                }
            }
            .safeAreaInset(edge: .bottom) { controls }
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    NavigationLink {
                        RunHistoryView()
                    } label: {
                        Label("History", systemImage: "clock.arrow.circlepath")
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    // Shown after the user drags the map away.
                    if camera.positionedByUser {
                        Button {
                            camera = .userLocation(fallback: .automatic)
                        } label: {
                            Label("Follow my location", systemImage: "location.fill")
                        }
                    }
                }
            }
            .navigationBarTitleDisplayMode(.inline)
            // The screen stays on while the map is showing.
            .onAppear {
                tracker.requestPermission()
                UIApplication.shared.isIdleTimerDisabled = true
            }
            .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
        }
    }

    private var controls: some View {
        VStack(spacing: 16) {
            if tracker.needsSettings {
                Button("Precise location is needed to track a run. Tap to allow it.") {
                    if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
                }
                .padding(8)
                .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 12))
            }

            if tracker.isRunning {
                statsCard
            }

            Button {
                tracker.isRunning ? tracker.stop() : tracker.start()
            } label: {
                Image(systemName: tracker.isRunning ? "stop.fill" : "play.fill")
                    .font(.title)
                    .foregroundStyle(.white)
                    .frame(width: 72, height: 72)
                    .background(tracker.isRunning ? Color.red : Color.green, in: Circle())
                    .shadow(radius: 4)
            }
            .accessibilityLabel(tracker.isRunning ? "Stop" : "Start")
        }
        .padding()
    }

    private var statsCard: some View {
        TimelineView(.periodic(from: tracker.startTime, by: 1)) { timeline in
            VStack(spacing: 8) {
                HStack {
                    stat("Time", RunRecord.format(duration: timeline.date.timeIntervalSince(tracker.startTime)))
                    stat("Steps", "\(tracker.steps)")
                    stat("Distance", "\(tracker.distanceMeters) m")
                }
                if timeline.date.timeIntervalSince(tracker.lastFix) > 20 {
                    Text("GPS signal lost. Check that location is on. Your run is still timing.")
                        .font(.caption)
                        .foregroundStyle(.red)
                }
            }
            .padding()
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 16))
        }
    }

    private func stat(_ label: String, _ value: String) -> some View {
        VStack {
            Text(value).font(.title2.bold()).monospacedDigit()
            Text(label).font(.caption).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
    }
}
