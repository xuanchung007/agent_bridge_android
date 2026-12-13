# Contributing to agent_bridge_android

Thank you for your interest in contributing. This document describes the workflow for branching, pull requests, building, and artifact verification.

## Branch Strategy

- **`main`** is the primary branch. All changes should be made through feature branches.
- Create feature branches from `main` with descriptive names:
  - `fix/ci-setup-android` — for CI/build fixes
  - `feat/health-endpoint` — for new features
  - `docs/agent-handoff` — for documentation updates
- Branch naming convention: `type/description` where type is one of `fix`, `feat`, `docs`, `refactor`, `chore`.

## Pull Request Workflow

1. Fork or create a branch from `main`.
2. Make your changes with clear, atomic commits.
3. Push your branch and open a pull request against `main`.
4. The PR title should clearly describe the change (e.g., "Fix CI: replace android-actions/setup-android@v3").
5. The PR description should include:
   - What changed and why
   - How to verify the change
   - Any known limitations or follow-up work
6. A PR must pass CI (build + artifact upload) before merging.
7. Squash-merge is preferred to keep `main` history clean.

## Build Workflow

### Prerequisites
- JDK 17 (Temurin or equivalent)
- Android SDK (compileSdk 34+, build-tools, platform-tools)
- Gradle (or use the wrapper once available)

### Building Locally
```bash
# If Gradle wrapper is available:
./gradlew assembleDebug

# If wrapper is missing, generate it first:
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

### Build Output
- The debug APK is produced at: `app/build/outputs/apk/debug/app-debug.apk`
- Verify the artifact exists before claiming build success.

## Artifact Verification

After a successful build:

1. **Confirm the APK exists:**
   ```bash
   ls -la app/build/outputs/apk/debug/app-debug.apk
   ```

2. **Compute SHA-256 checksum:**
   ```bash
   sha256sum app/build/outputs/apk/debug/app-debug.apk
   ```

3. **Include the SHA-256 in the PR description or commit message.**

4. **Install on target device for testing:**
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

## CI Workflow

The CI pipeline (`.github/workflows/android.yml`) runs on:
- Push to `main`
- Pull requests targeting `main`

### CI Steps
1. Checkout code
2. Set up JDK 17
3. Set up Android SDK
4. Build with Gradle (`./gradlew assembleDebug`)
5. Upload APK artifact

### Known CI Issues
- **`android-actions/setup-android@v3`** fails with an `sdkmanager` error on the obsolete package `tools`. This occurs before the Gradle step. See `AGENTS.md` for details on fixing this.
- **Gradle wrapper may be missing.** If `./gradlew` is not found, the wrapper needs to be generated and committed.

## Commit Guidelines

- Write clear, concise commit messages.
- Reference what was fixed or added (e.g., "Fix CI: update Android SDK setup action").
- Do not include secrets, tokens, or personal data in commits.
- Do not commit build artifacts (APKs, .gradle cache, etc.).
- Each commit should represent a single logical change.

## Code Style

- Follow existing Java code style in the project.
- Keep changes minimal and focused.
- Do not rewrite or reformat existing working code unless necessary.
- Preserve the existing package structure: `com.xuanchung007.agentbridge`.

## Testing

Before submitting a PR:
1. Verify the project builds successfully.
2. Confirm the APK artifact is produced.
3. If possible, install on a test device and verify:
   - `GET /health` returns a valid response on `127.0.0.1:18790`
   - `POST /v1/exec` works with a valid token
4. Check that no existing functionality is broken.

## Security

- **Never commit secrets, API keys, tokens, or credentials.**
- **Never add personal data to the repository.**
- **Never grant new access to third parties** (no new collaborators, no changed visibility).
- The token used for `POST /v1/exec` authentication should be managed by `TokenManager` and never hardcoded in source.

## Questions?

If you are unsure about any aspect of the codebase, inspect the actual repository tree and git history first. Do not make assumptions — read the code and understand it before proposing changes.
