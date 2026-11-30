# Nulla

**Nulla** is an SMS messenger for Android (`app.nulla.sms`), built on **[Quik](https://github.com/quik-sms/quik) v4.3.7** (fork of QKSMS, GPLv3).

Reply quotes and **Nulla Pro** (`nulla_pro`) were ported from [Quickdot](https://github.com/nico2511/quickdot). Everything else follows upstream Quik with a **Rams** visual theme (Inter + Space Mono, palette via theme attributes) and a **People / Services** inbox split with a bottom dock.

## Base upstream

| Item | Value |
|------|--------|
| Quik tag | `v4.3.7` (`4b942fe71ceaa56f43266de115d14aa5b30d99db`) |
| Remote | `git remote add quik https://github.com/quik-sms/quik.git` |
| Kotlin packages | Unchanged (`dev.octoshrimpy.quik`, `com.moez.QKSMS`) for easier merges |

## Build

Requires **JDK 17** (Kotlin kapt on JDK 21 is unsupported in this tree).

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
./gradlew :presentation:assembleFossDebug -Dorg.gradle.java.home="$JAVA_HOME"
```

Play flavor (billing): `:presentation:assemblePlayDebug`. Set `PLAY_LICENSE_KEY` for release license checks.

## License

Nulla is free software under **GNU GPLv3**, same as Quik/QKSMS. See `LICENSE` and the in-app **About** screen for credits.