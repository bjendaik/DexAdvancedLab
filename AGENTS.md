# AGENTS.md — BJD Modular Development Standard (Lab)

## Scope
- Work exclusively in bjendaik/DexAdvancedLab. Never write to bjendaik/DexAdvanced, its branches, releases, signing credentials or workflows.
- Read PROJECT.md and relevant module documentation before editing. Use Vietnamese for owner-facing communication. Preserve working behavior; no unrequested architecture changes.
- main is the reviewed Lab baseline. Develop on core, module/<name>, or integration; never merge or publish without owner approval. Each feature branch uses its own workspace.

## Architecture
- One host application owns the module lifecycle, navigation and installation. Optional features must not register independent launcher icons. Only installed modules appear in the host menu.
- Develop features independently. Features depend on stable shared SDK/Core interfaces, not each other. Shared services are centralized: resource ownership, display/input routing, Shizuku, notifications, permissions. Changes to Core/SDK require explicit review.
- Each module declares identity, version, host/API compatibility, permissions, capabilities and resource needs. Reject incompatible or untrusted artifacts. Acquire/release shared resources centrally, handle conflicts before activation, isolate failures and clean up on stop/uninstall.
- Android: prefer Dynamic Feature/Split APK for the experiment. All splits must share compatible package, versionCode and signature with the host. Do not assume independent Android versionCode or silent installation. A missing base must prevent split-only installation; removing the host must remove its splits. Validate on real One UI devices.
- Use com.dexadvanced.app.lab, isolated data, unique provider authorities and Lab-only signing. No official release keys or secrets. Do not copy official auto-update/release behavior. Global Android settings and Shizuku resources can still conflict with Classic: do not run competing operations simultaneously.

## Testing and delivery
- Start with a harmless test module before migrating existing features. Verify base-only, install, menu discovery, split-only rejection, remove split, host removal, mismatched versions/signatures, process restart and coexistence with Classic. No automatic production release.
- Keep changes narrow; read only relevant files, run targeted checks, use Gradle caching and artifact-only CI. Report tests actually run and remaining device limitations. Never claim an untested feature works.
- Preserve secrets, avoid embedding credentials and do not copy third-party SDK binaries without permission. Lab is currently public.
