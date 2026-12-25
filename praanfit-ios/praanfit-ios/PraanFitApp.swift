import SwiftData
import SwiftUI
import Sentry
import UserNotifications

@main
struct PraanFitApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    @AppStorage("onboardingCompleted") private var onboardingCompleted = false
    private let container: ModelContainer
    @State private var tracker: RunTracker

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
        do {
            container = try ModelContainer(for: RunRecord.self)
        } catch {
            fatalError("Could not open the run database: \(error)")
        }
        _tracker = State(initialValue: RunTracker(context: container.mainContext))
    }

    var body: some Scene {
        WindowGroup {
            if onboardingCompleted {
                ContentView()
                    .environment(tracker)
            } else {
                OnboardingView()
            }
        }
        .modelContainer(container)
    }
}

final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        ReminderScheduler.registerCategory()
        return true
    }

    // Reminders still show while the app is open.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        [.banner, .list, .sound]
    }

    @MainActor
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        guard response.actionIdentifier == ReminderScheduler.snoozeAction,
              let raw = response.notification.request.content.userInfo[ReminderScheduler.typeKey] as? String,
              let type = ReminderType(rawValue: raw)
        else { return }
        await ReminderScheduler.snooze(type)
    }
}
