# HabitFlow (Android, Kotlin, Jetpack Compose)

Small Habits. Better Days. This is the first working version of the app, built from the HabitFlow design and workflow document.

## Open it
1. Install the latest **Android Studio** (it includes JDK 17).
2. **File > Open** and choose this `HabitFlow` folder. Wait for Gradle sync (needs internet the first time).
3. Press **Run** on an emulator or a phone with USB debugging.
If Android Studio asks to upgrade the Android Gradle Plugin or Gradle, accept it.

IMPORTANT: this code was written without being able to compile it. Expect to fix a few small compile errors on the first sync. Run `LogicTest` (streak rules) first: it has no Android dependencies.

## Get an APK to install on your phone
**Option A, Android Studio:** open the project, wait for sync, then **Build > Build Bundle(s) / APK(s) > Build APK(s)**. Android Studio shows a link to `app-debug.apk`. Copy it to your phone and open it (allow "install unknown apps" when asked).

**Option B, no Android Studio:** create a free GitHub account and a new repository, upload the contents of this folder (including the hidden `.github` folder), then open the **Actions** tab, run **Build APK**, and download `HabitFlow-debug-apk` from the finished run. If the build fails, open the run log and send me the first red error.

## What works
- Onboarding (5 steps, skippable, no sign-up), light/dark/system theme
- Home dashboard: progress ring, today's habits with one-tap completion, measurable habits (+/-), tiny version, routines, streaks, quick actions, daily message
- Habits: create, edit, pause, resume, archive, delete (with confirm), search, filters, categories, weekdays, reminder time, notes, templates (20)
- Habit detail: current/best streak, 30-day rate, month calendar where tapping a day corrects a record
- Streaks: respect each habit's schedule, non-scheduled days never break a streak, local date, one record per habit per day (unique index)
- Routines: builder (ordered steps, minutes, weekdays), 4 templates, step-by-step run mode with timer, skip/back, summary
- Insights: week (free) and month (Premium) completion, 7-day chart, 28-day heatmap, per-habit performance (Premium). All numbers come from stored records
- Achievements (6), journal and mood (private, on device), mood history
- Reminders: daily notification per habit with a Complete button, reschedule after reboot
- Data: export to JSON, restore from JSON, delete all data
- Free plan limits (10 habits, 3 routines, 30 journal entries) and a Premium screen
- Google test ads: banners on Home, Habits, Routines, Insights, plus an interstitial after every 3rd routine

## Not built yet (next steps)
- **Billing**: the Premium button shows "Billing is not connected" and never unlocks Premium. Integrate Google Play Billing (billing-ktx), verify purchases, then set the `premium` flag in `AppViewModel`. In debug builds, Profile has a switch to test Premium.
- **Ad consent (UMP)** for the UK, EU and Germany. Add Google's User Messaging Platform before loading ads. Replace the test ad IDs and AdMob app ID (AndroidManifest.xml, `ui/Ads.kt`).
- Share card, avatar photo, personal insight sentences, weekly review, snooze action, notifications panel, language and first-day-of-week settings, end date field, cloud backup, accounts, tablet layout, vector icons (emoji are used for now), Inter font.
- Real Privacy Policy and Terms text (drafts are in `ui/ProfileScreens.kt`; the Play Store needs a public privacy policy URL).

## Before publishing on Google Play
1. Change `applicationId` (`com.habitflow.app`) to your own and create a signing key (Build > Generate Signed Bundle).
2. Replace test ads and finish consent; complete Play Console "Data safety" (ads collect device identifiers) and content rating.
3. Add real icons and screenshots; test on several phones and Android versions; test notifications on Android 13+.
4. Upload the `.aab` file.

## Project map
- `data/`: Room entities and DAO (`Models.kt`, `Db.kt`), pure rules (`Logic.kt`), templates, JSON backup
- `AppViewModel.kt`: state and actions; `MainActivity.kt`: navigation
- `reminders/`: alarms and notification receivers
- `ui/`: theme, shared components, one file per screen group
