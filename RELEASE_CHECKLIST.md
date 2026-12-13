# Release Checklist for Agent Bridge Android

## Prerequisites for Build
- Android Studio Hedgehog or later
- Android SDK 34
- JDK 17
- Internet connection (for Gradle wrapper download)

## Build Steps
1. Download gradle-wrapper.jar from: https://github.com/gradle/gradle/raw/v8.4.0/gradle/wrapper/gradle-wrapper.jar
2. Place it in `gradle/wrapper/gradle-wrapper.jar`
3. Run: `./gradlew assembleDebug`
4. Or use Android Studio: Build → Build Bundle(s)/APK(s) → Build APK(s)

## Output
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`

## Manual Build (without Gradle wrapper)
1. Install kotlinc: `apt install kotlin`
2. Create JAR files manually with kotlinc
3. Package with aapt

## GitHub Actions
The automated build will:
- Compile the APK
- Sign it (release)
- Create a GitHub Release
- Upload the APK artifact

## Distribution
- APK will be available in GitHub Releases
- Can be installed via Shizuku Provider
