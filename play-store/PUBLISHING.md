# Publishing checklist: Google Play

Everything Play Console asks for, in the order you'll meet it. ✅ = ready in this repo, ✏️ = you need to do it.

## 1. Build a signed release bundle ✏️

Play needs an **Android App Bundle (.aab)** signed with your upload key.

1. Android Studio → **Build → Generate Signed App Bundle / APK → Android App Bundle**.
2. **Create new…** keystore (e.g. `D:\keys\examfocus-upload.jks`). **Back it up and never commit it.** `.gitignore` already excludes `*.jks` and `*.keystore`.
3. Pick the `release` variant. Output: `app/release/app-release.aab`.
4. In Play Console, accept **Play App Signing** (the default). Google then holds the app signing key, and your file is only the upload key.

Before each update, bump `versionCode` (and `versionName`) in `app/build.gradle.kts`.

> **Target SDK:** the app targets API 35. Google raises the minimum target API level every August. If Play Console warns about the target level, raise `compileSdk` and `targetSdk` to the version it asks for and re-test.

## 2. Create the app in Play Console ✏️

Go to https://play.google.com/console, then **Create app**. Name: `Exam-Week Focus Mode`. Type: App. Price: Free.

> **New personal developer accounts** must run a **closed test with at least 12 testers for 14 days** before production access unlocks. Upload the first .aab to **Testing → Closed testing** and invite classmates.

## 3. Store listing ✅

Text is in [`listing.md`](listing.md). Graphics are in this folder:

| Asset | File |
|---|---|
| App icon 512×512 | `icon-512.png` |
| Feature graphic 1024×500 | `feature-graphic-1024x500.png` |
| Phone screenshots (5) | `screenshots/phone/` |

To regenerate the graphics after a UI change, replace the captures in `screenshots/raw/` and run `python play-store/tools/render_assets.py`.

## 4. Privacy policy URL ✏️

Play needs a public web page, not a file upload. The policy is in [`privacy-policy.md`](privacy-policy.md). First fill in your support email, then pick one way to host it:

- **Repo is public:** use `https://github.com/ammar16287/ExamFocus/blob/main/play-store/privacy-policy.md`
- **Repo is private:** paste the text into a free page (Google Sites, or a public GitHub Gist) and use that URL.

## 5. App content declarations ✏️

Found under **Policy → App content**. Suggested answers based on the code:

| Section | Answer |
|---|---|
| **Privacy policy** | URL from step 4 |
| **Ads** | No, the app does not contain ads |
| **App access** | All functionality is available without special access (no login) |
| **Content rating** | Fill in the IARC questionnaire with Category *Utility / Productivity / Education* and answer **No** to violence, sexual content, gambling and user-generated content. Expected rating: Everyone / PEGI 3 |
| **Target audience** | **13–15, 16–17, 18+**. Selecting under-13 brings in the Families policy and extra review, so skip it unless you need it |
| **News app** | No |
| **Data safety** | See below |
| **Government app** | No |
| **Financial features** | None |
| **Health** | No |

### Data safety form

- **Does your app collect or share any of the required user data types?** → **No**
  (All data stays on the device and the app has no internet permission. Under Play's definitions, data processed only on the device is not "collected".)
- **Is all user data encrypted in transit?** → Not applicable (no data leaves the device)
- **Do you provide a way for users to request data deletion?** → Users can clear app data or uninstall

### Foreground service declaration

The app declares `FOREGROUND_SERVICE_SPECIAL_USE`, so Play Console will ask you to justify it:

- **Feature:** user-started study focus timer
- **Justification:** "The user starts a timed focus session. A foreground service keeps the countdown accurate while the screen is off and shows a persistent notification with the remaining time. It stops when the session ends."
- Play may ask for a **short video** (screen recording) of starting a session and seeing the timer notification. Record one on your phone with the built-in screen recorder.

### Sensitive permissions

- **Usage access** and **Display over other apps** have no Play declaration form. Reviewers do check that the listing explains them, and `listing.md` plus the privacy policy already do.

## 6. Release ✏️

1. **Testing → Closed testing** (or **Production** once unlocked) → **Create new release**, then upload `app-release.aab`.
2. Release notes: `First release: focus timer, app blocking, study streaks with friends and exam check-ins.`
3. **Review release → Start rollout.** The first review usually takes a few days.
