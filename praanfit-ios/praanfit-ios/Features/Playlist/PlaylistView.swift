import SwiftUI

struct PlaylistItem: Identifiable {
    let id = UUID()
    let name: String
    let trackCount: Int
}

struct PlaylistView: View {
    let playlists: [PlaylistItem] = [
        PlaylistItem(name: "High Energy Cardio", trackCount: 25),
        PlaylistItem(name: "Yoga & Meditation", trackCount: 18),
        PlaylistItem(name: "Running Beats", trackCount: 30),
        PlaylistItem(name: "Strength Training", trackCount: 22),
        PlaylistItem(name: "Cool Down & Stretch", trackCount: 15),
        PlaylistItem(name: "Morning Motivation", trackCount: 20)
    ]

    var body: some View {
        NavigationStack {
            List(playlists) { playlist in
                HStack(spacing: 16) {
                    Image(systemName: "music.note")
                        .font(.title2)
                        .foregroundStyle(.green)
                        .frame(width: 40)

                    VStack(alignment: .leading, spacing: 4) {
                        Text(playlist.name)
                            .font(.headline)
                        Text("\(playlist.trackCount) tracks")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }

                    Spacer()

                    Button {
                        // Open in Spotify
                    } label: {
                        Image(systemName: "play.circle.fill")
                            .font(.title2)
                            .foregroundStyle(.green)
                    }
                }
                .padding(.vertical, 4)
            }
            .navigationTitle("Workout Playlists")
        }
    }
}

#Preview {
    PlaylistView()
}
