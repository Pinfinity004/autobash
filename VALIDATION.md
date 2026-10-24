# Skiptap_6.2 validation

## Completed

- Android assembleDebug succeeded with version code 9, version name 6.2 and launcher label Skiptap_6.2.
- lintDebug: zero errors, 50 warnings, primarily legacy View/accessibility conventions, localization and custom drawing allocations.
- Six pure Java regression suites passed: crop coordinates/48x zoom; 500-target scheduling, partial-batch deferral and starvation prevention; tap timing; regional thresholds/exclusions; duplicate similarity; recoverable merge storage.
- Native OpenCV desktop suite passed: exact full-resolution matching; brightness and scale tolerance; wrong-color/text/background rejection; excluded overlap; regional strictness; transparent icons; tracking/reacquisition; repeated unchanged screenshots; masked cross over three backgrounds; 100% comparison of retained pixels only; flat white and plus-sign rejection; distinctive 8x8 target.
- Twelve Robolectric tests passed on Android API 34 with Native Graphics: eight interface tests (tabs/actions, region editor, focus feedback, compact screen, pulse fading, populated images/crop, floating collapse, 0.5–10.0s slider endpoints) and four crop/storage/handoff tests (erase/restore/undo and PNG transparency; lasso; 500 cap; Quick save temporary-file loading, save and return).
- Native app renders visually inspected for crop controls, settings slider and floating Quick save/countdown layout.
- APK signature verified. SHA-256 certificate: a864d8961f62522dcc7dd8db9ac1f62cd6ab7d8955988f4428b9aea0f8f67a72. Same signing certificate and package as ImageTap 7/UI prototype; version code increases to 9.
- APK manifest label/version checked. No Internet permission; OCR dependency and window-content retrieval capability removed.

## Limits

No physical phone or Android emulator was available. Robolectric verifies local UI/handoff logic, not actual Accessibility screenshot capture or OEM gesture/overlay behavior. Native matcher tests use desktop OpenCV 4.9.0; the APK bundles Android OpenCV 4.12.0. Real ads, extended battery/service reliability, live Quick save capture, orientation changes and device throughput still require phone testing.

The static-screen tests show repeated unchanged images remain eligible for recognition. They do not establish the exact cause of the user's observed phone failure. Removed Smart latching, corrected masked edge nonfinite scores, tiny-target resolution loss and skipped batch work were code-level findings.

Pulse timing is a minimum per-batch interval, not a promise to scan 500 templates in 0.5 seconds. An 8x8 synthetic success is not an accuracy guarantee for all tiny objects. Screen locks, secure windows and OS service suspension cannot be overridden by this app.
