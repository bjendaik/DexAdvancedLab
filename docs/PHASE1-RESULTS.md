# Phase 1 — Device test results

Date: 2026-12-11.
Build: 0.1.0-alpha; applicationId com.dexadvanced.app.lab.
Tested source commit: cb95cdcc023e603162d32f89e17033f0c5927b71.
CI: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48766179499 — completed successfully (unit tests, lint, bundle and split signing verification).

## Owner-reported device results

The owner reported "đã cài và mở đc app test rồi" and, after receiving the eight-item device checklist, "các mục test đều ok hết". The device was understood from the project context to be a Galaxy S24 Ultra. Exact Android/One UI version, screenshots and ADB logs were not supplied.

| Test | Result |
| --- | --- |
| Install and open Lab host | PASS — owner reported |
| Install optional Test Module through Module Center | PASS — owner reported |
| Installed module appears in host menu | PASS — owner reported |
| Open Test Module inside Lab | PASS — owner reported |
| No separate launcher icon | PASS — owner reported |
| Remove module from Module Center | PASS — owner reported |
| Menu entry disappears after removal | PASS — owner reported |
| Lab host remains usable after removal | PASS — owner reported |
| Official DexAdvanced remains usable | PASS — owner reported |

## Outstanding validation

The final eight-item checklist did not separately cover the following PROJECT.md acceptance tests. Do not mark them passed without explicit evidence:
- Uninstall Lab with Test Module still installed, then verify the split is removed.
- Try installing the feature split without the host.
- Reject wrong package, version or signing certificate.
- Handle cancellation and process death/restart during pending confirmation.
- Verify base-only navigation before installing any module if not already separately observed.
- Upgrade across builds with a dedicated persistent Lab-only signing key; current CI uses a temporary per-build key.

## Decision

Core split installation and removal feasibility is validated by owner report for the tested build. The prototype is not a production-ready platform. Preserve this commit as a known-good reference. Complete outstanding acceptance tests before migrating real features. Next development should focus on a GitHub module catalog with verified downloads, lifecycle recovery, stable SDK contracts, and resource arbitration. Keep all changes in Lab; no merge or production release without owner approval.
