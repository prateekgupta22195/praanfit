import MapKit
import SwiftData
import SwiftUI

struct RunHistoryView: View {
    // A run still in progress has no end time and isn't shown.
    @Query(filter: #Predicate<RunRecord> { $0.endTime != nil }, sort: \RunRecord.startTime, order: .reverse)
    private var runs: [RunRecord]

    var body: some View {
        List(runs) { run in
            NavigationLink {
                RunRouteView(run: run)
            } label: {
                VStack(alignment: .leading, spacing: 4) {
                    Text(run.startTime.formatted(date: .abbreviated, time: .shortened))
                        .font(.headline)
                    HStack {
                        Text("Duration: \(run.durationText)")
                        Spacer()
                        Text("Steps: \(run.steps)")
                        Spacer()
                        Text("\(run.distanceMeters) m")
                    }
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                }
            }
        }
        .overlay {
            if runs.isEmpty {
                ContentUnavailableView("No runs yet", systemImage: "figure.run")
            }
        }
        .navigationTitle("Running History")
    }
}

/// The track of one finished run.
struct RunRouteView: View {
    let run: RunRecord

    var body: some View {
        let route = run.route.map(\.coordinate)
        Group {
            if let first = route.first, let last = route.last {
                Map {
                    MapPolyline(coordinates: route)
                        .stroke(.green, lineWidth: 6)
                    Marker("Start", coordinate: first)
                        .tint(.green)
                    if route.count > 1 {
                        Marker("Finish", coordinate: last)
                    }
                }
            } else {
                ContentUnavailableView("No location was recorded for this run", systemImage: "location.slash")
            }
        }
        .navigationTitle("\(run.distanceMeters) m, \(run.steps) steps")
        .navigationBarTitleDisplayMode(.inline)
    }
}
