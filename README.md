<p align="center"><img src="docs/logo.svg" width="128" alt="ExamFocus logo"></p>

# Exam-Week Focus Mode (Android)

A calm study timer for exam season. It blocks distracting apps during focus sessions, tracks daily study streaks you can swap with friends, and sends gentle check-ins in the weeks before your exams.

**Stack:** Kotlin · Jetpack Compose (Material 3) · DataStore · WorkManager · minSdk 26 / targetSdk 35
**Package:** `com.ammar.examfocus`

## Open & run
1. Unzip, then in Android Studio choose **File → Open** and pick the `ExamFocus` folder.
2. Let Gradle sync. It downloads Gradle 8.11.1, AGP 8.7.3 and Kotlin 2.0.21. Accept any upgrade prompts if you want.
3. Run on a device or emulator with Android 8.0 or later.

## Screens
| Screen | What's on it |
|---|---|
| Onboarding | 4 intro pages and your name (first launch only) |
| Home | Greeting, streak card with today vs goal, a start button, exam countdown, weekly chart, top buddies, tip of the day |
| Focus | Timer ring, start/pause/end/skip break, session and break lengths, today's stats, blocking status and permissions |
| Buddies | Share your streak, add a friend from their link or code, leaderboard |
| Settings | Name, **theme (System/Light/Dark)**, **5 accent colours**, wallpaper colours (Android 12+), timer and goal sliders, blocked apps, exams, check-in frequency, reset |
| How to use | 8-step guide and FAQ |
| About | Features, privacy, version |
| My exams | Add, list and delete exams with a date picker |
| Blocked apps | Searchable list of installed apps with icons and permission helpers |

## How the main features work
- **Timer:** `FocusService` is a foreground service, so the countdown keeps running with the screen off. The notification shows a live countdown with Pause, Resume, End and Skip break buttons. A completed session counts toward your streak. Ending early still adds your minutes.
- **App blocking:** uses *Usage access* (`UsageStatsManager`) to see which app is in front. If it's a blocked app, `BlockedActivity` appears over it (this needs *Display over other apps*). Without that permission you get a notification nudge instead. It doesn't use an Accessibility Service, which keeps it safer for Play policy.
- **Streaks with friends:** there's no server. "Share my streak" sends a message with an `examfocus://buddy?c=EF1-…` link and code. When your friend taps the link or pastes the message, you appear on their leaderboard. Sharing again updates the numbers.
- **Gentle check-ins:** WorkManager runs every 2, 3, 4 or 6 hours (your choice, or off). A check-in is only sent when an exam is within 21 days, outside 10 PM to 8 AM, and when no session is running. The message changes based on your progress that day.

## Before you publish on Google Play
- **Foreground service type `specialUse`:** in Play Console, declare it and explain it as a user-started study timer that blocks apps.
- **Usage access and overlay:** explain both in your privacy policy and Data safety form. All data stays on the device.
- If you want buddies to update live without re-sharing, the next step is a Firebase backend (Firestore plus anonymous Auth). `AppRepository` is the single place to add it.
- Some phones (Xiaomi, Oppo, Vivo, Samsung) can stop background services. Tell users to turn off battery optimisation. This is also in the in-app FAQ.

## Project layout
```
app/src/main/java/com/ammar/examfocus/
├── FocusApp.kt, MainActivity.kt, Notifications.kt
├── data/       Models, AppRepository (DataStore), BuddyCode
├── focus/      FocusTimer (state), FocusService, AppBlocker, BlockedActivity
├── checkin/    CheckInWorker, messages, scheduler
└── ui/         AppNav, MainViewModel, theme/, screens/
```
