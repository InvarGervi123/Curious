# Curious

A pocket magazine for Android. Read about the ice on Mercury, explore a topic you enjoy, or let **Surprise me** pick a story for you.

Curious includes 50 original short articles written in simple English. The collection covers science, technology, psychology, history, nature, space, engineering and everyday phenomena. Each story links to a reference for further reading. There are no lessons to unlock, ads, subscriptions or accounts.

## Install

1. On Android 8.0 or newer, download [Curious 0.1.1](https://github.com/InvarGervi123/Curious/releases/download/v0.1.1/Curious-v0.1.1.apk).
2. Compare the file’s SHA-256 hash with the [release checksum](https://github.com/InvarGervi123/Curious/releases/download/v0.1.1/Curious-v0.1.1.apk.sha256).
3. Open the APK and follow Android’s prompts. Android may ask you to allow installation from your browser or file manager.

## Reading

- Read the entire collection offline in a black, edge-to-edge layout. Use **Aa** to change type size or opt into a daily notification. Android may delay the morning reminder to save power.
- **Save** keeps a story in **Saved**. **History** shows recently opened stories first.
- **Read Along** uses Android speech and prefers an installed offline English voice. Tap Play, Pause, Resume or Stop. Tap the speed to cycle from 0.75× to 2×. The reader scrolls with the highlighted word, or sentence when timing is unavailable. Resume restarts the current word or sentence.
- Tap a word, or long-press and drag to select text and choose **Translate selection**. Choose Hebrew or Russian to open Google Translate. The selected text is sent to Google through the external link. Translation and reference links require internet access.

Curious has no backend. Reading history, saved stories and preferences stay in app storage. The app requests notification access for daily stories and receives the boot event to restore enabled reminders.

## Build

Use JDK 21, Android SDK Platform 37.0 and Build Tools 36.0.0. Set `ANDROID_HOME` or point `sdk.dir` in an untracked `local.properties` file to your SDK. The Gradle wrapper downloads the build dependencies on first use.

```sh
git clone https://github.com/InvarGervi123/Curious.git
cd Curious
./gradlew assembleDebug
```

On Windows run `.\gradlew.bat assembleDebug`. The installable debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. For distribution, run `assembleRelease` and sign the unsigned APK with your own key using Android SDK Build Tools. A differently signed build cannot update the official APK in place.

## Architecture

A single Kotlin activity renders Material 3 screens with Jetpack Compose. `Magazine.kt` loads the bundled JSON assets, exposes SharedPreferences and schedules an inexact AlarmManager reminder. `ReadingText.kt` embeds a native TextView for Android selection controls. The reader uses Android TextToSpeech on demand.

Each article in `app/src/main/assets` contains a unique title, topic, body, source name and URL. Titles identify saved stories and history entries.

## License

Curious is distributed under the [Apache License 2.0](LICENSE). External references belong to their respective publishers.

