import SwiftUI
import Sentry

@main
struct PraanFitApp: App {
    @AppStorage("onboardingCompleted") private var onboardingCompleted = false

    init() {
        SentrySDK.start { options in
            // The DSN is a public client key (safe to ship in the app).
            options.dsn = "https://2ac1d5efc792f31102afb0c4a6c93a61@o4505045496037376.ingest.us.sentry.io/4512616643166208"
            #if DEBUG
            options.debug = true
            options.environment = "debug"
            options.tracesSampleRate = 1.0
            #else
            options.environment = "production"
            options.tracesSampleRate = 0.1
            #endif
            options.enableLogs = true
            options.sendDefaultPii = false
        }
    }

    var body: some Scene {
        WindowGroup {
            if onboardingCompleted {
                ContentView()
            } else {
                OnboardingView()
            }
        }
    }
}
