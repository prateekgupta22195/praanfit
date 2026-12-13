import SwiftUI

struct ReminderJob: Identifiable {
    let id = UUID()
    let title: String
    let message: String
    let icon: String
    var isEnabled: Bool
}

struct HomeView: View {
    @State private var reminders: [ReminderJob] = [
        ReminderJob(title: "Stay Hydrated", message: "Must be thirsty by now, have some water!", icon: "drop.fill", isEnabled: true),
        ReminderJob(title: "Look Far", message: "Relax your eyes by viewing things located far away", icon: "eye.fill", isEnabled: true),
        ReminderJob(title: "Stretch Hard", message: "Feeling lazy? Why don't you stretch a little!", icon: "figure.flexibility", isEnabled: true),
        ReminderJob(title: "Walk Around", message: "Sitting since long? Let's move around!", icon: "figure.walk", isEnabled: true)
    ]

    var body: some View {
        NavigationStack {
            List {
                ForEach($reminders) { $reminder in
                    HStack(spacing: 16) {
                        Image(systemName: reminder.icon)
                            .font(.title2)
                            .foregroundStyle(reminder.isEnabled ? .green : .gray)
                            .frame(width: 40)

                        VStack(alignment: .leading, spacing: 4) {
                            Text(reminder.title)
                                .font(.headline)
                            Text(reminder.message)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }

                        Spacer()

                        Toggle("", isOn: $reminder.isEnabled)
                            .labelsHidden()
                    }
                    .padding(.vertical, 4)
                }
            }
            .navigationTitle("PraanFit")
        }
    }
}

#Preview {
    HomeView()
}
