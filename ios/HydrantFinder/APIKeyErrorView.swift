import SwiftUI

enum APIKeyProblem {
    case missing, rejected
}

/// Shown instead of the search when the app has no working API key.
struct APIKeyErrorView: View {
    let problem: APIKeyProblem

    var body: some View {
        ContentUnavailableView {
            Label(title, systemImage: "key.slash")
        } description: {
            Text(details)
        } actions: {
            switch problem {
            case .missing:
                Link("Create a developer account", destination: DeveloperPortal.register)
                    .buttonStyle(.borderedProminent)
                Link("I have an account", destination: DeveloperPortal.applications)
            case .rejected:
                Link("Check your applications", destination: DeveloperPortal.applications)
                    .buttonStyle(.borderedProminent)
            }
        }
    }

    private var title: String {
        switch problem {
        case .missing: "API key missing"
        case .rejected: "API key not accepted"
        }
    }

    private var details: String {
        switch problem {
        case .missing: "Add your FireDash API key to ios/Secrets.xcconfig, then build and run again."
        case .rejected: "FireDash didn't accept the key in ios/Secrets.xcconfig. Correct it, then build and run again."
        }
    }
}

#Preview("Missing") { APIKeyErrorView(problem: .missing) }
#Preview("Rejected") { APIKeyErrorView(problem: .rejected) }
