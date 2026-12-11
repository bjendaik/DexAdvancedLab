# DexAdvancedLab — Project contract

Status: experimental, not a production release.

Source reference: https://github.com/bjendaik/DexAdvanced/tree/4d8746107f163fc431af7ddc2b6485b7839d454d (0.4.28).
Official repository: read-only for this project. No writes, releases, signing keys or shared workflows.

## Phase 1
Build a minimal Android host and optional dynamic feature using applicationId com.dexadvanced.app.lab. The host must discover installed splits, show a module catalog and distinguish installed from active. The first feature is a harmless test screen, without Shizuku, camera, input injection or global system changes.

Acceptance tests on Galaxy S24 Ultra:
1. Install base only; optional screen hidden from main navigation.
2. Add a compatible signed split; screen appears only within host.
3. Remove split; host still launches, screen disappears.
4. Split alone without host is rejected.
5. Uninstall host; all splits disappear.
6. Classic remains installed and functional.
7. Reject incompatible signing, package or version; recover from cancellation and process restart.

Do not migrate real features until these tests pass. Separate prototype source from the Classic reference. Never claim a successful device test without evidence.

## Branches
main: reviewed Lab project baseline.
standards: shared development rules.
core: host, SDK, module management.
module/test: minimal optional feature.
integration: combined testing and artifacts.
baseline: Classic reference, only if safely imported without production workflows.

## Later phases
Move shared services to stable SDK/Core interfaces; migrate existing modules individually. Add resource arbitration before features that affect system-wide state. New features (Virtual Display, Camera Overlay, Virtual Touch) follow only after platform validation.

## Build
JDK 17; Android compile SDK 36, min SDK 31, target SDK 35, AGP 8.9.3 as initial compatibility targets. Artifact-only CI, no production releases. Lab signing separate from Classic. No secrets committed.
