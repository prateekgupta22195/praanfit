import Foundation

struct Video: Decodable, Identifiable, Equatable {
    struct Thumbnail: Decodable, Equatable {
        let width: Int?
        let url: String?
    }

    let id: String
    let title: String?
    let channelTitle: String?
    let thumbnails: [Thumbnail]?

    var thumbnailURL: URL? {
        thumbnails?.max { ($0.width ?? 0) < ($1.width ?? 0) }?.url.flatMap(URL.init)
    }
}

enum VideoService {
    private static let allVideos = URL(string: "https://api.praanfit.app/videos/all")!

    static func videos() async throws -> [Video] {
        let (data, response) = try await URLSession.shared.data(from: allVideos)
        guard (response as? HTTPURLResponse)?.statusCode == 200 else {
            throw URLError(.badServerResponse)
        }
        return try JSONDecoder().decode([Video].self, from: data)
    }
}
