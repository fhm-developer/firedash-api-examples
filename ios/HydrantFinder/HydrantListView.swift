import SwiftUI

struct HydrantListView: View {
    let service: HydrantService

    @State private var latitude = "32.546471"
    @State private var longitude = "-94.371426"
    @State private var hydrants: [Hydrant] = []
    @State private var message = "Enter a location, then tap Search."
    @State private var helpLink: URL?
    @State private var isKeyRejected = false
    @State private var isLoading = false

    var body: some View {
        if isKeyRejected {
            APIKeyErrorView(problem: .rejected)
        } else {
            search
        }
    }

    private var search: some View {
        NavigationStack {
            List {
                Section {
                    LabeledContent("Latitude") {
                        TextField("Latitude", text: $latitude)
                    }
                    LabeledContent("Longitude") {
                        TextField("Longitude", text: $longitude)
                    }
                    Button("Search") { Task { await runSearch() } }
                        .disabled(isLoading)
                    if let helpLink { Link("Open the Developer Portal", destination: helpLink) }
                } footer: {
                    Text(isLoading ? "Searching…" : message)
                }
                .keyboardType(.numbersAndPunctuation)
                .multilineTextAlignment(.trailing)

                Section {
                    ForEach(hydrants) { HydrantRow(hydrant: $0) }
                }
            }
            .navigationTitle("Hydrant Finder")
        }
    }

    private func runSearch() async {
        guard let latitude = Double(latitude), let longitude = Double(longitude) else {
            message = "Latitude and longitude must be numbers."
            return
        }
        isLoading = true
        helpLink = nil
        defer { isLoading = false }
        do {
            hydrants = try await service.nearby(latitude: latitude, longitude: longitude, feet: 1000)
            message = "\(hydrants.count) hydrant(s) within 1,000 ft."
        } catch ServiceError.keyRejected {
            isKeyRejected = true
        } catch is URLError {
            hydrants = []
            message = "Can't reach FireDash. Check your internet connection."
        } catch {
            hydrants = []
            message = error.localizedDescription
            helpLink = (error as? ServiceError)?.link
        }
    }
}

struct HydrantRow: View {
    let hydrant: Hydrant

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("\(hydrant.distanceFeet) ft · \(status)")
                .font(.headline)
                .foregroundStyle(hydrant.inService == false ? .red : .primary)
            Text(flow)
            if !hydrant.address.isEmpty { Text(hydrant.address) }
            Text("Source: \(hydrant.source)")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private var status: String {
        switch hydrant.inService {
        case true?: "In service"
        case false?: "Out of service"
        case nil: "Status unknown"
        }
    }

    private var flow: String {
        hydrant.gpm.map { "\($0.formatted()) GPM" } ?? "Flow not listed"
    }
}
