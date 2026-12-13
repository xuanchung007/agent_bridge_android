# AGENTS.md — Agent Handoff Guide for agent_bridge_android

## Project Goal

Build and maintain an Android APK that acts as a bridge between **OpenClaw** (running in Termux) and **Shizuku** on Android. The APK exposes a loopback-only HTTP listener on `127.0.0.1:18790` so that OpenClaw in Termux can send commands that are executed with elevated privileges via Shizuku's `UserService` API — not through an ordinary app shell.

## Target Device & Environment

- **Device:** Redmi 14C
- **Android version:** 16
- **Shizuku version:** 13.5
- **OpenClaw runtime:** Termux

## Architecture Requirements

### HTTP Listener
- Bind **exclusively** to loopback address `127.0.0.1` on port `18790`.
- Never expose the listener on `0.0.0.0` or any external interface.

### Endpoints
1. **`GET /health`** — Unauthenticated health-check endpoint. Returns a JSON body (e.g. `{"status":"ok"}`) so OpenClaw can verify the bridge is alive.
2. **`POST /v1/exec`** — Authenticated command-execution endpoint. Requires a valid token (see Token Protection below). Accepts a JSON body with the command to execute and returns the output.

### Execution Model
- Commands **must** be executed through a **Shizuku `UserService`**, not through a standard Android `Runtime.exec()` or app-process shell.
- Shizuku provides elevated privileges (ADB or root) that a regular app process cannot obtain. The `UserService` binder is obtained via Shizuku's API and used to run commands with the appropriate permission level.

### Foreground Service
- The HTTP server must run inside an Android **foreground service** with a persistent notification.
- This prevents the Android system from killing the service while the bridge is in use.
- The notification must be visible and describe the bridge's active state.

### Token Protection
- `POST /v1/exec` must require authentication via a shared secret token.
- The token is generated/stored by `TokenManager` and must be verified on every request.
- `GET /health` does **not** require a token.

### Honest Capability Limits
- Document clearly what the bridge **can** and **cannot** do.
- Shizuku's permission level depends on whether it is running in ADB mode or root mode.
- The bridge does not grant root by itself; it relies on Shizuku's existing privilege escalation.
- Some system-level operations may still be restricted even with Shizuku.

## Repository Structure

Before making any changes, agents must:
1. **Inspect the actual repository tree** — run `find . -type f` or use GitHub's file browser to see the current state.
2. **Review git history** — run `git log --oneline` to understand the evolution of the codebase.
3. **Identify structural issues** — e.g. nested directories where files should be, missing Gradle wrapper, etc.

## Build & CI Requirements

### Acceptance Criteria
- [ ] `./gradlew assembleDebug` succeeds
- [ ] APK artifact is produced at `app/build/outputs/apk/debug/app-debug.apk`
- [ ] APK is installable on the target device (Redmi 14C, Android 16)
- [ ] SHA-256 checksum of the APK is recorded
- [ ] `GET /health` on `127.0.0.1:18790` returns a valid response
- [ ] Authenticated `POST /v1/exec` path works end-to-end

### Known CI Failure
- **`android-actions/setup-android@v3`** fails with an `sdkmanager` error on the obsolete package `tools`.
- This failure occurs **before** the Gradle build step, so it blocks all builds.
- Fix: Update the CI workflow to use a supported Android SDK setup action or manually install the SDK.
- This is a CI infrastructure issue, not a code issue.

### Gradle Wrapper
- The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) was observed to be **missing** in the latest inspection.
- **Recheck against the current tree** — the wrapper may have been added or removed since the last inspection.
- If missing, generate it with `gradle wrapper --gradle-version X.Y` and commit the wrapper files.

## Agent Working Rules

1. **Inspect first** — Always read the actual repository tree and git history before making changes. Do not assume the state from documentation.
2. **Preserve working code** — Do not rewrite or delete existing application source code. Fix incrementally.
3. **Fix build and CI incrementally** — Address one issue at a time. Do not attempt sweeping changes.
4. **Never claim build success without artifact evidence** — Only report success if the APK artifact exists and its SHA-256 is recorded.
5. **Do not ask the user for code knowledge or manual terminal work** — Agents should be self-sufficient. Read the code, understand it, and fix it.
6. **Commit changes with descriptive messages** — Each commit should have a clear message describing what was changed and why.
7. **Report the exact commit SHA** — After committing, report the full SHA of the resulting commit.
8. **Do not add secrets, credentials, or personal data** — Never commit tokens, passwords, API keys, or personal information.
9. **Do not grant new access to third parties** — Do not add collaborators, change repository visibility, or modify access controls.

## Current Repository State (as of last inspection)

- **Branch:** `main`
- **Commits:** 14
- **Latest commit:** `dfdb282` — "Add Android CI workflow configuration"
- **Source files:** Java files exist but are in nested directories (each `.java` file is inside a directory named after itself) — this is incorrect for an Android project and needs to be fixed.
- **README.md:** Placeholder (contains only the project name)
- **Gradle wrapper:** Missing (needs verification)
- **CI:** Uses `android-actions/setup-android@v3` which has a known failure with the obsolete `tools` package
