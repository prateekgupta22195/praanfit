import SwiftUI

/// Two time pickers for the start and end of sleep, stored as minutes after midnight.
struct SleepTimeFields: View {
    @Binding var start: Int
    @Binding var end: Int

    var body: some View {
        DatePicker("Bedtime", selection: date($start), displayedComponents: .hourAndMinute)
        DatePicker("Wake up", selection: date($end), displayedComponents: .hourAndMinute)
    }

    private func date(_ minutes: Binding<Int>) -> Binding<Date> {
        Binding(
            get: { Self.date(minutes: minutes.wrappedValue) },
            set: { date in
                let parts = Calendar.current.dateComponents([.hour, .minute], from: date)
                minutes.wrappedValue = (parts.hour ?? 0) * 60 + (parts.minute ?? 0)
            }
        )
    }

    static func date(minutes: Int) -> Date {
        Calendar.current.date(bySettingHour: minutes / 60, minute: minutes % 60, second: 0, of: Date()) ?? Date()
    }

    /// Follows the device's 12 or 24 hour setting.
    static func format(minutes: Int) -> String {
        date(minutes: minutes).formatted(date: .omitted, time: .shortened)
    }
}
