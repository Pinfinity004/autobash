# AutoBash 7.7 build 29 — focused regression review

## Findings and changes

| Finding | Cause in the reviewed implementation | Change |
|---|---|---|
| Popup disappears on refresh | Display capture temporarily hid and restored overlays on every capture | API 34+ window capture leaves accessibility controls visible; older-system fallback excludes their occupied areas |
| Side timer pauses/resets when moved | Drag handling shared pause/click behavior instead of preserving the running clock | Consumed touch sequence, separate drag/hold/click handling, unchanged monotonic deadline |
| Action becomes due during a drag | Dispatch could compete with the finger moving the marker | Defer until release, then dispatch one action without catch-up |
| Gesture beneath a control | Hiding controls could cause another visible flash | Set non-touchable flag temporarily while retaining visibility; restore on completion, cancellation or timeout |
| Guides are intrusive/inadequate | Multiple sketch walkthrough controls | Removed guides; one bottom-right Home Manual entry with offline search and detailed chapters |

## Verified

- 200 Android/Robolectric tests passed; zero failures, errors or skipped tests.
- Nine focused tests cover running drag deadlines, overdue release, cancelled drag, bitmap coordinate mapping, fallback exclusions, Manual navigation/content, capture-failure visibility and touch-flag restoration.
- Existing regression coverage includes gestures, presets, backups, practice, settings, popup layout and session recovery.
- Pure Java checks passed for crop geometry, target scheduling, timing, regions, duplicate matching, merge recovery, capture ownership/age and full-frame ordering.
- The rendered 360dp-wide Home screen was visually inspected: Manual is pinned bottom-right above the three-item navigation; the large sketch-guide controls are gone.
- Package remains com.pratik.imagetap.v7, version name 7.7, version code 29. Signing certificate matches the prior personal development release.
- Bundled manual is generated from the current source, with all Java application files escaped in its expandable appendix. It is offline and has no JavaScript.

## Practical limits

Robolectric tests do not reproduce Android's real screenshot compositor or prove that another application receives gestures. No physical device was available for this update. Window buffer dimensions, multi-window layouts, OEM Accessibility behavior and sustained timer performance therefore still need phone testing. The code rejects unexpected geometry rather than tapping with stretched coordinates.

On Android 11–13, visible controls obscure recognition in their covered area. Secure windows can reject capture. Some timed-action paths deliberately reject overlap with the main controls. Hold-to-edit intentionally pauses the Side timer, while dragging does not.

I do not treat a subjective score above 9 as evidence of device reliability. The acceptance evidence here is the automated results, inspected rendering and explicitly stated device limits.

Build and lint completed successfully: zero lint errors, 155 warnings (primarily localization, accessibility conventions and existing code/style items).
