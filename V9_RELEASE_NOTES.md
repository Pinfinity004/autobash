# AutoBash_V9_preview_Beta1

Reviewed integration release · December 3, 2026

Android version name: `9.0-preview-Beta1` · version code: `31`  
Package: `com.pratik.imagetap.v7` · minimum Android: 11 (API 30)  
Architectures: ARM64 and x86_64

## Review verdict

The external agent's changes are mostly worthwhile maintenance improvements. They address real usability, allocation and recovery problems without replacing the recognition engine. They have been integrated with the corrections below. This beta retains the established AutoTap, SmartTap, Chrono Tap and concurrent Side action features. It is not completion of the full 44-item v9 roadmap.

The supplied archive contains 18 changed production Java files relative to Preview 1. Its report describes five cycles, 212 tests and strict global-region validation. The actual archive contains the earlier 208 tests, lacks the named `QaFiveCycleRegressionTest.java`, and calls the permissive region decoder during backup validation. Therefore those report claims were not accepted as evidence for this build. The source and tests, not the report's claimed APK hash, are the basis for this release.

## Changes accepted and refined

| Area | Assessment and resulting behavior |
| --- | --- |
| Recognition cancellation | Kept the cancellation fix: remove the affected target's cooldown and consumed-frame marker when the current gesture is cancelled. Completion keeps cooldown. New session and Stop clear cooldown history. Global delay and confirmation still apply. |
| Search | Kept matching counts, direct Clear filter, an accurate empty-results message and disabled-target labels. Filtered results remain non-draggable to avoid changing the wrong entry. |
| Target editor | Kept numeric keyboards and field-specific validation. Invalid advanced rules expand their section and focus the offending input. |
| Accessibility | Kept slider labels/live values, consistent bottom-navigation selection and active mask-tool indication. These improvements do not resolve every accessibility warning. |
| Home setup | Kept a direct Enable Android access action, using a compact button instead of the proposed large card to preserve room for the three modes and Start session. |
| Drawing | Kept reusable Paint, Path, RectF and Typeface objects. Reset the reusable mask path's fill rule before each edit and removed another small glyph allocation. |
| Side timer | Kept 250 ms paused/idle polling and 50 ms playing/pending polling. This does not change the configured action interval. |
| Gesture handler | Kept a shared main-thread handler for delivery and timeouts, cleared during service destruction. |
| Target order | Kept explicit order files on preset/global restore and file-move fallback. Serialized order reads/writes/moves and removed unconditional deletion of AtomicFile's backup file. Newly created target files are not overwritten by the fallback. |
| Backup validation | Connected the strict decoder to global staging and added strict checks for numeric types, 0–1 bounds, nonempty rectangles, integer accuracy 75–100, boolean exclusion and at most 20 regions. Invalid backups fail before installation. |
| File operations | Kept missing-handler, missing-URI and missing-stream guards. Hardened global restore so the worker owns and closes staging files until installation completes, even when the Activity is destroyed. Avoids presenting completion UI on closed activities and duplicate operations. |
| Branding/manual | Launcher and Accessibility service labels are AutoBash_V9_preview_Beta1. In-app branding stays compact as AutoBash / 9 Beta 1. The offline manual includes Beta 1 behavior and regenerated application source. |

## Regression coverage added

Eight new review tests cover field-specific validation and persistence, malformed global backups without data mutation, strict region types/ranges, explicit preset order, order files in all 21 restored slots, Home/navigation semantics, a missing diagnostics destination URI, and repeated lasso/erase/restore rendering.

Two additional recognition-delivery tests cover cancellation releasing cooldown while completion retains it, and Stop clearing cooldown while ignoring late callbacks.

Existing tests also exercise all modes, popup behavior, backup round trips, session recovery, image ordering, region rules, masks and frame freshness. Native desktop tests cover recognition and parallel execution separately from Android UI tests.

## Installation

1. Export a global backup from Settings → Back up or restore everything.
2. Download `AutoBash_V9_preview_Beta1.apk` to your Android phone and open it. Allow installation from that downloader if Android asks.
3. Install it over AutoBash Preview 1. The package and original development signing identity are retained; do not uninstall merely to upgrade, since uninstalling deletes local app data.
4. Open AutoBash, verify the current mode and settings, and use Practice before running in another app. Enable Accessibility when prompted. AutoTap and Chrono Tap launch paused; SmartTap follows its existing scan behavior.

This is a development-signed, debuggable beta build. It is not a Play Store production release. A device already carrying a different signature may reject an in-place update. Android permissions are not transferred by imported backups.

## Limits and remaining work

No physical Android phone or emulator was attached during this review. Automated tests cannot establish real-app gesture acceptance, OEM overlay behavior, battery consumption, thermal performance, or long-session reliability on your phone. Gesture completion means Android reported completion, not that the receiving application performed the intended action.

The external changes mostly reduce overhead and improve reliability/UI. They do not add a new recognition algorithm, OCR or semantic understanding. No new phone-speed or battery-life improvement is claimed. Highest-score selection, confirmation, masks, region exclusions, workload balancing and screenshot testing remain as described in Preview 1.

The remaining v9 roadmap, including a shared scheduler overhaul, automatic worker tuning, conditional timelines, outcome verification, sample groups and broader UI work, remains documented in `V9_PROGRESS.md`. The original external QA report is included as historical input, explicitly not the final validation record.

## Final verified results

- Android build: successful.
- Android regression tests: 218 passed; 0 failed, 0 errors, 0 skipped.
- Native desktop recognition suite: passed, including 30 hybrid parity cases and 0/1/51/500-target ordering coverage.
- Lint: 0 errors; 143 warnings (Preview 1 had 156). Warnings remain open; this is not a warning-free stable release.
- APK signature: verified against the original development certificate.
- Packaged manual: byte-for-byte identical to the regenerated source manual.
- Physical phone/emulator: none connected; not tested.

APK SHA-256: `c03ded9ea5f135aba4f8b7a444ac535fb9873fc79e658e159c0e7dd16d929d22`

Lint categories: ApplySharedPref: 18, UnusedAttribute: 1, DataExtractionRules: 1, ObsoleteSdkInt: 1, StaticFieldLeak: 1, MonochromeLauncherIcon: 1, ViewConstructor: 8, ClickableViewAccessibility: 14, SetTextI18n: 95, RtlHardcoded: 3.
