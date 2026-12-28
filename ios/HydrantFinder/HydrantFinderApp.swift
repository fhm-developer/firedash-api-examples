import SwiftUI

@main
struct HydrantFinderApp: App {
    // Secrets.xcconfig -> Config.xcconfig -> Info.plist -> here
    private let apiKey = Bundle.main.object(forInfoDictionaryKey: "FireDashAPIKey") as? String ?? ""

    var body: some Scene {
        WindowGroup {
            if apiKey.isEmpty {
                APIKeyErrorView(problem: .missing)
            } else {
                HydrantListView(service: HydrantService(apiKey: apiKey))
            }
        }
    }
}
