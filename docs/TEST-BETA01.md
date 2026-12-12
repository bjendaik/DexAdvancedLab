# Beta01 foundation (0.9.0-beta01, versionCode 8)
Install Lab base (uninstall only previous Lab if signature differs). Keep Classic unchanged. Settings > Core Shizuku / Notifications.
1. With Shizuku stopped, disconnected state; Manager launch works. Start Shizuku in ADB shell mode. Deny permission, then grant from Shizuku; READY must require version >=13, permission and UID 2000. Revoke permission or stop Shizuku; refresh/reopen must not report READY. No privileged operation.
2. Grant/deny notification permission; show and clear test notice; no foreground service or residual notice after leaving the screen. Classic's notifications must remain separate.
3. Install and open Battery Monitor and Display Inventory from GitHub, remove and reinstall either; verify base and other modules remain. A/B/C regression checks remain available.
4. Force-stop Lab then reopen; Core status and installed module inventory must be correct, no unexpected privileged action.
This is a foundation candidate, not feature-complete beta. No global writes, user service binding, boot action or Classic updates. Persistent signing remains owner-managed.
