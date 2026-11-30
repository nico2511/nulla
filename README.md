# Nulla

Nulla is an SMS messenger for Android. It is a **new product identity** (`app.nulla.sms`) built on the same codebase as [Quickdot](https://github.com/nico2511/quickdot), which is a fork of [Quik](https://github.com/quik-sms/quik) and continues [QKSMS](https://github.com/moezbhatti/qksms). Quik, QKSMS, and Quickdot are free software under the GNU General Public License v3; Nulla is released under the same license.

## Relationship to Quickdot (upstream)

- **Application id** : `app.nulla.sms` (distinct from Quickdot’s `app.quickdot.sms`).
- **Packages Kotlin** : unchanged from Quickdot (`com.moez.QKSMS`, `dev.octoshrimpy.quik`, etc.) so merges from Quickdot stay practical.
- **Git remote** : keep Quickdot as upstream when syncing fixes and features:

```bash
git remote add upstream https://github.com/nico2511/quickdot.git
git fetch upstream
# merge or rebase as needed onto your branch
```

## Features

- Scheduled messages
- Message backup
- Speech-to-text and text-to-speech integrated within the app
- Message blocking and archiving
- Voice messages
- Attachments of any type of file
- Message sorting
- Message pinning
- Delayed sending
- Quick reply from notifications
- Swipe actions
- Emoji reaction handling
- and much, much more

## Building from source

**JDK 17** is required (Kotlin 1.8 + kapt fails on JDK 21’s module restrictions). Example:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64   # adjust path on your OS
./gradlew :presentation:assembleFossDebug -Dorg.gradle.java.home="$JAVA_HOME"
```

Set `sdk.dir` in `local.properties` to your Android SDK path. Debug APK name: `Nulla-v<version>-debug.apk` under `presentation/build/outputs/apk/foss/debug/`.

## Download

Signed release builds for this repository will be attached to [GitHub releases](https://github.com/nico2511/nulla/releases) when tags are published.

## Reporting bugs

A great bug report contains a description of the problem and steps to reproduce the problem. We need to know what we're looking for and where to look for it.

When reporting a bug, please make sure to provide the following information:
- Steps to reproduce the issue
- Nulla version
- Device / OS information

## Contributing
Contributions are very welcome! Please see the [contributing guidelines](/CONTRIBUTING.md) for details.

## Translations
Translations live in `presentation/src/main/res`. See the [translation guidelines](/CONTRIBUTING.md#translate).

## Thank you

A special thank you to Jake ([@klinker41](https://github.com/klinker41)) and Luke Klinker ([@klinker24](https://github.com/klinker24)) for their work on [android-smsmms](https://github.com/klinker41/android-smsmms).

Nulla inherits Quickdot, based on Quik by [Marcos Jones](https://github.com/octoshrimpy). Quik continues QKSMS, created and maintained by Moez [moezbhatti](https://github.com/moezbhatti).

## License

Nulla is released under the **GNU General Public License v3.0 (GPLv3)**, the same license as Quik, QKSMS, and Quickdot. The license text is in [LICENSE](LICENSE).