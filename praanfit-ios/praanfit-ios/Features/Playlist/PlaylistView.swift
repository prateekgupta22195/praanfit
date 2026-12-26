import SpotifyiOS
import StoreKit
import SwiftUI

private let spotifyGreen = Color(red: 0x1D / 255, green: 0xB9 / 255, blue: 0x54 / 255)

struct PlaylistView: View {
    @Environment(SpotifyModel.self) private var spotify
    @State private var showStore = false
    @State private var path = NavigationPath()

    var body: some View {
        NavigationStack(path: $path) {
            content
                .navigationTitle("Workout Music")
                .navigationDestination(for: SpotifyPlaylist.self) { SongListView(playlist: $0) }
        }
        .tint(spotifyGreen)
        // An open song list would otherwise stay on top of the login button.
        .onChange(of: spotify.loggedIn) { _, loggedIn in
            if !loggedIn { path = NavigationPath() }
        }
        // Connects right after login and on later visits. The button below is for retrying.
        .onAppear { spotify.connect() }
        .appStoreOverlay(isPresented: $showStore) {
            SKOverlay.AppConfiguration(appIdentifier: "\(SPTAppRemote.spotifyItunesItemIdentifier())", position: .bottom)
        }
    }

    @ViewBuilder
    private var content: some View {
        if !spotify.loggedIn {
            action(spotify.loginError ?? "Log in to see workout playlists", button: "Log in with Spotify") {
                Task { await spotify.logIn() }
            }
        } else {
            switch spotify.connection {
            case .notInstalled:
                action("Spotify is not installed", button: "Get Spotify") { showStore = true }
            case .disconnected:
                action("Connect to play workout music", button: "Connect to Spotify") {
                    spotify.openSpotifyAndConnect()
                }
            case .failed:
                action("Connection failed. Try again?", button: "Connect to Spotify") {
                    spotify.openSpotifyAndConnect()
                }
            case .connecting:
                ProgressView("Connecting to Spotify...")
            case .connected:
                playlists
                    .safeAreaInset(edge: .bottom) { NowPlayingBar() }
            }
        }
    }

    private var playlists: some View {
        LoadStateView(state: spotify.playlists, retry: { Task { await spotify.loadPlaylists() } }) { items in
            List(items) { playlist in
                let current = playlist.id == spotify.currentPlaylistID
                NavigationLink(value: playlist) {
                    HStack(spacing: 16) {
                        Cover(url: playlist.imageURL, size: 64)
                        VStack(alignment: .leading) {
                            if current {
                                Text(spotify.isPlaying ? "Now playing" : "Paused")
                                    .font(.caption.bold())
                                    .foregroundStyle(spotifyGreen)
                            }
                            Text(playlist.name).font(.headline).lineLimit(2)
                            Text([playlist.owner?.display_name, playlist.trackCount.map { "\($0) songs" }]
                                .compactMap { $0 }
                                .joined(separator: " · "))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Button {
                            spotify.playOrToggle(playlist)
                        } label: {
                            Image(systemName: current && spotify.isPlaying ? "pause.circle.fill" : "play.circle.fill")
                                .font(.title)
                        }
                        .buttonStyle(.borderless)
                        .accessibilityLabel(current && spotify.isPlaying ? "Pause" : "Play")
                    }
                }
            }
            .overlay {
                if items.isEmpty {
                    ContentUnavailableView("No workout playlists found", systemImage: "music.note")
                }
            }
            .refreshable { await spotify.loadPlaylists() }
        }
        .task { if spotify.playlists.value == nil { await spotify.loadPlaylists() } }
    }

    private func action(_ message: String, button: String, perform: @escaping () -> Void) -> some View {
        VStack(spacing: 16) {
            Text(message)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            Button(button, action: perform)
                .buttonStyle(.borderedProminent)
        }
        .padding()
    }
}

private struct SongListView: View {
    let playlist: SpotifyPlaylist
    @Environment(SpotifyModel.self) private var spotify
    @State private var songs: LoadState<[PlaylistSong]> = .loading

    private var isPlayingThis: Bool {
        playlist.id == spotify.currentPlaylistID && spotify.isPlaying
    }

    var body: some View {
        LoadStateView(state: songs, retry: { Task { await load() } }) { list in
            if list.isEmpty {
                Text("Spotify doesn't share this playlist's song list with the app. You can still play it.")
                    .multilineTextAlignment(.center)
                    .padding(24)
                    .frame(maxHeight: .infinity)
            } else {
                List(list) { song in
                    // The player reports the song, not its place, so match on the title.
                    let playing = playlist.id == spotify.currentPlaylistID && song.title == spotify.nowPlaying?.title
                    Button {
                        spotify.play(playlist, position: song.position)
                    } label: {
                        HStack {
                            VStack(alignment: .leading) {
                                Text(song.title)
                                    .fontWeight(playing ? .bold : .regular)
                                    .foregroundStyle(playing ? spotifyGreen : .primary)
                                    .lineLimit(1)
                                Text(song.artist).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                            }
                            Spacer()
                            Text(String(format: "%d:%02d", song.durationMs / 60_000, song.durationMs / 1000 % 60))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .foregroundStyle(.primary)
                }
            }
        }
        .navigationTitle(playlist.name)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            Button(isPlayingThis ? "Pause" : "Play") { spotify.playOrToggle(playlist) }
        }
        .safeAreaInset(edge: .bottom) { NowPlayingBar() }
        .task { await load() }
    }

    private func load() async {
        do {
            songs = .content(try await spotify.api.songs(playlistID: playlist.id), refreshError: nil)
        } catch SpotifyError.http(403), SpotifyError.http(404) {
            // Spotify only lists the songs of some playlists. Playing still works.
            songs = .content([], refreshError: nil)
        } catch {
            songs = .failed(error.localizedDescription)
        }
    }
}

private struct NowPlayingBar: View {
    @Environment(SpotifyModel.self) private var spotify

    var body: some View {
        VStack(spacing: 4) {
            if let error = spotify.playbackError {
                Text(error).font(.caption).foregroundStyle(.red)
            }
            if let song = spotify.nowPlaying {
                HStack(spacing: 12) {
                    if let artwork = song.artwork {
                        Image(uiImage: artwork)
                            .resizable()
                            .frame(width: 48, height: 48)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                    } else {
                        Cover(url: nil, size: 48)
                    }
                    VStack(alignment: .leading) {
                        Text(song.title).font(.subheadline.bold()).lineLimit(1)
                        Text(song.artist).font(.caption).lineLimit(1)
                    }
                    Spacer()
                    control("Previous", "backward.fill") { spotify.skipPrevious() }
                    control(spotify.isPlaying ? "Pause" : "Play", spotify.isPlaying ? "pause.fill" : "play.fill") {
                        spotify.togglePlayback()
                    }
                    control("Next", "forward.fill") { spotify.skipNext() }
                }
                .padding(8)
                .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 12))
                .padding(.horizontal)
                .padding(.bottom, 4)
            }
        }
    }

    private func control(_ label: String, _ image: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: image).font(.title3).frame(width: 32, height: 32)
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(label)
    }
}

private struct Cover: View {
    let url: URL?
    let size: CGFloat

    var body: some View {
        AsyncImage(url: url) { image in
            image.resizable().scaledToFill()
        } placeholder: {
            Image(systemName: "music.note").foregroundStyle(spotifyGreen)
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }
}
