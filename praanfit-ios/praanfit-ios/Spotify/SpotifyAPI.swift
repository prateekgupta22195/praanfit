import AuthenticationServices
import CryptoKit
import Foundation
import SpotifyiOS
import UIKit

enum SpotifyConfig {
    static let clientID = "41cfe6b5306840f28fc6f7c2fb515771"
    static let scheme = "com.pg.praanfit"
    static let redirectURL = URL(string: "com.pg.praanfit://callback")!
    static let scopes = "playlist-modify-public user-read-private app-remote-control"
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

/// Spotify's web API and login (Authorization Code with PKCE: an app can't keep a client secret).
@MainActor
final class SpotifyAPI: NSObject, ASWebAuthenticationPresentationContextProviding {
    private static let accessKey = "spotify.access"
    private static let refreshKey = "spotify.refresh"
    /// Capped, so a huge playlist doesn't mean dozens of requests.
    private static let maxSongs = 200

    var isLoggedIn: Bool { Keychain.read(Self.refreshKey) != nil }
    var accessToken: String? { Keychain.read(Self.accessKey) }

    private var session: ASWebAuthenticationSession?
    private var refreshTask: Task<Void, Error>?
    private var appLogin: SPTSessionManager?
    private var appLoginContinuation: CheckedContinuation<Void, Error>?

    /// Through the Spotify app when it's installed, where the user is already signed in.
    /// Otherwise through Spotify's web page.
    func logIn() async throws {
        let manager = SPTSessionManager(
            configuration: SPTConfiguration(clientID: SpotifyConfig.clientID, redirectURL: SpotifyConfig.redirectURL),
            delegate: self
        )
        if manager.isSpotifyAppInstalled {
            try await logInWithApp(manager)
        } else {
            try await logInOnWeb()
        }
    }

    private func logInWithApp(_ manager: SPTSessionManager) async throws {
        // Coming back from Spotify without answering reports nothing, so a new tap ends the old attempt.
        finishAppLogin(.failure(CancellationError()))
        appLogin = manager
        try await withCheckedThrowingContinuation { continuation in
            appLoginContinuation = continuation
            // Must match `SpotifyConfig.scopes`.
            manager.initiateSession(
                with: [.playlistModifyPublic, .userReadPrivate, .appRemoteControl],
                options: .default,
                campaign: nil
            )
        }
    }

    /// The redirect back from the Spotify app after logging in. False if no login is waiting for it.
    func handleLogin(url: URL) -> Bool {
        guard appLoginContinuation != nil, let appLogin else { return false }
        return appLogin.application(UIApplication.shared, open: url, options: [:])
    }

    private func finishAppLogin(_ result: Result<Void, Error>) {
        appLoginContinuation?.resume(with: result)
        appLoginContinuation = nil
        appLogin = nil
    }

    private func logInOnWeb() async throws {
        let verifier = Self.randomVerifier()
        let challenge = Data(SHA256.hash(data: Data(verifier.utf8))).base64URL
        let state = UUID().uuidString

        var components = URLComponents(string: "https://accounts.spotify.com/authorize")!
        components.queryItems = [
            URLQueryItem(name: "client_id", value: SpotifyConfig.clientID),
            URLQueryItem(name: "response_type", value: "code"),
            URLQueryItem(name: "redirect_uri", value: SpotifyConfig.redirectURL.absoluteString),
            URLQueryItem(name: "scope", value: SpotifyConfig.scopes),
            URLQueryItem(name: "code_challenge_method", value: "S256"),
            URLQueryItem(name: "code_challenge", value: challenge),
            URLQueryItem(name: "state", value: state),
        ]
        let authorizeURL = components.url!

        let callback: URL = try await withCheckedThrowingContinuation { continuation in
            let session = ASWebAuthenticationSession(
                url: authorizeURL, callbackURLScheme: SpotifyConfig.scheme
            ) { url, error in
                if let url {
                    continuation.resume(returning: url)
                } else {
                    continuation.resume(throwing: error ?? SpotifyError.login("Spotify login was not completed"))
                }
            }
            session.presentationContextProvider = self
            self.session = session
            if !session.start() {
                continuation.resume(throwing: SpotifyError.login("Couldn't open Spotify login"))
            }
        }
        session = nil

        let items = URLComponents(url: callback, resolvingAgainstBaseURL: false)?.queryItems ?? []
        guard items.first(where: { $0.name == "state" })?.value == state,
              let code = items.first(where: { $0.name == "code" })?.value
        else {
            let reason = items.first(where: { $0.name == "error" })?.value ?? "no code returned"
            throw SpotifyError.login("Spotify login failed: \(reason)")
        }
        try await requestToken([
            "grant_type": "authorization_code",
            "code": code,
            "redirect_uri": SpotifyConfig.redirectURL.absoluteString,
            "code_verifier": verifier,
        ])
    }

    nonisolated func presentationAnchor(for session: ASWebAuthenticationSession) -> ASPresentationAnchor {
        MainActor.assumeIsolated {
            UIApplication.shared.connectedScenes
                .compactMap { ($0 as? UIWindowScene)?.keyWindow }
                .first ?? ASPresentationAnchor()
        }
    }

    func logOut() {
        Keychain.write(Self.accessKey, nil)
        Keychain.write(Self.refreshKey, nil)
    }

    /// One at a time: Spotify replaces the refresh token on use, so a second request with the
    /// old one would be rejected and log the user out.
    func refresh() async throws {
        if let refreshTask { return try await refreshTask.value }
        let task = Task { try await performRefresh() }
        refreshTask = task
        defer { refreshTask = nil }
        try await task.value
    }

    private func performRefresh() async throws {
        guard let refreshToken = Keychain.read(Self.refreshKey) else { throw SpotifyError.notLoggedIn }
        do {
            try await requestToken(["grant_type": "refresh_token", "refresh_token": refreshToken])
        } catch SpotifyError.http(400) {
            // A rejected refresh token means logging in again.
            logOut()
            throw SpotifyError.notLoggedIn
        }
    }

    private struct Token: Decodable {
        let access_token: String
        let refresh_token: String?
    }

    private func requestToken(_ fields: [String: String]) async throws {
        var request = URLRequest(url: URL(string: "https://accounts.spotify.com/api/token")!)
        request.httpMethod = "POST"
        request.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
        var allowed = CharacterSet.alphanumerics
        allowed.insert(charactersIn: "-._~")
        request.httpBody = fields.merging(["client_id": SpotifyConfig.clientID]) { $1 }
            .map { "\($0.key)=\($0.value.addingPercentEncoding(withAllowedCharacters: allowed) ?? "")" }
            .joined(separator: "&")
            .data(using: .utf8)

        let (data, response) = try await URLSession.shared.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        guard status == 200 else { throw SpotifyError.http(status) }
        let token = try JSONDecoder().decode(Token.self, from: data)
        Keychain.write(Self.accessKey, token.access_token)
        if let refresh = token.refresh_token { Keychain.write(Self.refreshKey, refresh) }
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
            try await refresh()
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

    private static func randomVerifier() -> String {
        var generator = SystemRandomNumberGenerator()
        return Data((0..<48).map { _ in UInt8.random(in: .min ... .max, using: &generator) }).base64URL
    }
}

extension SpotifyAPI: SPTSessionManagerDelegate {
    nonisolated func sessionManager(manager: SPTSessionManager, didInitiate session: SPTSession) {
        let access = session.accessToken
        let refresh = session.refreshToken
        Task { @MainActor in
            Keychain.write(Self.accessKey, access)
            Keychain.write(Self.refreshKey, refresh)
            finishAppLogin(.success(()))
        }
    }

    nonisolated func sessionManager(manager: SPTSessionManager, didFailWith error: Error) {
        let reason = error.localizedDescription
        Task { @MainActor in
            finishAppLogin(.failure(SpotifyError.login("Spotify login failed: \(reason)")))
        }
    }
}

private extension Data {
    var base64URL: String {
        base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }
}
