# Phase 2 — Owner-reported device test results

Date: 2026-12-11.
Build: 0.2.0-alpha; applicationId com.dexadvanced.app.lab.
Tested code commit: 6488bb9df1a7b2aad167a4b99fc10e178d43fb67.
CI: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48767893092 — both build and catalog jobs succeeded.
Artifact: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48767893092/artifacts/16512119826.

The owner reported "đã test và thành công hết" in response to the six-step device test checklist supplied with the download link. This is owner-reported validation, not independently observed device testing.

## Confirmed by owner report
- Remove old Lab and install the new base APK while retaining the official app.
- Open Lab and Module Center.
- Select Install from GitHub, download the compatible Test Module, confirm Android installation, and open it.
- Uninstall and reinstall Test Module.

This confirms basic online module delivery and the install/remove/reinstall path on the owner's device. Exact OS version and logs were not provided.

## Still not separately confirmed
The short checklist did not include every edge case in docs/TEST-PHASE2.md:
- Offline or interrupted download.
- Explicit rejection of wrong SHA-256, package, version or signer on device.
- Cancel confirmation and recover after process death.
- Uninstall host while split installed; split-only install rejection.
- Persistent Lab-only signing and upgrades across builds.

Do not mark these tests passed based on the short checklist. Unit tests and CI verification are separate from device checks.

## Next milestone
Phase 3 should generalize the one-module prototype to multiple independent modules, a shared SDK/lifecycle interface, and centralized resource arbitration, with targeted tests using harmless mock modules. No real feature migration before remaining acceptance tests are reviewed. Preserve the tested code and this report on phase2-verified. Do not modify Classic or merge into Lab main without approval. Dedicated persistent signing requires owner-managed Lab secrets, not Classic credentials.
