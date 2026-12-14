import SwiftUI

struct VideoItem: Identifiable {
    let id = UUID()
    let title: String
    let channel: String
}

struct VideosView: View {
    let videos: [VideoItem] = [
        VideoItem(title: "Full Body Workout - 30 Min", channel: "PraanFit"),
        VideoItem(title: "Morning Yoga Routine", channel: "PraanFit"),
        VideoItem(title: "HIIT Cardio Blast", channel: "PraanFit"),
        VideoItem(title: "Stretching for Beginners", channel: "PraanFit"),
        VideoItem(title: "Core Strengthening", channel: "PraanFit"),
        VideoItem(title: "5 Minute Warm Up", channel: "PraanFit")
    ]

    var body: some View {
        NavigationStack {
            List(videos) { video in
                HStack(spacing: 12) {
                    RoundedRectangle(cornerRadius: 8)
                        .fill(Color.gray.opacity(0.2))
                        .frame(width: 120, height: 68)
                        .overlay {
                            Image(systemName: "play.circle.fill")
                                .font(.title)
                                .foregroundStyle(.green)
                        }

                    VStack(alignment: .leading, spacing: 4) {
                        Text(video.title)
                            .font(.headline)
                        Text(video.channel)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .padding(.vertical, 4)
            }
            .navigationTitle("Workout Videos")
        }
    }
}

#Preview {
    VideosView()
}
