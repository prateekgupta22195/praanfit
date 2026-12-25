import SwiftUI

enum LoadState<Value> {
    case loading
    case content(Value, refreshError: String?)
    case failed(String)

    var value: Value? {
        if case .content(let value, _) = self { return value }
        return nil
    }

    /// Content already on screen survives a refresh, whether it succeeds or fails.
    @MainActor
    static func load(current: LoadState, _ block: () async throws -> Value) async -> LoadState {
        do {
            return .content(try await block(), refreshError: nil)
        } catch is CancellationError {
            return current
        } catch {
            if let value = current.value {
                return .content(value, refreshError: error.localizedDescription)
            }
            return .failed(error.localizedDescription)
        }
    }
}

struct LoadStateView<Value, Content: View>: View {
    let state: LoadState<Value>
    let retry: () -> Void
    @ViewBuilder let content: (Value) -> Content

    var body: some View {
        switch state {
        case .loading:
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        case .failed(let message):
            VStack(spacing: 8) {
                Text(message)
                    .foregroundStyle(.red)
                    .multilineTextAlignment(.center)
                Button("Retry", action: retry)
            }
            .padding()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        case .content(let value, let refreshError):
            VStack(spacing: 0) {
                if refreshError != nil {
                    Button("Refresh failed. Tap to retry.", action: retry)
                        .padding(8)
                }
                content(value)
            }
        }
    }
}
