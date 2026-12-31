# Working in InkNest

InkNest is an offline Android launcher for reading and E-Ink devices. Keep Kotlin,
Compose, manual dependency injection and a single production module (`:app`).
The `:benchmark` module targets separate performance variants.

## Workflow

1. Check Git status and preserve existing work. Read the affected code and the
   relevant guide below. Plan nontrivial changes before editing.
2. Keep changes focused. Update tests and docs for changed behavior. Avoid unrelated
   renames, refactors and dependency upgrades.
3. Review the diff for unintended changes, generated files and sensitive data.
   Summarize the result, checks run and any material gaps or risks.

Only commit, push, tag or publish when requested. Follow the repository's
Conventional Commits style without phase or milestone labels.

## Architecture

Paths below are relative to `app/src/main/java/dev/twotechy/inknest/`.
See [architecture](docs/en/architecture.md) for the dependency graph and lifecycle.

- Follow Repository → ViewModel → UI state → Route/Screen. Give screens state and
  callbacks. Keep Android intents and context in `platform/`, outside ViewModels.
- Wire constructors and ViewModel factories in `di/`. Reuse the shared Room instance,
  DataStore, image loaders and clocks. Keep feature helpers in `ui/<feature>/`
  and shared controls in `ui/components/`.
- Keep `data/source/` independent of `data/repository/`. Repositories translate
  source types into application models. Follow nearby naming conventions, such as
  `SafReadingOpenRepository` and `DataStoreUserPreferencesRepository`.
- Keep parsing, storage traversal and database work off the main thread. Inject
  dispatchers and use `StatisticsClock` for [statistics](docs/en/statistics.md) dates and zones.
- Preserve cancellation. Use `ObservationRecovery.kt` before sharing flows to handle
  expected I/O and SQLite failures. Retain the last successful snapshot, expose
  errors and report failed writes accurately.

## Refresh, setup and book opening

- The Compose STARTED effect calls `AppViewModel` → `ForegroundRefreshCoordinator`.
  Keep repository refreshes deduplicated. Switching tabs must never scan sources.
  `MainActivity` handles HOME intents.
- Observe app preferences at the root. Scope onboarding completion separately so
  Settings source updates do not invalidate Home. Settings and [onboarding](docs/en/setup.md)
  each own a `SourceSetupStateHolder`. Share saved sources through repositories
  and keep picker requests and errors local to each holder.
- For [book opening](docs/en/reading-cache.md), keep `ReadingOpenStateHolder` in the
  ViewModel. Prepare requests through `ReadingOpenRepository` without parsing or
  copying the whole book. Recheck source and grant access, then dispatch once
  through `ReadingItemDispatcher` while RESUMED. Cancel on pause, HOME or disposal.

## Storage, privacy and release

- Preserve [SAF containment and parser limits](docs/en/koreader-integration.md).
  Require persisted read grants and validate primary-storage paths. Never guess
  paths or request broad storage access to work around a missing grant.
- Room holds a disposable cache rebuilt from configured sources after schema changes.
  DataStore retains pins, preferences and source selections. Review migration behavior
  explicitly. Generate schemas through Room/KSP and preserve `app/schemas/` history.
- Keep debug and release application IDs, settings and SAF grants separate. Debug
  cannot install production updates. Exclude debug diagnostics from release and
  preserve the LuaJ JSR-223 service exclusion. See [release and signing](docs/en/release.md).
- Keep fixtures, setup entry points and broad permissions in benchmark/profile source
  sets. Generate baseline profiles via the [benchmark workflow](docs/en/benchmarking.md).
  Keep measurements under ignored build paths. Never hand-edit generated files.
- Keep private book contents, document URIs, credentials, keystores, signed APKs and
  mappings out of logs and commits. Preserve third-party notices. Do not introduce
  telemetry or network sync as part of unrelated work.

## UI and resources

- Use string resources and `ui/theme/` tokens, including gesture thresholds. Preserve
  static E-Ink transitions and [layout contracts](docs/en/design-system.md) in both modes.
- Grayscale uses neutral UI and grayscale images. Color uses white backgrounds,
  neutral selection surfaces, ink-blue accents and original-color icons and covers.
  Reserve clay for the current chart period. See [library behavior](docs/en/library.md)
  for browsing and filtering rules.
- Follow `.editorconfig` and Spotless/ktlint. Group dependencies in
  `gradle/libs.versions.toml` and reference catalog aliases in module builds.

## Verification

Use JDK 21 and Android SDK Platform 37. Run from the repository root in PowerShell,
or replace `.\gradlew.bat` with `bash ./gradlew` on POSIX. See the
[development guide](docs/en/development.md) for setup, focused tests and build commands.

```powershell
.\gradlew.bat spotlessCheck :app:testDebugUnitTest
```

- For code changes, run formatting checks, relevant tests, lint and affected debug
  and release builds. Review warnings in changed files. Fix issues within scope
  without suppressing errors or weakening validation.
- Test behavior such as restoration, cancellation, failed writes, source isolation
  and retained snapshots. Share the coroutine test scheduler across injected
  dispatchers and fake clocks. Put native Room and SAF tests in `app/src/androidTest/`.
- Check [device test effects](docs/en/reliability.md) before running on personal
  devices. Some tests revoke grants. Target the authorized device explicitly when
  several are connected. Distinguish compilation, executed tests and physical
  E-Ink checks when reporting results.

## Documentation

- Keep [README](README.md) as the entry point. Edit the guide that owns the topic
  and link to it elsewhere. Preserve prerequisites, limits, recovery steps and
  stable anchors. Verify claims against the code and workflows in the change.
- Update matching `docs/en/` and `docs/vi/` pages together. English is the technical
  reference. Align commands, identifiers, paths and units. Match UI labels to resources.
- For docs-only edits, check links, anchors, assets, command examples, translation
  parity where applicable and `git diff --check`. Skip builds and device tests.
