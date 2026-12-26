import Observation
import Sentry
import SwiftUI
import WebKit

/// The one YouTube player shared by the list and the full screen view. Moving the same web view
/// between them keeps position, sound and play state without reloading.
@MainActor
@Observable
final class VideoPlayerModel: NSObject {
    enum Status { case none, loading, ready, failed }

    private(set) var videoID: String?
    var expanded = false
    private(set) var status = Status.none
    /// Videos YouTube refuses to play here. Unlike `failed`, trying again won't help.
    private(set) var unplayable: Set<String> = []

    /// Goes up with every new web view, so the slot showing it knows to update.
    private(set) var generation = 0
    @ObservationIgnored private(set) var webView: WKWebView?
    // What the user last asked for, so a command sent before the player is ready isn't lost.
    @ObservationIgnored private var wantPlaying = true
    @ObservationIgnored private var suspended = false
    @ObservationIgnored private var loadTimeout: Task<Void, Never>?

    /// YouTube identifies embedding apps by a Referer built from the application id.
    private static let origin = "https://com.pg.praanfit"
    private static let networkError = -1

    /// Autoplay in the list: muted for a new video, unchanged state for the current one.
    func playInline(_ id: String) {
        wantPlaying = true
        if id == videoID && status != .failed {
            run("playVideo")
        } else {
            load(id, muted: true)
        }
    }

    /// Opens full screen. A video already loaded carries on exactly as it was.
    func expand(_ id: String) {
        if id != videoID || status == .failed { load(id, muted: false) }
        expanded = true
    }

    func retry() {
        if let videoID { load(videoID, muted: false) }
    }

    func pause() {
        wantPlaying = false
        run("pauseVideo")
    }

    /// The app went to the background.
    func suspend() {
        suspended = true
        pause()
    }

    /// The app is back. The list video carries on; full screen waits for the user.
    func resume() {
        guard suspended else { return }
        suspended = false
        guard !expanded, videoID != nil else { return }
        wantPlaying = true
        run("playVideo")
    }

    func release() {
        expanded = false
        loadTimeout?.cancel()
        webView?.configuration.userContentController.removeScriptMessageHandler(forName: "PraanFit")
        webView?.removeFromSuperview()
        webView = nil
        videoID = nil
        status = .none
    }

    private func load(_ id: String, muted: Bool) {
        let keepExpanded = expanded
        release()
        expanded = keepExpanded
        wantPlaying = true
        videoID = id
        // The id is written into the page's script, so it must be safe to put there.
        guard id.range(of: "^[A-Za-z0-9_-]+$", options: .regularExpression) != nil else {
            status = .failed
            return
        }

        let configuration = WKWebViewConfiguration()
        configuration.allowsInlineMediaPlayback = true
        configuration.mediaTypesRequiringUserActionForPlayback = []
        configuration.preferences.isElementFullscreenEnabled = true
        configuration.userContentController.add(MessageHandler(self), name: "PraanFit")

        let view = WKWebView(frame: .zero, configuration: configuration)
        view.isOpaque = false
        view.backgroundColor = .black
        view.scrollView.isScrollEnabled = false
        view.navigationDelegate = self
        view.loadHTMLString(Self.page(videoID: id, muted: muted), baseURL: URL(string: Self.origin))
        webView = view
        generation += 1
        status = .loading

        loadTimeout = Task { [weak self] in
            try? await Task.sleep(for: .seconds(15))
            guard !Task.isCancelled, let self, self.status == .loading else { return }
            self.status = .failed
        }
    }

    fileprivate func receive(ready: Bool, error: Int?) {
        if ready {
            loadTimeout?.cancel()
            status = .ready
            // The page starts playing as soon as it is ready; undo that if the user has moved on.
            if !wantPlaying { run("pauseVideo") }
        } else if let error {
            loadTimeout?.cancel()
            if error == Self.networkError {
                status = .failed
            } else if let videoID {
                unplayable.insert(videoID)
            }
        }
    }

    private func run(_ command: String) {
        guard status == .ready else { return }
        webView?.evaluateJavaScript("window.player && player.\(command) && player.\(command)()")
    }

    private static func page(videoID: String, muted: Bool) -> String {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <style>html, body, #player { margin: 0; width: 100%; height: 100%; background: #000; }</style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            function send(message) { window.webkit.messageHandlers.PraanFit.postMessage(message); }
            // For finding out why a video doesn't start by itself.
            function report(name, player) {
              send({ log: name + ': state ' + player.getPlayerState() + ', muted ' + player.isMuted()
                + ', asked muted \(muted), page ' + document.visibilityState
                + ', size ' + window.innerWidth + 'x' + window.innerHeight });
            }
            function onYouTubeIframeAPIReady() {
              window.player = new YT.Player('player', {
                videoId: '\(videoID)',
                playerVars: { autoplay: 1, mute: \(muted ? 1 : 0), playsinline: 1, origin: '\(origin)' },
                events: {
                  onReady: function (event) {
                    // iOS only autoplays muted video reliably, so `mute` is also set in playerVars.
                    if (\(muted)) event.target.mute();
                    event.target.playVideo();
                    send({ ready: true });
                    setTimeout(function () { report('2s after ready', event.target); }, 2000);
                  },
                  onStateChange: function (event) { report('state changed', event.target); },
                  onAutoplayBlocked: function (event) { report('autoplay blocked', event.target); },
                  onError: function (event) { send({ error: event.data }); }
                }
              });
            }
          </script>
          <script src="https://www.youtube.com/iframe_api" onerror="send({ error: \(networkError) })"></script>
        </body>
        </html>
        """
    }

    /// WebKit keeps a strong reference to the handler, so it only holds the model weakly.
    private final class MessageHandler: NSObject, WKScriptMessageHandler {
        weak var model: VideoPlayerModel?

        init(_ model: VideoPlayerModel) { self.model = model }

        func userContentController(_ controller: WKUserContentController, didReceive message: WKScriptMessage) {
            let body = message.body as? [String: Any]
            if let log = body?["log"] as? String {
                SentrySDK.logger.info("YouTube player \(log)")
                return
            }
            let ready = body?["ready"] as? Bool ?? false
            let error = (body?["error"] as? NSNumber)?.intValue
            MainActor.assumeIsolated { model?.receive(ready: ready, error: error) }
        }
    }
}

extension VideoPlayerModel: WKNavigationDelegate {
    // The page itself couldn't be loaded.
    func webView(
        _ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error
    ) {
        if webView === self.webView { status = .failed }
    }

    // Links tapped inside the player open in YouTube or Safari.
    func webView(
        _ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction
    ) async -> WKNavigationActionPolicy {
        guard navigationAction.navigationType == .linkActivated, let url = navigationAction.request.url else {
            return .allow
        }
        await UIApplication.shared.open(url)
        return .cancel
    }
}

/// The place where the shared player is currently shown.
struct PlayerSlot: UIViewRepresentable {
    let player: VideoPlayerModel
    /// Only this video is shown here, never the one the player held before.
    let videoID: String?
    let generation: Int

    func makeUIView(context: Context) -> UIView { UIView() }

    func updateUIView(_ container: UIView, context: Context) {
        guard player.videoID == videoID, let webView = player.webView, webView.superview !== container else { return }
        webView.removeFromSuperview()
        webView.frame = container.bounds
        webView.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        container.addSubview(webView)
    }
}

struct ExpandedPlayerView: View {
    @Environment(VideoPlayerModel.self) private var player
    @Environment(\.openURL) private var openURL

    var body: some View {
        ZStack(alignment: .bottom) {
            Color.black.ignoresSafeArea()
            PlayerSlot(player: player, videoID: player.videoID, generation: player.generation)
            if player.status == .failed {
                Button("Couldn't load the video. Tap to retry") { player.retry() }
                    .buttonStyle(.borderedProminent)
                    .padding()
            } else if let id = player.videoID, player.unplayable.contains(id) {
                Button("Can't play here. Open in YouTube") {
                    if let url = URL(string: "https://www.youtube.com/watch?v=\(id)") { openURL(url) }
                }
                .buttonStyle(.borderedProminent)
                .padding()
            }
        }
        .overlay(alignment: .topLeading) {
            Button {
                player.expanded = false
            } label: {
                Image(systemName: "xmark.circle.fill")
                    .font(.title)
                    .foregroundStyle(.white.opacity(0.8))
            }
            .accessibilityLabel("Close")
            .padding()
        }
    }
}
