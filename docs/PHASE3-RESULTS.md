# Phase 3 — Device validation

Date: 2026-12-11
Version: 0.3.0-alpha, package com.dexadvanced.app.lab.
Tested code: e5ceddf948bec7c73b1b751d2bce27d3442ae103.
CI: https://github.com/bjendaik/DexAdvancedLab/actions/runs/48771540650 — build, SDK tests, lint, signed APK verification and catalog job succeeded.

## Owner-reported results
The owner reported "Đạt hết" after the ten-step device checklist. All ten are recorded as owner-reported PASS, not independent observation:
1. Install A, B, C.
2. Start A.
3. B is blocked while A owns mock.display.
4. C starts concurrently with A.
5. Stop A.
6. Start B after A releases mock.display.
7. Stop C without stopping B.
8. Stop B; no outstanding leases.
9. Uninstall B while A and C remain installed.
10. Reinstall B from GitHub.

## Limits and outstanding checks
Resource ownership and lifecycle are process-local and mock-only; they do not establish isolation of actual Android/DeX/Shizuku resources. Android may restart the host process on split install or removal. Persistent signing and upgrades, offline/cancel/restart cases, mismatched signature/version/package rejection on device, split-only installation rejection, and removal of the host while splits are installed are not separately confirmed by this checklist. No real-feature migration yet. Preserve tested code and this report on phase3-verified. Do not merge to main or change Classic without explicit owner approval.

## Recommended next gate
Before migrating a real module: finalize Lab-only persistent signing, close outstanding acceptance cases, review a low-risk read-only module and its dependency boundary, define actual resource ownership and cleanup contracts, and test on the Lab branch. Keep production repository unchanged.
