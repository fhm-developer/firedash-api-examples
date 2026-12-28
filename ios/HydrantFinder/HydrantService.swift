import Foundation

/// One hydrant, as the example server in `web-map/` returns it.
struct Hydrant: Decodable, Identifiable {
    let id: String
    let latitude: Double
    let longitude: Double
    let distanceFeet: Int
    let inService: Bool?   // nil means unknown
    let gpm: Double?       // nil means not listed
    let address: String
    let source: String
}

struct ServiceError: LocalizedError {
    let errorDescription: String?
}

/// Talks to YOUR server, never to FireDash directly.
///
/// Anything inside an app can be extracted from it, so an API key must not ship
/// in one. The server keeps the key; the app only knows the server's address.
struct HydrantService {
    /// The simulator reaches your Mac at localhost.
    var server = URL(string: "http://localhost:3000")!

    func nearby(latitude: Double, longitude: Double, feet: Int) async throws -> [Hydrant] {
        struct Reply: Decodable { let hydrants: [Hydrant] }
        struct Failure: Decodable { let error: String }

        let url = server.appending(path: "api/hydrants").appending(queryItems: [
            URLQueryItem(name: "latitude", value: String(latitude)),
            URLQueryItem(name: "longitude", value: String(longitude)),
            URLQueryItem(name: "distance", value: String(feet)),
        ])
        let (data, response) = try await URLSession.shared.data(from: url)
        guard (response as? HTTPURLResponse)?.statusCode == 200 else {
            let failure = try? JSONDecoder().decode(Failure.self, from: data)
            throw ServiceError(errorDescription: failure?.error ?? "The server sent an error.")
        }
        return try JSONDecoder().decode(Reply.self, from: data).hydrants
    }
}
