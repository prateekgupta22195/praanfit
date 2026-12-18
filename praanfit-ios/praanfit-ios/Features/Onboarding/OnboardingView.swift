import SwiftUI

struct OnboardingView: View {
    @AppStorage("onboardingCompleted") private var onboardingCompleted = false
    @AppStorage("userGender") private var gender = ""
    @AppStorage("userWeight") private var weight = 70.0
    @AppStorage("sleepStartMinutes") private var sleepStart = 23 * 60
    @AppStorage("sleepEndMinutes") private var sleepEnd = 7 * 60
    @State private var step = 0

    var body: some View {
        VStack(spacing: 24) {
            Spacer()

            Image(systemName: "figure.strengthtraining.traditional")
                .font(.system(size: 60))
                .foregroundStyle(.green)

            Text("Welcome to PraanFit")
                .font(.largeTitle)
                .bold()

            Text("Your personal fitness companion")
                .font(.title3)
                .foregroundStyle(.secondary)

            Spacer()

            if step == 0 {
                genderSelection
            } else if step == 1 {
                weightEntry
            } else {
                sleepEntry
            }

            Spacer()
        }
        .padding()
    }

    private var genderSelection: some View {
        VStack(spacing: 16) {
            Text("Select your gender")
                .font(.title2)

            HStack(spacing: 16) {
                GenderButton(title: "Male", icon: "figure.stand", isSelected: gender == "male") {
                    gender = "male"
                }
                GenderButton(title: "Female", icon: "figure.stand.dress", isSelected: gender == "female") {
                    gender = "female"
                }
            }

            Button("Next") {
                step = 1
            }
            .buttonStyle(.borderedProminent)
            .tint(.green)
            .disabled(gender.isEmpty)
        }
    }

    private var weightEntry: some View {
        VStack(spacing: 16) {
            Text("Enter your weight")
                .font(.title2)

            HStack {
                TextField("Weight", value: $weight, format: .number)
                    .textFieldStyle(.roundedBorder)
                    .keyboardType(.decimalPad)
                Text("kg")
            }
            .frame(maxWidth: 200)

            Button("Next") {
                step = 2
            }
            .buttonStyle(.borderedProminent)
            .tint(.green)
        }
    }

    private var sleepEntry: some View {
        VStack(spacing: 16) {
            Text("When do you sleep?")
                .font(.title2)

            VStack {
                DatePicker("Bedtime", selection: timeBinding($sleepStart), displayedComponents: .hourAndMinute)
                DatePicker("Wake up", selection: timeBinding($sleepEnd), displayedComponents: .hourAndMinute)
            }
            .frame(maxWidth: 240)

            Button("Get Started") {
                onboardingCompleted = true
            }
            .buttonStyle(.borderedProminent)
            .tint(.green)
            .disabled(sleepStart == sleepEnd)
        }
    }

    /// Lets a DatePicker edit a time stored as minutes after midnight.
    private func timeBinding(_ minutes: Binding<Int>) -> Binding<Date> {
        Binding(
            get: {
                Calendar.current.date(
                    bySettingHour: minutes.wrappedValue / 60,
                    minute: minutes.wrappedValue % 60,
                    second: 0,
                    of: Date()
                ) ?? Date()
            },
            set: { date in
                let parts = Calendar.current.dateComponents([.hour, .minute], from: date)
                minutes.wrappedValue = (parts.hour ?? 0) * 60 + (parts.minute ?? 0)
            }
        )
    }
}

struct GenderButton: View {
    let title: String
    let icon: String
    let isSelected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack {
                Image(systemName: icon)
                    .font(.title)
                Text(title)
            }
            .frame(width: 100, height: 80)
            .background(isSelected ? Color.green.opacity(0.2) : Color.gray.opacity(0.1))
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(isSelected ? Color.green : Color.clear, lineWidth: 2)
            )
        }
        .foregroundStyle(isSelected ? .green : .primary)
    }
}
