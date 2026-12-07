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
