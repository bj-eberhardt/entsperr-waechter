# AGENTS.md

## Project Overview

- This is a single-module Android app named `UnlockCaptureAdmin`.
- The app package is `de.eberhardt.unlockcapture`; source code lives under `app/src/main/java/de/eberhardt/unlockcapture`.
- The app captures unlock-related events on the owner's own devices using Device Admin callbacks, a foreground camera service, CameraX, MediaStore storage, DataStore settings, biometric gating, and local audit/integrity records.
- The UI is built with Jetpack Compose and Material 3, currently concentrated in `MainActivity.kt`.

## Toolchain

- Use the Gradle wrapper, not a system Gradle install.
- Required Java level is 17. `gradle.properties` pins `org.gradle.java.home` to Android Studio's bundled JBR because newer system Java versions may break Kotlin's Java version parser.
- Android SDK targets API 36:
  - `compileSdk = 36`
  - `minSdk = 21`
  - `targetSdk = 36`
- Main plugins and versions are declared in the root `build.gradle.kts`.

## Common Commands

Run these from the repository root:

- Windows debug build: `.\gradlew.bat --no-daemon assembleDebug`
- Windows automatic formatting: `.\gradlew.bat spotlessApply`
- Windows lint: `.\gradlew.bat --no-daemon lintDebug`
- Windows unit tests: `.\gradlew.bat --no-daemon testDebugUnitTest`
- Unix debug build: `bash ./gradlew --no-daemon assembleDebug`
- Unix automatic formatting: `bash ./gradlew spotlessApply`
- Unix lint: `bash ./gradlew --no-daemon lintDebug`
- Unix unit tests: `bash ./gradlew --no-daemon testDebugUnitTest`
- Build privacy pages locally: `bash ./scripts/build-privacy-pages.sh "contact@example.com" pages-dist`

CI runs lint, unit tests, and debug build in `.github/workflows/pr-build.yml`.

## Repository Layout

- `app/build.gradle.kts`: Android app configuration, dependencies, version code/name, release signing setup.
- `app/src/main/AndroidManifest.xml`: permissions, Device Admin receiver, boot/user-present receivers, foreground camera service.
- `app/src/main/java/de/eberhardt/unlockcapture/settings`: DataStore-backed app settings.
- `app/src/main/java/de/eberhardt/unlockcapture/capture`: capture trigger, foreground service, and MediaStore writing.
- `app/src/main/java/de/eberhardt/unlockcapture/audit`: audit log and verification.
- `app/src/main/java/de/eberhardt/unlockcapture/integrity`: capture hash and integrity records.
- `app/src/main/res/values`: German base resources.
- `app/src/main/res/values-en`: English resources.
- `assets`: marketing assets, privacy templates, screenshots, and media.
- `scripts/build-privacy-pages.sh`: renders GitHub Pages privacy output into `pages-dist`.
- `.github/workflows`: CI, version bump/release, and GitHub Pages workflows.

## Coding Conventions

- Follow Kotlin official style (`kotlin.code.style=official`).
- Keep Android code in the existing package structure and prefer small, focused changes.
- Use existing app helpers such as `PermissionUtils`, `SettingsRepository`, `AppLog`, `AuditLog`, and `IntegrityStore` before adding new abstractions.
- Keep user-visible text in Android string resources. Do not hardcode visible UI text in Kotlin or Compose.
- When adding visible text, update both `app/src/main/res/values/strings.xml` and `app/src/main/res/values-en/strings.xml`.
- German is the base language; English lives in `values-en`.
- Preserve UTF-8 encoding for resource, README, and asset/template files.
- Be careful with Android permission, foreground service, Device Admin, MediaStore, and biometric behavior; many flows require a real Android device to verify properly.

## Generated And Local Files

- Do not edit generated or build output directories such as `build/`, `app/build/`, `.gradle/`, `.kotlin/`, `pages-dist/`, or Android generated source folders.
- Do not commit local IDE or machine files such as `.idea/`, `local.properties`, or `*.iml`.
- Do not expose or commit signing material. `keystore.jks` and `keystore.properties` are ignored and should remain local/secret.
- There are currently untracked assets and `values-en` resources in this workspace; do not remove or overwrite user-created files unless explicitly asked.

## Release And Signing

- Release signing is configured in `app/build.gradle.kts` from `keystore.properties` if present.
- GitHub release automation is in `.github/workflows/bump-version-on-merge.yml`.
- On merged PRs to `master` or manual dispatch, CI bumps `versionCode` and the patch component of `versionName`, commits the change, tags `v<versionName>`, then builds release APK/AAB.
- Required release secrets are:
  - `UC_STORE_FILE_B64`
  - `UC_STORE_PASSWORD`
  - `UC_KEY_ALIAS`
  - `UC_KEY_PASSWORD`

## Privacy Pages

- Privacy templates are `assets/privacy.html` and `assets/privacy.en.html`.
- The placeholder `__PRIVACY_CONTACT_EMAIL__` is replaced by `scripts/build-privacy-pages.sh`.
- GitHub Pages deployment is configured in `.github/workflows/privacy-pages.yml`.
- The Pages workflow requires the repository variable `PRIVACY_CONTACT_EMAIL`.
- Generated output goes to `pages-dist/` and should not be committed.

## Validation Guidance

- For Kotlin or Android resource changes, run at least `.\gradlew.bat --no-daemon lintDebug` and `.\gradlew.bat --no-daemon testDebugUnitTest` when the environment has Android SDK access.
- For changes affecting app startup, permissions, capture, Device Admin, camera, MediaStore, foreground service, or biometric gate behavior, also build `assembleDebug` and note that final behavioral validation should happen on a real device.
- For privacy page changes, run the privacy page script and inspect `pages-dist/privacy/index.html` and `pages-dist/privacy/en/index.html`.
- If Gradle fails because dependencies or SDK packages are missing, report the blocker rather than replacing the project toolchain.
