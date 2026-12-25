# Tsvla Log

**An offline shift tracker for people paid by the hour in Georgia.** Record shifts, unpaid breaks and tips, then compare the amount you expected with what you received. *Tsvla* (ცვლა) means “shift” in Georgian.

The project includes an Android app built with Kotlin, Jetpack Compose and Room, plus a browser prototype for trying the calculation without installing an app. Amounts are in Georgian lari (GEL).

## Try a night shift in one minute

Download the [Russian](prototype/demo.html) or [Georgian](prototype/demo-ka.html) HTML file and open it locally in a browser. Pick an empty month and try this example.

| Step | Expected result |
| --- | --- |
| Enter a shift from 22:00 to 02:00 with a 30-minute unpaid break | 3 hours and 30 minutes of paid time |
| Set the hourly rate to ₾8 and add ₾2 in tips | ₾28 in wages plus ₾2 in tips |
| Record a monthly payment of ₾25 | The app shows a ₾5 shortfall |
| Reload the page in the same browser | The saved shift is still there |

The prototype also shows monthly totals and exports CSV files. It uses a separate browser storage key, leaving earlier prototype records intact. Use fictional figures for demonstrations and keep personal pay details out of screenshots and bug reports.

## How the calculation works

The [JavaScript calculation module](src/shift-math.cjs) uses integer tetri, the smallest unit of GEL. It counts minutes across midnight, subtracts unpaid breaks, rounds wages to the nearest tetri, then adds tips. A missing payment is treated separately from a recorded payment of zero.

Run the [calculation tests](test/shift-math.test.cjs) and browser logic tests from the repository root with Node.js 18 or later. No npm dependencies are required.

```sh
node --test
```

## Run the Android app

Open [android/](android/) in Android Studio with JDK 17 or 21 and Android SDK 36. The app targets Android 8.0 (API 26) and later. From the Android directory, build the debug APK and run the unit tests.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

On Windows, run `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`. Add a shift, close the app and reopen it to verify that the monthly total persists. The Android app stores records on the device and requests no internet permission.

## Pilot and documentation

The current build is a prototype with no store release. The pilot plan is to invite 8–10 hourly workers, see whether they return after logging their first shift and use their feedback to guide the next Android changes.

The following project notes are in Russian.

- [Android architecture and calculation rules](docs/ARCHITECTURE.md)
- [Product decisions, demand and advertising](docs/DECISION.md)
- [Seven-day pilot plan](docs/PILOT.md)
- [Device QA checklist](docs/DEVICE-QA.md)
- [Another walkthrough with an edited shift](docs/DEMO.md)
