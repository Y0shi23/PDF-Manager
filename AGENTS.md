# Repository Guidelines

## Project Structure & Module Organization
The root `app` module contains all Android code, Gradle config, and packaging rules. Feature logic sits in `app/src/main/java/com/tango/myapplication`, which is split by layer: `adapter/` for RecyclerView adapters, `fragment/` for feature screens such as `PdfToolsFragment`, `viewmodel/` for UI state, and small factories under `factory/`. Shared models and helpers (for example `FileManager.kt` and `PdfHelper.kt`) live alongside `MainActivity.kt`. Resources, layouts, and drawables belong under `app/src/main/res`, while instrumented and JVM tests live in `src/androidTest` and `src/test` respectively.

## Build, Test, and Development Commands
- `./gradlew assembleDebug` — compile the app and verify it installs on a device/emulator.
- `./gradlew testDebugUnitTest` — run JVM unit tests in `src/test` (uses JUnit4).
- `./gradlew connectedDebugAndroidTest` — execute Espresso/UI tests in `src/androidTest` on a connected device.
- `./gradlew lint` — run Android Lint and surface style or API issues before code review.

## Coding Style & Naming Conventions
Write all features in Kotlin with 4-space indentation and trailing commas for multiline arguments. Classes/objects use UpperCamelCase, functions and vars use lowerCamelCase, and layout IDs follow `feature_action_element`. Keep fragments lean by delegating work to ViewModels; expose immutable `LiveData`/`StateFlow` and keep mutable variants private. Prefer dependency injection through constructors or factories housed in `factory/`.

## Testing Guidelines
Every public ViewModel or helper should ship with matching tests under `src/test/.../ClassNameTest.kt`. Mirror package names between production and test directories. Use Robolectric only when Android framework APIs are required; otherwise stick to pure JUnit. For UI flows, add Espresso tests named `FeatureScenarioTest` in `src/androidTest`. Target at least smoke coverage for file browsing and PDF tools before release.

## Commit & Pull Request Guidelines
Use imperative, descriptive commit subjects (e.g., "Add PdfSplitFragment wiring"). Limit each commit to one logical change and include brief bodies when touching multiple layers. PRs should describe motivation, list key UI changes, and link tracking issues. Attach emulator screenshots or screen recordings for UI-visible work, and mention any new Gradle tasks or permissions added.
