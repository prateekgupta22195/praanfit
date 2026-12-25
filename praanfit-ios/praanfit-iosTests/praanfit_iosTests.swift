import XCTest
@testable import praanfit_ios

final class SleepScheduleTests: XCTestCase {
    private let night = SleepSchedule(startMinutes: 23 * 60, endMinutes: 7 * 60)

    func testWindowCrossingMidnight() {
        XCTAssertTrue(night.isAsleep(minute: 23 * 60))
        XCTAssertTrue(night.isAsleep(minute: 0))
        XCTAssertFalse(night.isAsleep(minute: 7 * 60))
        XCTAssertFalse(night.isAsleep(minute: 22 * 60 + 59))
        XCTAssertEqual(night.awakeMinutes, 16 * 60)
    }

    func testEqualTimesMeanNoWindow() {
        let none = SleepSchedule(startMinutes: 60, endMinutes: 60)
        XCTAssertFalse(none.isAsleep(minute: 60))
        XCTAssertEqual(none.awakeMinutes, 1440)
    }
}

final class ReminderPlanTests: XCTestCase {
    private let night = SleepSchedule(startMinutes: 23 * 60, endMinutes: 7 * 60)

    func testNoSlotFallsInSleepTime() {
        for interval in ReminderType.intervalOptions {
            let slots = ReminderPlan.slots(intervalMinutes: interval, sleep: night)
            XCTAssertFalse(slots.isEmpty, "\(interval)")
            XCTAssertFalse(slots.contains(where: night.isAsleep), "\(interval)")
        }
    }

    func testTwiceDaily() {
        XCTAssertEqual(ReminderPlan.slots(intervalMinutes: 720, sleep: night), [12 * 60 + 20, 17 * 60 + 40])
    }

    func testDefaultsFitTheLimitUnchanged() {
        let wanted = Dictionary(uniqueKeysWithValues: ReminderType.allCases.map {
            ($0, ReminderPlan.slots(intervalMinutes: $0.defaultIntervalMinutes, sleep: night))
        })
        XCTAssertEqual(ReminderPlan.fit(wanted), wanted)
    }

    func testOnlyFrequentRemindersAreThinned() {
        let wanted: [ReminderType: [Int]] = [
            .eye: ReminderPlan.slots(intervalMinutes: 15, sleep: night),
            .water: ReminderPlan.slots(intervalMinutes: 15, sleep: night),
            .walk: [600, 900],
        ]
        let fitted = ReminderPlan.fit(wanted)
        XCTAssertEqual(fitted.values.map(\.count).reduce(0, +), ReminderPlan.notificationBudget)
        XCTAssertEqual(fitted[.walk], [600, 900])
        XCTAssertEqual(Set(fitted[.eye]!).count, fitted[.eye]!.count)
    }
}

final class RouteFilterTests: XCTestCase {
    func testAccuracy() {
        XCTAssertTrue(RouteFilter.isAccurate(20))
        XCTAssertFalse(RouteFilter.isAccurate(21))
        XCTAssertFalse(RouteFilter.isAccurate(-1))
    }

    func testMoves() {
        XCTAssertFalse(RouteFilter.isRealMove(movedMeters: 3, seconds: 3, accuracyMeters: 5))
        XCTAssertTrue(RouteFilter.isRealMove(movedMeters: 8, seconds: 3, accuracyMeters: 5))
        XCTAssertFalse(RouteFilter.isRealMove(movedMeters: 8, seconds: 3, accuracyMeters: 20))
        XCTAssertFalse(RouteFilter.isRealMove(movedMeters: 100, seconds: 1, accuracyMeters: 5))
    }
}
