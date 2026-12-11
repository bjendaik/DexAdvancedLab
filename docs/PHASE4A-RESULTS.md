# Phase 4A — Device validation

Date: 2026-12-11.
Versions: 0.4.0-alpha (versionCode 4) and 0.4.1-alpha (versionCode 5), package com.dexadvanced.app.lab.
Tested code: bbca7c15efd1906ebd9e3b2cbcda9e85f009b492.
CI: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48773691643 — build, tests, lint, paired signing verification and both catalogs succeeded.
Artifact: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48773691643/artifacts/16516059508.

## Owner-reported device results
The owner reported "Đã đạt hết" after the ten-item device checklist. Record all ten as owner-reported PASS, not independently observed:
1. Install 0.4.0-alpha.
2. Create the app-private upgrade marker in Settings.
3. Reject the negative test split signed with a different key.
4. Reject a module of the wrong host version.
5. Offline installation fails safely.
6. Cancel Android confirmation and retry installation.
7. Remove modules without uninstalling the host.
8. Update in place to 0.4.1-alpha.
9. Preserve the upgrade marker and signing fingerprint.
10. Install modules from the new build's GitHub catalog.

## Scope and remaining gates
This verifies same-signer in-place upgrades with optional splits removed first. It does not prove preservation of installed splits across host upgrades or persistent signing across CI runs. A dedicated owner-managed Lab signing key remains to be configured and verified. No private keys in Git, chat or artifacts. The short checklist did not explicitly ask for wrong module-ID rejection, split-only installation without host, host removal with splits installed, or process-death recovery; these remain unconfirmed separately. Phase 3 resource arbitration is mock-only. No privileged feature migration until these limits are reviewed and actual resource contracts are established.

## Next step
Prepare a separately scoped, read-only Battery Monitor dynamic feature using the existing Classic charging-data source at commit 4d8746107f163fc431af7ddc2b6485b7839d454d. Read public Android battery data only, no Shizuku, charging controls, overlays or background polling. Document provenance, dependencies and cleanup. Preserve phase4a-verified and the original DexAdvanced repository; no production release or merge to main without approval.
