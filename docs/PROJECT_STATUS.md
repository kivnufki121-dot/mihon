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
