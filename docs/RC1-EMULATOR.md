# RC1 — emulator smoke test

Date: 2026-12-12. Build: `1.0.0-beta01` (versionCode 10), commit `7da9953`.
Environment: Android Emulator `Medium_Phone_API_36.1`, Android 16 (API 36), arm64 AVD on Windows. Not a Samsung device.

## Artifact set
Eight APKs produced from the debug AAB with bundletool 1.18.1 and a temporary Lab key: base plus `bypass`, `displaycontrol`, `phonemirror`, `multimonitor`, `dexweb`, `batterymonitor`, `displayinventory`. All eight share one signature and versionCode 10.

## Passed (observed)
1. `adb install-multiple` of all eight APKs succeeded; package reported splits `base` plus the seven modules.
2. Host `MainActivity` launched; Overview showed `7/8 modules installed` and Display/Battery/Shizuku cards.
3. Bottom navigation showed Display, Battery protection, PhoneMirror, Multi Monitor and DeX Web; no separate launcher icon for any module.
4. Display panel opened, reported phone 60 Hz and "external display could not be identified"; no crash.
5. Battery protection panel opened, reported estimated power, 100% level, 25.0 °C and the 20% charge limit control; no crash.
6. PhoneMirror panel opened and showed the Shizuku-required state and PiP/input guidance; no crash.
7. Multi Monitor panel opened and showed arrange/Miracast/previous-display sections; no crash.
8. DeX Web panel opened, showed the LAN server address, Local Wireless DeX mode and Start session; no crash.
9. Force-stop then relaunch preserved installation state (`7/8 modules installed`); no fatal exception or ANR in logcat.
10. Removing only the `dexweb` split left the host running, reduced the count to `6/8`, and removed the DeX Web destination.
11. Base-only install showed `0/8 modules installed`, the "no optional modules" hint, and only Overview/Module Center/Settings navigation.
12. Installing `DexAdvancedLab-dexweb.apk` without a base failed with `INSTALL_FAILED_INVALID_APK: Full install must include a base package`.

## Not tested
- Shizuku was disconnected, so no privileged display, charging, input or recovery operation was executed.
- No external display, Miracast receiver, DeX hardware, S Pen, camera or biometric flow was available.
- Samsung One UI APIs, Qualcomm/SurfaceFlinger paths and DDC/CI cannot be validated on this emulator.
- Temporary signing; cross-build split-preserving update with the persistent Lab key remains an owner-managed gate.
- This is not the `docs/TEST-RC1.md` device checklist and must not be reported as a Samsung device pass.
