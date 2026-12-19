# CallBridge mobile

Android phone client (Kotlin, minSdk 29 / targetSdk 35). Scaffold task only — call detection, Room, WorkManager, pairing land in build phases per `Documentation/Requirements.md` §8.

## Toolchain

- JDK 17 (temurin) + Android SDK 35 (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)
- Gradle wrapper: 8.14.9 · AGP 8.13.2 · Kotlin 2.5.0

## Open / build

```bash
cd mobile
export JAVA_HOME=<jdk17-home>          # or system java 17
export ANDROID_HOME=<android-sdk>      # also written in local.properties (git-ignored)
./gradlew :app:assembleDebug
```

Debug build config points at `http://10.0.2.2:5000` (local backend via emulator). Physical devices: change `API_BASE_URL` in `app/build.gradle.kts` to the dev machine's LAN IP.

Toolchain install used for this scaffold (user-local, no sudo):
```
~/.local/opt/jdk17        (Temurin 17.0.21)
~/.local/opt/gradle       (8.14.9)
~/android-sdk             (cmdline-tools + platform 35)
```
