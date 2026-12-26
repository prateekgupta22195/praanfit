import Observation
import SpotifyiOS
import SwiftUI

struct NowPlaying: Equatable {
    let uri: String
    let title: String
    let artist: String
    var artwork: UIImage?
}

/// Login, playlists, and control of playback in the Spotify app (App Remote).
@MainActor
@Observable
final class SpotifyModel: NSObject {
    enum Connection { case disconnected, connecting, connected, notInstalled, failed }

    private(set) var loggedIn = false
    private(set) var loginError: String?
    private(set) var connection = Connection.disconnected
    private(set) var playlists: LoadState<[SpotifyPlaylist]> = .loading
    private(set) var isPlaying = false
    private(set) var currentPlaylistID: String?
    private(set) var nowPlaying: NowPlaying?
    private(set) var playbackError: String?

    @ObservationIgnored let api = SpotifyAPI()
    @ObservationIgnored private var remote: SPTAppRemote?
    @ObservationIgnored private var timeout: Task<Void, Never>?
    @ObservationIgnored private var wantsConnection = false

    override init() {
        super.init()
        loggedIn = api.isLoggedIn
        api.onLogOut = { [weak self] in self?.loggedOut() }
    }

    private func loggedOut() {
        loggedIn = false
        wantsConnection = false
        timeout?.cancel()
        remote?.disconnect()
        resetPlayback()
        connection = .disconnected
        playlists = .loading
    }

    func logIn() async {
        loginError = nil
        do {
            try await api.logIn()
            loggedIn = true
            connect()
        } catch is CancellationError {
            // Replaced by a newer attempt.
        } catch {
            loginError = error.localizedDescription
        }
    }

    func loadPlaylists() async {
        if playlists.value == nil { playlists = .loading }
        playlists = await .load(current: playlists) { try await api.workoutPlaylists() }
        // A rejected refresh token logs the user out.
        loggedIn = api.isLoggedIn
    }

    // MARK: Connection

    /// Connects quietly, which works when the Spotify app is already running.
    func connect() {
        guard loggedIn, connection != .connecting, remote?.isConnected != true else { return }
        wantsConnection = true
        connection = .connecting
        startTimeout()
        Task {
            // The stored token is often over an hour old by now.
            try? await api.renewIfExpired()
            loggedIn = api.isLoggedIn
            guard wantsConnection, let token = api.accessToken else { return }
            let remote = makeRemote()
            remote.connectionParameters.accessToken = token
            remote.connect()
        }
    }

    /// Opens the Spotify app, which starts playing and sends the user back here.
    func openSpotifyAndConnect() {
        wantsConnection = true
        connection = .connecting
        startTimeout()
        makeRemote().authorizeAndPlayURI("") { [weak self] installed in
            Task { @MainActor in
                if !installed { self?.connection = .notInstalled }
            }
        }
    }

    /// The redirect back from the Spotify app, after logging in or opening it to play.
    func handle(url: URL) {
        guard url.scheme == SpotifyConfig.scheme, !api.handleLogin(url: url), let remote else { return }
        let parameters = remote.authorizationParameters(from: url)
        if let token = parameters?[SPTAppRemoteAccessTokenKey] {
            remote.connectionParameters.accessToken = token
            remote.connect()
        } else if parameters?[SPTAppRemoteErrorDescriptionKey] != nil {
            connection = .failed
        }
    }

    /// After returning to the app.
    func reconnect() {
        if wantsConnection && connection != .connecting { connect() }
    }

    /// Spotify asks apps to disconnect while in the background.
    func disconnect() {
        // Opening the Spotify app to authorize also sends us to the background.
        guard connection != .connecting else { return }
        timeout?.cancel()
        remote?.disconnect()
        resetPlayback()
        connection = .disconnected
    }

    private func makeRemote() -> SPTAppRemote {
        if let remote { return remote }
        let configuration = SPTConfiguration(clientID: SpotifyConfig.clientID, redirectURL: SpotifyConfig.redirectURL)
        let remote = SPTAppRemote(configuration: configuration, logLevel: .error)
        remote.delegate = self
        self.remote = remote
        return remote
    }

    // The SDK can stay silent, for example when Spotify is killed mid-connect. Don't spin forever.
    private func startTimeout() {
        timeout?.cancel()
        timeout = Task { [weak self] in
            try? await Task.sleep(for: .seconds(30))
            guard !Task.isCancelled, let self, self.connection == .connecting else { return }
            self.connection = .failed
        }
    }

    private func resetPlayback() {
        isPlaying = false
        currentPlaylistID = nil
        nowPlaying = nil
    }

    fileprivate func connected() {
        timeout?.cancel()
        connection = .connected
        remote?.playerAPI?.delegate = self
        remote?.playerAPI?.subscribe(toPlayerState: { _, _ in })
    }

    fileprivate func connectionEnded(failed: Bool) {
        timeout?.cancel()
        resetPlayback()
        connection = failed ? .failed : .disconnected
    }

    fileprivate func update(_ state: SPTAppRemotePlayerState) {
        isPlaying = !state.isPaused
        let context = state.contextURI.absoluteString
        currentPlaylistID = context.contains("playlist:") ? context.components(separatedBy: ":").last : nil

        let track = state.track
        if nowPlaying?.uri != track.uri {
            // A new song means the earlier failure no longer applies.
            playbackError = nil
            nowPlaying = NowPlaying(uri: track.uri, title: track.name, artist: track.artist.name)
            let uri = track.uri
            remote?.imageAPI?.fetchImage(forItem: track, with: CGSize(width: 96, height: 96)) { [weak self] image, _ in
                guard let image = image as? UIImage else { return }
                Task { @MainActor in
                    if self?.nowPlaying?.uri == uri { self?.nowPlaying?.artwork = image }
                }
            }
        }
    }

    // MARK: Playback

    /// Plays a playlist, from the song at `position` if one is given.
    func play(_ playlist: SpotifyPlaylist, position: Int? = nil) {
        guard let remote, remote.isConnected else {
            connectionEnded(failed: false)
            return
        }
        playbackError = nil
        let done: SPTAppRemoteCallback = { [weak self] _, error in
            if error != nil { Task { @MainActor in self?.showPlaybackError() } }
        }
        guard let position else {
            remote.playerAPI?.play(playlist.uri, callback: done)
            return
        }
        remote.contentAPI?.fetchContentItem(forURI: playlist.uri) { [weak self] item, _ in
            MainActor.assumeIsolated {
                guard let item = item as? SPTAppRemoteContentItem else {
                    self?.showPlaybackError()
                    return
                }
                self?.remote?.playerAPI?.play(item, skipToTrackIndex: position, callback: done)
            }
        }
    }

    private func showPlaybackError() {
        playbackError = "Spotify couldn't play that. Choosing a song needs Premium."
    }

    func playOrToggle(_ playlist: SpotifyPlaylist) {
        if playlist.id == currentPlaylistID { togglePlayback() } else { play(playlist) }
    }

    func togglePlayback() {
        if isPlaying {
            remote?.playerAPI?.pause(nil)
        } else {
            remote?.playerAPI?.resume(nil)
        }
    }

    func skipNext() { remote?.playerAPI?.skip(toNext: nil) }

    func skipPrevious() { remote?.playerAPI?.skip(toPrevious: nil) }
}

// The SDK calls its delegates on the main thread.
extension SpotifyModel: SPTAppRemoteDelegate, SPTAppRemotePlayerStateDelegate {
    nonisolated func appRemoteDidEstablishConnection(_ appRemote: SPTAppRemote) {
        MainActor.assumeIsolated { connected() }
    }

    nonisolated func appRemote(_ appRemote: SPTAppRemote, didFailConnectionAttemptWithError error: Error?) {
        // Usually just means Spotify isn't running; the screen then offers to open it.
        MainActor.assumeIsolated { connectionEnded(failed: false) }
    }

    nonisolated func appRemote(_ appRemote: SPTAppRemote, didDisconnectWithError error: Error?) {
        MainActor.assumeIsolated { connectionEnded(failed: false) }
    }

    nonisolated func playerStateDidChange(_ playerState: SPTAppRemotePlayerState) {
        MainActor.assumeIsolated { update(playerState) }
    }
}
