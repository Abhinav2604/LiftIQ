# LiftIQ

LiftIQ is a local-first Android strength-training and recovery tracker built with Kotlin, Jetpack Compose (Material 3), Room, Health Connect, and on-device Gemini Nano (`com.google.mlkit:genai-prompt`).

## Requirements

- **JDK 17** (`jvmToolchain(17)`)
- **Android SDK 36** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

## Local Build & Test

```bash
# Run JVM unit tests
./gradlew :app:testDebugUnitTest --no-daemon

# Build debug APK
./gradlew :app:assembleDebug --no-daemon

# Build release AAB (uses keystore.properties when present; see keystore.properties.example)
./gradlew :app:bundleRelease --no-daemon
```

Room schemas are exported to `app/schemas/` during compilation; commit any generated schema updates when changing database entities or versions.

## GitHub Actions (CI & Deployment)

CI verification and Google Play publishing are split into two separate workflows so everyday commits and PRs do not trigger release signing or Play uploads:

### 1. Android CI (`.github/workflows/ci.yml`)
- **Triggers:** Pushes to `main`, pull requests targeting `main` (ignoring doc-only changes such as `**.md`), and manual `workflow_dispatch`.
- **What it runs:**
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` (single Gradle invocation with build/configuration caching via `gradle/actions/setup-gradle@v4`)
  - Verifies `app/schemas/` has no uncommitted Room schema drift
  - Uploads the HTML unit test report only on failure (7-day retention)
- **Compute-saving guardrails:** `cancel-in-progress: true` per ref, `paths-ignore` for docs/meta files, and a 20-minute timeout.
- **Optional manual toggles (`workflow_dispatch`):**
  - `run_lint`: also runs `:app:lintDebug`
  - `upload_debug_apk`: uploads `app-debug.apk` as a 7-day workflow artifact for sideloading

Trigger manually on any branch with the GitHub CLI:

```bash
gh workflow run ci.yml --ref <branch>
gh workflow run ci.yml --ref <branch> -f upload_debug_apk=true -f run_lint=true
gh run watch
```

### 2. Deploy to Play Internal Testing (`.github/workflows/deploy-internal.yml`)
- **Triggers:** Only on `v*` tag pushes (e.g., `v1.3`) or manual `workflow_dispatch`.
- **What it runs:** Unit tests, signed `:app:bundleRelease` (using repository signing secrets), and upload of `app-release.aab` + `mapping.txt` to the Google Play `internal` track.

## Privacy

See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).
