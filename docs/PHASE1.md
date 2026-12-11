# Phase 1: Split APK feasibility

Core branch: a minimal host, isolated applicationId com.dexadvanced.app.lab.
The host discovers installed splits through Android PackageInfo, not a saved toggle.
No Shizuku, camera, native code, network calls or production auto-update code.

Install is intentionally local-file based for this first experiment; GitHub catalog/download comes later.
The APK is staged in app-private cache, capped at 16 MiB, and its manifest must match
com.dexadvanced.app.lab + testmodule. Android enforces signing/version compatibility.
User must allow installation from Lab and explicitly confirm Android's prompt.
Keep Lab open until confirmation; process death during pending confirmation is not yet handled fully.
All splits must come from one CI artifact. Temporary test signing is not suitable for cross-build upgrades.

Uninstall uses PackageInstaller.Session.removeSplit with MODE_INHERIT_EXISTING.
Whether One UI accepts a self-installed/self-removed split from an ordinary app remains a device test.
If the platform refuses, record the exact status. Do not bypass restrictions silently.

No changes to the Classic repo. No real-feature migration before all device acceptance tests pass.
