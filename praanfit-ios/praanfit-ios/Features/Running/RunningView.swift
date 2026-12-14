import SwiftUI
import MapKit

struct RunningView: View {
    @State private var isRunning = false
    @State private var elapsedSeconds = 0
    @State private var steps = 0
    @State private var cameraPosition: MapCameraPosition = .automatic

    var body: some View {
        ZStack {
            Map(position: $cameraPosition) {}
                .ignoresSafeArea()

            VStack {
                Spacer()

                if isRunning {
                    statsCard
                }

                Button {
                    isRunning.toggle()
                } label: {
                    Image(systemName: isRunning ? "stop.fill" : "play.fill")
                        .font(.title)
                        .foregroundStyle(.white)
                        .frame(width: 72, height: 72)
                        .background(isRunning ? Color.red : Color.green)
                        .clipShape(Circle())
                        .shadow(radius: 4)
                }
                .padding(.bottom, 32)
            }
        }
    }

    private var statsCard: some View {
        HStack(spacing: 32) {
            VStack {
                Text(formatTime(elapsedSeconds))
                    .font(.title2.bold())
                Text("Time")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            VStack {
                Text("\(steps)")
                    .font(.title2.bold())
                Text("Steps")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            VStack {
                Text("\(Int(Double(steps) * 0.75)) m")
                    .font(.title2.bold())
                Text("Distance")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .padding()
        .background(.regularMaterial)
        .cornerRadius(16)
        .padding()
    }

    private func formatTime(_ seconds: Int) -> String {
        let mins = seconds / 60
        let secs = seconds % 60
        return String(format: "%02d:%02d", mins, secs)
    }
}

#Preview {
    RunningView()
}
