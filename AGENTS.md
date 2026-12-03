# NeuralKey / Ai Keyboard — Agent Instructions

## Git & GitHub Push Policy
- **Push only on explicit request:** Keep changes local until the user explicitly asks to push to GitHub.
- When the user asks to push, verify `.\gradlew.bat testDebugUnitTest` passes, commit the changes, and push to `origin main`.

## Releases & In-App Update Detection
- `GitHubReleaseUpdater` detects updates by comparing the latest GitHub Release `tag_name` (`v<version>`) against `BuildConfig.VERSION_NAME`, then downloads the attached `.apk` asset.
- Every release push to `main` must bump the version so installed apps detect the update:
  1. Increment `versionCode` (+1) and `versionName` (e.g., `1.4.0` → `1.4.1`) in `app/build.gradle.kts`.
  2. Update the version tag, APK artifact name, and notes path in `.github/workflows/android.yml` to match `v<versionName>`.
  3. Add release notes at `docs/releases/v<versionName>.md` (referenced by `--notes-file` in the `publish` workflow job).
- **Signing consistency:** `app/build.gradle.kts` pins `signingConfigs.debug` to `app/debug.keystore` so local builds and GitHub Actions CI builds produce identically signed APKs and never trigger a package-conflict error on update.
- Done when `app/build.gradle.kts`, `.github/workflows/android.yml`, and `docs/releases/v<versionName>.md` share the exact new version and unit tests pass.
