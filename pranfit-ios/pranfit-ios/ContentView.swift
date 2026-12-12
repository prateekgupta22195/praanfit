import SwiftUI

struct ContentView: View {
    var body: some View {
        TabView {
            HomeView()
                .tabItem {
                    Label("Home", systemImage: "house.fill")
                }

            VideosView()
                .tabItem {
                    Label("Videos", systemImage: "play.rectangle.fill")
                }

            RunningView()
                .tabItem {
                    Label("Running", systemImage: "figure.run")
                }

            PlaylistView()
                .tabItem {
                    Label("Music", systemImage: "music.note.list")
                }
        }
        .tint(.green)
    }
}

#Preview {
    ContentView()
}
