# PANELIX — project status

Independent modification of Mihon under Apache-2.0. Upstream baseline: 3ba8b8d80ebf127db1b56ba46bf356d08c9f0b63 (0.21.3). Preserve upstream LICENSE and attribution.

## Phase 00 / 01
- Inspected app, module structure, dependency catalog, SQLDelight configuration, manifest and upstream CI.
- Implemented separate application ID app.panelix.reader (debug suffix .dev), version 0.1.0-alpha, base app label, launcher vectors, splash colors.
- Disabled upstream telemetry and updater at build configuration level.
- Added preview CI with tests, migration verification, universal debug APK and SHA256.
- Build and runtime verification pending; no APK claimed.
- Existing internal namespaces and source IDs retained.
- Existing tracker deep links and OAuth credentials need a compatibility and authorization audit before release.
- Debug signing on ephemeral runners is not suitable for persistent upgrades; configure owner-controlled signing for release.

## Next
1. Establish successful CI and install preview on Android.
2. Audit all Mihon features and extension compatibility.
3. Build cinematic home UI from real library/history data.
4. Integrate local OCR and translation.
5. Implement optional authenticated offline-first cloud sync and community with RLS and moderation.
6. Security, regression and release testing.

Do not publish stable releases or claim successful tests without evidence. No ads or hidden telemetry. No third-party image uploads without consent. Keep secrets out of Git and APK.

## 0.2.0 alpha
- Foundation build #2 succeeded; owner reported install, launch, logo and Russian UI pass (4/13). Other checks are unverified or not passed; no specific defects supplied.
- Added dedicated home route, recent-reading hero and carousel, library carousel with read counts, shortcuts to search/catalog/history/updates/downloads, English/Russian/Ukrainian labels and cinematic default theme.
- Existing five destinations preserved alongside the new Home tab (six total, pending final navigation redesign).
- No fabricated recommendations or external cover sources; history hidden on home in global incognito mode.
- 0.2 build and on-device checks pending. Debug runner signing is ephemeral; back up data before any reinstall. Release signing still pending.

## 0.3.0 alpha — reader preview
- 0.2 build #4 succeeded with tests, SQLDelight migration verification and universal debug APK. Device testing of 0.2 still pending.
- Added reader page-position indicator, percentage and precise page jump dialog using existing zero-based navigation callback, with bounds checking and tests for invalid input, first/last page and progress.
- Added EN/RU/UK strings. Kept existing reading modes, viewer, gestures and storage unchanged.
- 0.3 compilation, automated tests and device verification pending. Debug signing continuity remains a blocker for seamless updates.
- Next: check CI and correct failures, then audit viewer image input and implement local OCR/translation.

## 0.4.0 alpha — local translation preview
- 0.3 preview CI #6 succeeded with universal APK, unit tests and migrations. Device tests pending.
- Introduced local page OCR (English, Japanese, Korean, Chinese) and on-device translation to Russian, English or Ukrainian through bundled ML Kit OCR and downloaded translation models. User explicitly starts translation; first model download requires Wi-Fi. Original image stays unchanged. New dialog displays selectable original and translated text.
- Bounded bitmap decoding and dimension tests. Extremely tall pages require future tiled recognition; coordinate overlay, context, caching and batch translation remain pending. ML Kit operational telemetry and privacy disclosure need audit before release.
- Dependency Review returned HTTP 403. Moved review into a separate failing security job, preserving failure visibility and allowing compilation independently. Repository dependency graph/settings or access must be checked by owner; do not merge until review succeeds or equivalent audited security check is established.
- 0.4 preview CI #7 succeeded: unit tests, migrations, debug compilation and APK artifact 16073806199 (123923795 bytes). Device verification remains pending.
- Build & Test PR job failed Spotless format check; applied nine targeted formatting-only edits from the visible error log and repair candidate. Full Spotless recheck pending; log was truncated. Dependency Review 403 remains unresolved.

- Preview CI #8 succeeded: tests, migrations, debug APK artifact 16074736670 (123923665 bytes). PR CI #5 identified two remaining Spotless violations in PanelixHomeTab.kt; applied the exact trailing comma and multiline lambda corrections from its log. Recheck pending. No changes to application logic. Dependency Review 403 and device validation remain unresolved.

- Preview CI #9 succeeded with artifact 16076130773 (123923985 bytes); PR CI #6 Build & Test App succeeded including Spotless, unit tests, migrations and release assembly. Dependency Review 403 remains independent and failed. No device verification.
- Added tiled OCR region decoding and normalized block coordinates. Bounded work to 128 tiles, 512 text regions and 40,000 recognized characters; checks coroutine cancellation between blocks/tiles and releases resources. Translates individual blocks for future overlay; existing dialog still displays text. Region decoding format coverage, OCR accuracy, overlap duplicates, memory and cancellation latency require device tests. Visual overlay and cache are still pending.
- Local pure Kotlin geometry/tiling checks passed 4,018 scenarios. Added four JUnit methods covering randomized dimensions, ownership, geometry and invalid inputs; new Android CI pending.

- Preview CI #10 succeeded: unit tests, migrations, debug assembly and artifact 16075303657 (123941609 bytes). PR CI #7 failed with two ktlint filename errors; renamed PanelixOcrGeometry.kt to PanelixOcrRegion.kt and PanelixOcrTiles.kt to PanelixOcrTile.kt without changing their source blobs. Full format and build recheck pending. Device verification, visual overlay and Dependency Review 403 remain unresolved.

- Preview CI #11 succeeded with artifact 16077965474 (123941690 bytes). PR CI #8 Build & Test App succeeded, including Spotless, unit tests, migrations and release assembly. Dependency Review 403 remains a separate failed job. Device verification still pending.
- Integrated opt-in, tile-by-tile visual translation preview within the translation dialog, not the native viewer. Original/translation toggle, font size, background opacity and segment navigation; EN/RU/UK strings. Full original and translated text remain accessible outside the preview; small/clipped regions are omitted visually. Source image is not modified. Added two JUnit methods for geometry and display settings, including randomized cases. New CI and Android runtime validation pending. Cache, model management, native overlay and advanced typesetting remain pending.

- Preview CI #12 succeeded: tests, migrations, debug assembly, artifact 16076958057 (123961489 bytes). PR CI #9 Build & Test App succeeded including Spotless, tests, migrations and release assembly. Dependency Review 403 remains a separate failed job; repository is a public fork. No device verification.
- Added dialog-scoped bounded translation reuse (up to 3 entries and 120,000 estimated text/region weight units, not an exact byte budget). Cache successful nonempty translations by language pair only within the same page stream/dialog. No bitmap retention, disk writes or cloud transfer. Cache is not created when privacy is unknown or enabled; reader subscribes to existing global and extension-specific incognito state, keeps session incognito private, and disposes keyed translation dialog when stream/privacy changes. Full UI/runtime privacy behavior remains to be verified on device. Added four JUnit methods. Standalone Kotlin checks passed 50,000 mixed operations / 23,030 reads and 2,000 randomized privacy transitions plus fixed checks. New CI pending. Persistent cache, model management, native overlay and batch translation remain pending.

- Preview CI #13 succeeded with artifact 16079922134 (123965823 bytes); PR CI #10 Build & Test App succeeded including Spotless, unit tests, migrations and release assembly. Dependency Review 403 remains separate. No device verification.
- Added explicit ML Kit model management from translation dialog: actual installed status, Wi-Fi download, deletion, refresh, unknown/error states, and single-controller concurrency guard. English is built in per official Android API documentation and must not be downloaded or deleted; UI shows built-in status and tests reject English mutations. Five remotely managed languages: JA/KO/ZH/RU/UK. EN/RU/UK localized notices disclose shared persistent model files, including incognito. This controls models, not translation cache or user comic content. Added two JUnit methods; both method bodies ran directly in local Kotlin/JVM with a fake store, passing 4,100 randomized/concurrent scenarios plus fixed assertions including built-in English. Android/ML Kit runtime, model downloads, lifecycle/cross-dialog concurrency, and offline translation still require verification. New CI pending.

- Preview CI #14 succeeded with artifact 16080991301 (123975187 bytes); PR CI #11 Build & Test App succeeded including Spotless, unit tests, migrations and release assembly. Dependency Review 403 remains separate. No device verification.
- Added first-stage opt-in automatic translation in the reader: session-only controls, source/target selection, bounded non-modal text panel for the actual selected Ready page, a 650 ms settle delay, cancellation on page/stream/language changes, serial engine access, and installed-model-only operation (no automatic download). Pauses when menus/dialogs are open, viewer is loading, auto-scroll is active or Activity is not resumed; disabled in global or source incognito. Existing manual dialog remains available. EN/RU/UK strings. Standalone Kotlin/JVM helper passed 2,000 randomized model availability cases, 100 late-cancellation scenarios and 3 failure/debounce checks. Added JUnit adaptation. Android compile/UI, source stream lifetime, cancellation latency, scroll/rotation and lifecycle/privacy behavior require verification. This is a text panel, not native in-bubble overlay. No batch/chapter translation or persistent cache yet. New CI pending.

- Preview CI #15 succeeded: tests, migrations, debug assembly; artifact 16082997020 (124012405 bytes). PR CI #12 failed at Spotless: rename PanelixAutoTranslation.kt to PanelixAutoResult.kt and parenthesize mixed AND/OR test condition. Both exact lint findings fixed in this commit; runtime behavior unchanged. Dependency Review 403 persists. New CI pending; no device verification. Chapter batch and continuation remain local candidates, not yet integrated.

- Preview CI #16 succeeded: tests, migrations, debug assembly; artifact 16085176582 (124011209 bytes). PR CI #13 Build & Test App succeeded including Spotless, unit tests, migrations and release assembly. Dependency Review 403 remains separate. No device verification.
- Integrated foreground chapter translation dialog and bounded serial batch engine into reader menu. Only Ready page streams and already downloaded models, no source fetching, no reading-progress changes, no persistent writes. Explicit batches of up to 50 pages / 250,000 retained characters, one batch review at a time; previous text discarded on advance. Chapter-wide translated/empty/unavailable/failed counters, explicit oversized-page stop. Scope closes on chapter recycle, privacy/lifecycle changes or dismissal; auto-translation suppressed while open; existing engine mutex serializes OCR. 17 strings per EN/RU/UK locale; three JUnit methods adapted from previously run standalone checks (6,123 scenarios reported for prepared algorithms). Dialog uses a single summary cursor to prevent inconsistent next-batch state. New Android CI pending. Device validation, acquisition of unavailable pages, per-page retry UI, persistent translation cache, native overlay and cloud sync remain pending.

- Preview CI #17 succeeded, including tests, migrations and debug APK artifact 16085174370 (124036712 bytes). PR CI #14 failed Spotless in three files; corrected visible formatting findings, including rewriting the test conditional as an equivalent when expression. Log was truncated; full recheck pending. Dependency Review remains failed. No device verification.

- Preview CI #18 (run 47881870725) succeeded: unit tests, migration checks, debug assembly and universal APK artifact 16086899427 (124036777 bytes, expires 2027-03-07). PR CI run 47881890220 Build & Test App succeeded including formatting, unit tests, migrations and release assembly. Dependency Review job 146848534031 failed with Forbidden from the dependency-review API; the overall PR workflow remains failed. Keep the security check enabled and do not merge. No emulator or physical-device verification was performed. Next functional candidate: opt-in bounded persistent translation cache with incognito isolation, after resolving the security gate.
