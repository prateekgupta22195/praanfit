import SwiftUI

struct VideosView: View {
    @Environment(VideoPlayerModel.self) private var player
    @State private var state: LoadState<[Video]> = .loading
    @State private var playingID: String?
    @State private var layout = FeedLayout()

    var body: some View {
        NavigationStack {
            LoadStateView(state: state, retry: { Task { await load() } }) { videos in
                if videos.isEmpty {
                    ContentUnavailableView("No videos available yet", systemImage: "play.rectangle")
                } else {
                    feed(videos)
                }
            }
            .navigationTitle("Workout Videos")
            .task { if state.value == nil { await load() } }
            .onDisappear {
                // Covering the list with the full screen player isn't leaving it.
                if !player.expanded {
                    player.release()
                    playingID = nil
                }
            }
        }
    }

    private func load() async {
        if state.value == nil { state = .loading }
        state = await .load(current: state) { try await VideoService.videos() }
    }

    private func feed(_ videos: [Video]) -> some View {
        GeometryReader { viewport in
            ScrollView {
                LazyVStack(spacing: 12) {
                    ForEach(videos) { video in
                        card(video, width: viewport.size.width - 32)
                    }
                }
                .padding(.horizontal, 16)
            }
            .coordinateSpace(name: "feed")
            .refreshable { await load() }
            .onPreferenceChange(CardFramesKey.self) { frames in
                let height = viewport.size.height
                Task { @MainActor in
                    layout.frames = frames
                    layout.height = height
                    choose(frames, viewportHeight: height)
                }
            }
            // Coming back to the tab moves nothing, so the preference above doesn't fire.
            .onAppear { choose(layout.frames, viewportHeight: layout.height) }
        }
    }

    /// Autoplays the card that is more than half visible and nearest the centre.
    private func choose(_ frames: [String: CGRect], viewportHeight: CGFloat) {
        let visible = frames.filter { _, frame in
            min(frame.maxY, viewportHeight) - max(frame.minY, 0) > frame.height / 2
        }
        let best = visible.min {
            abs($0.value.midY - viewportHeight / 2) < abs($1.value.midY - viewportHeight / 2)
        }?.key
        if best != playingID {
            if !player.expanded { player.pause() }
            playingID = best
        }
    }

    private func card(_ video: Video, width: CGFloat) -> some View {
        // YouTube requires an embedded player to be at least 200pt each way.
        let height = max(width * 9 / 16, 200)
        let playing = !player.expanded && playingID == video.id && !player.unplayable.contains(video.id)

        return VStack(alignment: .leading, spacing: 0) {
            Group {
                if playing {
                    PlayerSlot(player: player, videoID: video.id, generation: player.generation)
                        // Waits for scrolling to rest, so flicking past doesn't load every video.
                        .task(id: video.id) {
                            try? await Task.sleep(for: .milliseconds(300))
                            if !Task.isCancelled { player.playInline(video.id) }
                        }
                } else {
                    AsyncImage(url: video.thumbnailURL) { image in
                        image.resizable().scaledToFill()
                    } placeholder: {
                        Color.gray.opacity(0.2)
                    }
                    .frame(width: width, height: height)
                    .clipped()
                    .contentShape(Rectangle())
                    .onTapGesture { open(video) }
                }
            }
            .frame(width: width, height: height)

            Button {
                open(video)
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "play.rectangle.fill")
                        .foregroundStyle(Color.accentColor)
                    VStack(alignment: .leading) {
                        Text(video.title ?? "Untitled")
                            .font(.headline)
                            .lineLimit(2)
                            .multilineTextAlignment(.leading)
                        Text(video.channelTitle ?? "")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                }
                .padding(12)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .background(GeometryReader { proxy in
            Color.clear.preference(key: CardFramesKey.self, value: [video.id: proxy.frame(in: .named("feed"))])
        })
    }

    private func open(_ video: Video) {
        playingID = video.id
        player.expand(video.id)
    }
}

/// Where the cards were last. A class, so that scrolling doesn't redraw the screen.
private final class FeedLayout {
    var frames: [String: CGRect] = [:]
    var height: CGFloat = 0
}

private struct CardFramesKey: PreferenceKey {
    static var defaultValue: [String: CGRect] = [:]

    static func reduce(value: inout [String: CGRect], nextValue: () -> [String: CGRect]) {
        value.merge(nextValue()) { $1 }
    }
}
