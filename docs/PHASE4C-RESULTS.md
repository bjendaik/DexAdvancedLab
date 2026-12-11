# Phase 4C — device validation

Date: 2026-12-11. Version 0.4.3-alpha, versionCode 7.
Tested commit: ae38528908be9e7c3bfa71be29fad6cdf42cf0fb.
CI: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48779589471 (build and catalog succeeded).
Artifact: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48779589471/artifacts/16521220107.

The owner reported "tất cả đều đạt" after the 12-item checklist. Owner-reported PASS, not independently observed:
1. Install Display Inventory from GitHub.
2. Open and detect the phone display.
3. Show current resolution.
4. Show refresh rate and supported modes.
5. Connect external monitor and enable DeX.
6. Detect the additional display and its data.
7. Auto-refresh on disconnect.
8. Reconnect without application failure.
9. Exit and reopen normally.
10. Battery Monitor works.
11. A/B/C mock resource arbitration works.
12. Independently remove and reinstall Display Inventory.

This verifies public read-only display enumeration on the owner's device, not privileged mode changes, physical identity, real resource restoration or compatibility with all firmware. No SDK changes or writes to Classic. Persistent Lab signing, cross-build update and forced process-death recovery remain separate release gates.
The owner requests acceleration toward a standard build. Group related changes into release candidates, retain a small number of meaningful device checkpoints, never replace real device validation with CI success. Preserve Classic and all verified branches.
