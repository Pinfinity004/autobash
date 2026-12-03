# AutoBash v9 Preview 1

Version: 9.0-preview1 | Android version code: 30 | Date: November 28, 2026

This is an installable development preview, not the completed 44-item v9 upgrade. It preserves the existing AutoTap, SmartTap and Chrono Tap features and introduces the changes below. The full remaining roadmap is included in V9_PROGRESS.md in the source archive.

## Recognition and performance

- Normal-frame preprocessing is shared across workers: resized pixels, grayscale, edges, regional accuracy map and blocked-area sums. Worker search state and template caches remain separate.
- Worker jobs are assigned using measured search costs. Ownership is reconsidered every 16 full scans, preserving cache reuse between rebalances. Full-resolution tiny-target work remains per worker.
- Per-target confirmation can inherit the global rule or require 1–5 distinct matching frames. One screenshot cannot confirm itself.
- Per-target cooldown runs for 0–3600 seconds after an accepted dispatch. Cooling targets are skipped when selecting the highest eligible match. Cooldown state is in memory and resets if the service process is recreated.
- Optional ambiguity margin requires the selected target score to exceed competing returned target scores by the configured number of points (0–25). This compares entries, not multiple locations of one image, and can block similar samples of the same object.

## Target lab and organization

- Image options → Test this target opens an offline screenshot test. It shows the best returned match box, score, threshold and pixel position, or the matcher diagnostic. No actions are dispatched.
- Target lab tests expected size at screenshot resolution. It is not a complete replay of alternate-size search, live freshness, timing or confirmation.
- Newly saved targets are appended using explicit persistent order, fixing inconsistent ordering when saves share a timestamp.
- Add searchable tags to targets and search by name/tag from the collection. Clear a filter before drag-reordering.
- Advanced recognition rules are expandable so the main editor remains simpler.
- Preset and global exports retain the new target options. Existing archives without these fields use compatible defaults.

## Diagnostics and UI

- Status and Settings → Session insights shows up to 250 in-memory events, including recognition and action-block messages. Consecutive identical messages are suppressed.
- Export writes a text diagnostic report through Android's file picker. Screenshots and target images are not included. Export is explicit; Clear asks for confirmation.
- Reading diagnostics or using the target lab blocks automation on the editor screen; AutoTap is paused.
- Home displays a compact Android-access/actions readiness summary.
- The in-app manual includes the preview changes and regenerated source reference.

## Installation

This is a development-signed debug build intended for preview testing. Install AutoBash_v9_Preview_1.apk over the previous AutoBash installation. The package identifier and signing identity are unchanged. Export a global backup first if you want a recoverable copy of your setup. Android 11/API 30 or newer is required; ARM64 and x86_64 libraries are included.

Open the app and check Accessibility access after installation. If window capture is unavailable, toggle AutoBash's Accessibility service off and on once. SmartTap starts scanning; new AutoTap/Chrono sessions start paused as before. Android 14+ window capture can omit accessibility overlays; older fallback capture excludes the visible control areas.

## Validation and practical limits

Final validation: Android build succeeded; 208 regression tests passed with no failures or skips; the native recognition suite passed. Android lint reported 0 errors and 156 warnings (including text localization, accessibility, synchronous preferences and drawing allocations). These warnings remain open; this is not a lint-clean stable release. The source archive includes test, lint and signature evidence. Native desktop testing covers exact/masked matching, tiny targets, changing backgrounds, exclusions, strongest-match selection, fresh verification, parallel parity, coverage, deduplication, cache reuse and cancellation.

Illustrative desktop 51-template fixture: preview warm median times were 405 ms (1 worker), 227 ms (2) and 127 ms (4). The separately run 7.7 baseline returned 587/224/170 ms. These runs were not a controlled phone benchmark and included variable background build load; they do not establish a guaranteed percentage improvement or phone scan rate. Tracking tests also passed.

No physical phone was available. Real compositor behavior, OEM Accessibility restrictions, battery use, thermal throttling, long sessions, OCR and action success in other apps are not certified by these tests. Android gesture completion is not proof that the receiving app accepted the input.

## Still outstanding from the requested v9 scope

The full shared scheduler overhaul, OCR/semantic recognition, negative examples and sample groups, automatic worker tuning, changed-area reuse, adaptive pulse, conditional/wait-until timelines, outcome verification/retry branches, reusable sequences, multiple Side timers, application profiles, multi-match policies, expanded undo, popup snapping/locking, bulk editing, import merging and the broader UI overhaul are not included in this preview. Existing partial support is not counted as completion of these items.
