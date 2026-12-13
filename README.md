# agent_bridge_android

Android APK bridge for **OpenClaw** (running in Termux) to execute commands via **Shizuku** on Android.

## Project Status

| Aspect | Status |
|--------|--------|
| Platform | Android (Java) |
| Target Device | Redmi 14C, Android 16 |
| Shizuku Version | 13.5 |
| OpenClaw Runtime | Termux |
| Build System | Gradle (wrapper status: needs recheck) |
| CI | GitHub Actions (known failure: `android-actions/setup-android@v3` sdkmanager fails on obsolete package `tools` before Gradle runs) |
| Overall | Pre-alpha — bridge not yet buildable |

## What This Does

This APK exposes a loopback-only HTTP listener on `127.0.0.1:18790` so that OpenClaw in Termux can send commands that are executed with elevated privileges via Shizuku's `UserService` API — not through an ordinary app shell.

### Endpoints

- **`GET /health`** — Unauthenticated health check. Returns JSON (e.g. `{"status":"ok"}`).
- **`POST /v1/exec`** — Authenticated command execution. Requires a valid token. Accepts JSON body with the command to execute and returns the output.

### Execution Model

Commands are executed through a **Shizuku `UserService`**, not through `Runtime.exec()` or app-process shell. Shizuku provides elevated privileges (ADB or root) that a regular app process cannot obtain. The service runs as an Android foreground service with a persistent notification.

## Agent Handoff Guide

Before making any changes, agents **must**:

1. **Inspect the actual repository tree** — `find . -type f` or GitHub file browser.
2. **Review git history** — `git log --oneline` to understand codebase evolution.
3. **Read `AGENTS.md`** — the authoritative agent guide with full requirements and working rules.
4. **Read `CONTRIBUTING.md`** — branch, PR, build, and artifact workflow.

### Key Rules for Agents

- Preserve all existing application source and history; do not rewrite or delete code.
- Fix build and CI incrementally, one issue at a time.
- Never claim build success without artifact evidence (APK exists + SHA-256 recorded).
- Do not ask the user for code knowledge or manual terminal work.
- Commit changes with descriptive messages and report the exact commit SHA.
- Do not add secrets, credentials, or personal data.
- Do not grant new access to third parties.

### Acceptance Criteria

- `./gradlew assembleDebug` succeeds
- APK artifact produced at `app/build/outputs/apk/debug/app-debug.apk`
- APK is installable on target device
- SHA-256 checksum of the APK is recorded
- `GET /health` on `127.0.0.1:18790` returns a valid response
- Authenticated `POST /v1/exec` path works end-to-end

### Known Issues

1. **CI failure**: `android-actions/setup-android@v3` fails with `sdkmanager` error on obsolete package `tools`. This occurs before the Gradle build step.
2. **Gradle wrapper**: Missing in latest inspection — must be rechecked against current tree.
3. **Source structure**: Java files exist in nested directories (each `.java` file inside a directory named after itself) — incorrect for an Android project.

## Repository Structure

```
.github/workflows/   — CI configuration
app/                 — Android application source
AGENTS.md/           — Agent handoff guide (directory)
build.gradle         — Root build configuration
gradle.properties    — Gradle settings
settings.gradle      — Project settings
CONTRIBUTING.md      — Contribution workflow
README.md            — This file
```

## License

No license file currently present. See repository settings for access control.
