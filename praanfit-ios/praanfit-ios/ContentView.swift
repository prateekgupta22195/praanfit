import SwiftUI

struct ContentView: View {
    @Environment(\.scenePhase) private var scenePhase
    @State private var player = VideoPlayerModel()
    @State private var spotify = SpotifyModel()

    var body: some View {
        TabView {
            HomeView()
                .tabItem { Label("Home", systemImage: "house.fill") }

            VideosView()
                .tabItem { Label("Videos", systemImage: "play.rectangle.fill") }

            RunningView()
                .tabItem { Label("Running", systemImage: "figure.run") }

            PlaylistView()
                .tabItem { Label("Music", systemImage: "music.note.list") }
        }
        .environment(player)
        .environment(spotify)
        .fullScreenCover(isPresented: $player.expanded) {
            ExpandedPlayerView()
                .environment(player)
        }
        .onOpenURL { spotify.handle(url: $0) }
        .onChange(of: scenePhase) { _, phase in
            switch phase {
            case .active:
                // Picks up permissions changed in Settings.
                Task { await ReminderScheduler.sync() }
                spotify.reconnect()
                player.resume()
            case .background:
                player.suspend()
                spotify.disconnect()
            default:
                break
            }
        }
        .task { await ReminderScheduler.sync() }
    }
}
