import Foundation
import SpotifyiOS
import UIKit

enum SpotifyConfig {
    static let clientID = "41cfe6b5306840f28fc6f7c2fb515771"
    static let scheme = "com.pg.praanfit"
    static let redirectURL = URL(string: "com.pg.praanfit://callback")!
}

struct SpotifyPlaylist: Decodable, Identifiable, Hashable {
    struct Image: Decodable, Hashable {
        let url: String
        let width: Int?
    }
    struct Owner: Decodable, Hashable { let display_name: String? }
    struct Tracks: Decodable, Hashable { let total: Int? }

    let id: String
    let name: String
    let images: [Image]?
    let owner: Owner?
    let tracks: Tracks?
    let items: Tracks?

    var trackCount: Int? { tracks?.total ?? items?.total }
    var imageURL: URL? {
        images?.max { ($0.width ?? 0) < ($1.width ?? 0) }.flatMap { URL(string: $0.url) }
    }
    var uri: String { "spotify:playlist:\(id)" }
}

/// A song and its place in the playlist, which is what playback needs.
struct PlaylistSong: Identifiable {
    let position: Int
    let title: String
    let artist: String
    let durationMs: Int
    var id: Int { position }
}

enum SpotifyError: LocalizedError {
    case notLoggedIn
    case http(Int)
    case login(String)

    var errorDescription: String? {
        switch self {
        case .notLoggedIn: "Not logged in to Spotify"
        case .http(let code): "Spotify request failed (\(code))"
        case .login(let reason): reason
        }
    }
}

/// Spotify's login (through the iOS SDK) and web API.
@MainActor
final class SpotifyAPI: NSObject {
    private static let sessionKey = "spotify.session"
    /// Capped, so a huge playlist doesn't mean dozens of requests.
    private static let maxSongs = 200

    var isLoggedIn: Bool { manager.session != nil }
    var accessToken: String? { manager.session?.accessToken }
    var onLogOut: (() -> Void)?

    private var loginContinuation: CheckedContinuation<Void, Error>?
    private var renewContinuation: CheckedContinuation<Void, Error>?
    private var renewTask: Task<Void, Error>?

    /// Without a token swap URL the SDK uses PKCE, so no server or client secret is needed.
    private lazy var manager: SPTSessionManager = {
        let configuration = SPTConfiguration(clientID: SpotifyConfig.clientID, redirectURL: SpotifyConfig.redirectURL)
        // Starts the Spotify app playing during login, so App Remote can connect without a second switch to it.
        configuration.playURI = ""
        let manager = SPTSessionManager(configuration: configuration, delegate: self)
        manager.session = Self.storedSession()
        return manager
    }()

    /// The SDK uses the Spotify app when it's installed, and Spotify's web page otherwise.
    func logIn() async throws {
        // Coming back from Spotify without answering reports nothing, so a new tap ends the old attempt.
        finishLogin(.failure(CancellationError()))
        try await withCheckedThrowingContinuation { continuation in
            loginContinuation = continuation
            manager.initiateSession(
                with: [.playlistModifyPublic, .userReadPrivate, .appRemoteControl],
                options: .default,
                campaign: nil
            )
        }
    }

    /// The redirect back from the Spotify app after logging in. False if no login is waiting for it.
    func handleLogin(url: URL) -> Bool {
        guard loginContinuation != nil else { return false }
        return manager.application(UIApplication.shared, open: url, options: [:])
    }

    func logOut() {
        manager.session = nil
        Keychain.write(Self.sessionKey, nil)
        onLogOut?()
    }

    func renewIfExpired() async throws {
        if manager.session?.isExpired == true { try await renew() }
    }

    /// One at a time: Spotify replaces the refresh token on use, so a second request with the
    /// old one would be rejected.
    private func renew() async throws {
        if let renewTask { return try await renewTask.value }
        let task: Task<Void, Error> = Task {
            guard manager.session != nil else { throw SpotifyError.notLoggedIn }
            try await withCheckedThrowingContinuation { continuation in
                renewContinuation = continuation
                manager.renewSession()
            }
        }
        renewTask = task
        defer { renewTask = nil }
        try await task.value
    }

    private func save(_ session: SPTSession) {
        manager.session = session
        let data = try? NSKeyedArchiver.archivedData(withRootObject: session, requiringSecureCoding: true)
        Keychain.write(Self.sessionKey, data?.base64EncodedString())
    }

    private static func storedSession() -> SPTSession? {
        guard let text = Keychain.read(sessionKey), let data = Data(base64Encoded: text) else { return nil }
        return try? NSKeyedUnarchiver.unarchivedObject(ofClass: SPTSession.self, from: data)
    }

    private func finishLogin(_ result: Result<Void, Error>) {
        loginContinuation?.resume(with: result)
        loginContinuation = nil
    }

    private func finishRenewal(_ result: Result<Void, Error>) {
        renewContinuation?.resume(with: result)
        renewContinuation = nil
    }

    private func get<T: Decodable>(_ path: String, _ query: [String: String], retried: Bool = false) async throws -> T {
        guard let token = accessToken else { throw SpotifyError.notLoggedIn }
        var components = URLComponents(string: "https://api.spotify.com/v1/\(path)")!
        components.queryItems = query.map { URLQueryItem(name: $0.key, value: $0.value) }
        var request = URLRequest(url: components.url!)
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")

        let (data, response) = try await URLSession.shared.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        if status == 401 && !retried {
            do {
                try await renew()
            } catch let error where !Self.isNetworkError(error) {
                // Spotify just answered, so it's the login that was rejected, not the network.
                logOut()
                throw SpotifyError.notLoggedIn
            }
            return try await get(path, query, retried: true)
        }
        guard status == 200 else { throw SpotifyError.http(status) }
        return try JSONDecoder().decode(T.self, from: data)
    }

    func workoutPlaylists() async throws -> [SpotifyPlaylist] {
        struct Response: Decodable {
            struct Page: Decodable { let items: [SpotifyPlaylist?]? }
            let playlists: Page?
        }
        let response: Response = try await get(
            "search", ["q": "workout", "type": "playlist", "market": "from_token", "limit": "10"]
        )
        return response.playlists?.items?.compactMap { $0 } ?? []
    }

    func songs(playlistID: String) async throws -> [PlaylistSong] {
        struct Artist: Decodable { let name: String? }
        struct Track: Decodable {
            let name: String?
            let artists: [Artist]?
            let duration_ms: Int?
        }
        // Spotify renamed "track" to "item"; accept either.
        struct Entry: Decodable {
            let item: Track?
            let track: Track?
        }
        struct Page: Decodable {
            let items: [Entry?]?
            let next: String?
        }

        var songs: [PlaylistSong] = []
        var offset = 0
        while offset < Self.maxSongs {
            let page: Page = try await get(
                "playlists/\(playlistID)/items",
                ["offset": "\(offset)", "limit": "50", "market": "from_token"]
            )
            let entries = page.items ?? []
            for (index, entry) in entries.enumerated() {
                guard let track = entry?.item ?? entry?.track else { continue }
                songs.append(PlaylistSong(
                    position: offset + index,
                    title: track.name ?? "",
                    artist: (track.artists ?? []).compactMap(\.name).joined(separator: ", "),
                    durationMs: track.duration_ms ?? 0
                ))
            }
            offset += entries.count
            if page.next == nil || entries.isEmpty { break }
        }
        return songs
    }

    private static func isNetworkError(_ error: Error) -> Bool {
        let error = error as NSError
        let underlying = error.userInfo[NSUnderlyingErrorKey] as? NSError
        return error.domain == NSURLErrorDomain || underlying?.domain == NSURLErrorDomain
    }
}

extension SpotifyAPI: SPTSessionManagerDelegate {
    nonisolated func sessionManager(manager: SPTSessionManager, didInitiate session: SPTSession) {
        Task { @MainActor in
            save(session)
            finishLogin(.success(()))
        }
    }

    nonisolated func sessionManager(manager: SPTSessionManager, didRenew session: SPTSession) {
        Task { @MainActor in
            save(session)
            finishRenewal(.success(()))
        }
    }

    /// Reports a failed login or a failed renewal.
    nonisolated func sessionManager(manager: SPTSessionManager, didFailWith error: Error) {
        Task { @MainActor in
            if renewContinuation != nil {
                finishRenewal(.failure(error))
            } else {
                finishLogin(.failure(SpotifyError.login("Spotify login failed: \(error.localizedDescription)")))
            }
        }
    }
}
