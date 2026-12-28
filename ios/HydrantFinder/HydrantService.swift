import Foundation

struct Hydrant: Identifiable {
    let id: String
    let latitude: Double
    let longitude: Double
    let distanceFeet: Int
    let inService: Bool?   // nil means unknown
    let gpm: Double?       // nil means not listed
    let address: String
    let source: String     // always show this for outside data
}

enum ServiceError: LocalizedError {
    case keyRejected
    case subscriptionNeeded
    case tooManyRequests(retryAfter: String)
    case other(String)

    var errorDescription: String? {
        switch self {
        case .keyRejected: "FireDash didn't accept this API key."
        case .subscriptionNeeded: "Your free evaluation has ended, or this key needs a subscription."
        case .tooManyRequests(let seconds): "Too many requests. Try again in \(seconds) seconds."
        case .other(let message): message
        }
    }

    /// Where to fix it, if there is somewhere.
    var link: URL? {
        if case .subscriptionNeeded = self { DeveloperPortal.subscribe } else { nil }
    }
}

/// Calls the live FireDash API with your own key.
struct HydrantService {
    let apiKey: String

    private static let endpoint = URL(string: "https://api.firedash.us/v3/hydrants")!

    /// Hydrants near a point, nearest first. `feet` can be up to 2,640.
    func nearby(latitude: Double, longitude: Double, feet: Int) async throws -> [Hydrant] {
        var request = URLRequest(url: Self.endpoint.appending(queryItems: [
            URLQueryItem(name: "latitude", value: String(latitude)),
            URLQueryItem(name: "longitude", value: String(longitude)),
            URLQueryItem(name: "distance", value: String(feet)),
        ]))
        request.setValue(apiKey, forHTTPHeaderField: "fd-api-key")
        request.timeoutInterval = 30

        let (data, response) = try await URLSession.shared.data(for: request)
        let http = response as? HTTPURLResponse
        guard http?.statusCode == 200 else {
            throw Self.error(status: http?.statusCode ?? 0, data: data,
                             retryAfter: http?.value(forHTTPHeaderField: "Retry-After"))
        }
        return try JSONDecoder().decode(Reply.self, from: data).response.hydrants.map(\.hydrant)
    }

    private static func error(status: Int, data: Data, retryAfter: String?) -> ServiceError {
        switch status {
        case 401:
            return .keyRejected
        case 402:
            return .subscriptionNeeded
        case 429:
            return .tooManyRequests(retryAfter: retryAfter ?? "60")
        default:
            let failure = try? JSONDecoder().decode(Failure.self, from: data)
            return .other(failure?.response.error ?? "The API sent an error (\(status)).")
        }
    }
}

// MARK: - What the API sends

// Every reply is wrapped: {"response": ...}
private struct Reply: Decodable {
    struct Body: Decodable { let hydrants: [Row] }
    let response: Body
}

private struct Failure: Decodable {
    struct Body: Decodable { let error: String }
    let response: Body
}

private struct Row: Decodable {
    let hydrantId: String
    let latitude, longitude: Number?
    let distance_in_feet, distance: Number?
    let status, gpm: Number?
    let street1, city, state: String?
    let is_external: Bool?
    let source_label, source_name: String?

    var hydrant: Hydrant {
        let flow = gpm?.value ?? 0
        return Hydrant(
            id: hydrantId,
            latitude: latitude?.value ?? 0,
            longitude: longitude?.value ?? 0,
            distanceFeet: Int(((distance_in_feet ?? distance)?.value ?? 0).rounded()),
            inService: status?.value == 1 ? true : status?.value == 0 ? false : nil,
            gpm: flow > 0 ? flow : nil,
            address: [street1, city, state].compactMap { $0 }.filter { !$0.isEmpty }.joined(separator: ", "),
            source: is_external == true ? source_label ?? source_name ?? "Public map data" : "Agency record"
        )
    }
}

/// Most numbers arrive as strings, so accept either.
private struct Number: Decodable {
    let value: Double?

    init(from decoder: Decoder) throws {
        let container = try decoder.singleValueContainer()
        if let number = try? container.decode(Double.self) {
            value = number
        } else {
            value = Double(try container.decode(String.self))
        }
    }
}
