# AutoBash 7.7 — build 29

This update keeps version 7.7 and the existing package/signing identity. Install over the previous release to retain data.

## Popup refresh

Routine screenshot capture no longer hides and restores floating controls. On Android 14+, the service captures the active/focused window without accessibility overlays, maps its pixels to display coordinates and excludes uncaptured margins/higher windows. A changed window or mismatched size causes recapture instead of stretching old pixels. Intersecting gestures temporarily make controls non-touchable while keeping them visible, then restore their flags after completion, cancellation or timeout.

Android 11–13 and missing-window-info fallback leave controls visible and exclude their covered areas. This fallback cannot recognize content underneath the panel. Move it away from targets. If window capture is unavailable after updating, turn AutoBash Accessibility off and on once to refresh the changed capability.

## Side timer drag

Moving the Side button no longer toggles Play/Pause or restarts its deadline. The clock keeps running during a drag. An action that becomes due waits until release, then runs once; it does not produce catch-up bursts. Cancelling a drag restores its original position. Holding to configure still intentionally pauses. Editing and saving timing/action settings creates a paused timer.

## Detailed manual

Removed sketch guides and their buttons. A small Manual button sits at Home's bottom-right above navigation. It opens a searchable, offline reference with 18 chapters covering setup, all modes, timing, masks, exact scoring, window capture, worker/memory limits, freshness, dispatch gates, duplicate matching, global backups, recovery and troubleshooting. Expandable source listings document the exact Java application implementation in this build. Android/OpenCV internals are outside this source reference.

## Validation

Validation results are recorded in the final usability review and source evidence folder. Real-phone compositor behavior and gesture delivery still need device testing; simulated checks do not certify those.

Build and lint completed successfully: zero lint errors, 155 warnings (primarily localization, accessibility conventions and existing code/style items).
