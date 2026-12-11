# Phase 4B — Device validation

Date: 2026-12-11.
Version: 0.4.2-alpha, versionCode 6, applicationId com.dexadvanced.app.lab.
Tested code: 3f975004f75fc11e9b0ddb26332c913dd0593949.
CI: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48777415499 — build and catalog jobs succeeded; unit tests, lint, five APK signatures and catalog verification passed.
Artifact: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48777415499/artifacts/16519512619.

## Owner-reported device results
The owner reported "đạt hết" after the twelve-item checklist. Record these as owner-reported PASS, not independently observed:
1. Install and open Battery Monitor.
2. Display battery percentage correctly.
3. Display temperature and voltage.
4. Display current and estimated battery-side power.
5. Observe changes when connecting/disconnecting the charger.
6. Close and reopen the monitor.
7. Test rotation or DeX window use.
8. Preserve correct mock resource arbitration for A, B and C.
9. Remove Battery Monitor without affecting other installed modules.
10. Reinstall Battery Monitor from GitHub.
11. Reject another module's split when selected for Battery Monitor.
12. Uninstall Lab with a module installed; reject standalone split without host; Classic continues to work.

## Conclusions and limits
The first real read-only optional feature has passed the owner's device tests. The original three battery-data files are unchanged from Classic 0.4.28; the screen is new. The reported test validates basic functionality, not metrological accuracy of battery power or every Android device/firmware. Battery polling is designed to stop onPause; no independent background service. No privilege grants or system settings writes. Phase 4A same-key upgrade was tested with optional splits removed first. Persistent Lab signing across CI runs, preservation of installed splits during host updates, and recovery after forced process death still require separate verification. Real resource arbitration and cleanup for Shizuku/system-altering features are not yet validated.

## Next step
Review a read-only Display inventory/capability module, using public Android display APIs and existing Classic source where applicable. Keep SDK stable; no changes to resolution, density, refresh rate, settings, or Shizuku permissions until the privileged lifecycle and recovery contracts are reviewed. Use separate feature branch and test integration, preserve phase4b-verified. Do not alter the original DexAdvanced repository or Lab main. No automatic production release.
