# RC1 — build and catalog results

Date: 2026-12-12. Version `1.0.0-beta01`, versionCode 10.

## CI
- Commit: `ec5e621d33a17f5cda094c5a9d9d635b2c115098`
- Workflow run: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48962371768
- Jobs `build` and `catalog`: success.
- Artifact: `DexAdvancedLab-1.0.0-beta01` (8 APKs, catalog, checksums, checklist), retention 14 days.
- Catalog entry: https://github.com/bjendaik/DexAdvancedLab/tree/lab-catalog/catalog/ec5e621d33a17f5cda094c5a9d9d635b2c115098-48962371768-1
- Signing: owner-managed persistent Lab key; signer SHA-256 `2a1fbca6cdac6f050cb50650898c2c6622453a9d0b8c861f115197df5bd72810` matched the pinned CI fingerprint.
- Module set: base + `bypass`, `displaycontrol`, `phonemirror`, `multimonitor`, `dexweb`, `batterymonitor`, `displayinventory`. No mock modules.

## Verification before CI
- `:app:assembleDebug`, `:app:bundleDebug` with `-PincludeMockModules=false`: success; AAB contains base plus seven feature manifests.
- `:app:lintDebug`: 0 errors, 219 warnings (ported Classic code).
- Unit tests for host, Bypass, PhoneMirror and MultiMonitor: success.
- Emulator smoke test (Android 16 AVD): 12 checks passed; see `docs/RC1-EMULATOR.md`.

## Remaining gates
- Galaxy S24 Ultra/One UI device checklist in `docs/TEST-RC1.md`, including Shizuku operations, real external display/Miracast, Samsung display APIs and recovery after process death.
- Cross-build split-preserving update with the persistent Lab key.
- Merge to `main` or any GitHub Release only with owner approval. No release was created.

This records CI and emulator evidence; it does not claim a Samsung device pass.
