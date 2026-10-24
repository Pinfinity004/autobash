# ImageTap_UI_Proto_1 validation

- Android Gradle assembleDebug: passed. Version code 8 / 0.7.1-ui-proto-1; same package and signing key as ImageTap 7.
- Android lintDebug: 0 errors, 55 warnings. Warnings include localization, legacy widget/accessibility conventions, allocation in custom drawing and existing application patterns.
- Eight existing pure-Java suites passed: crop geometry, target scheduling, tap timing, regional rules, duplicate similarity, merge storage, Smart policy and learned features.
- Seven Robolectric tests passed using Android API 34 native graphics: four-tab rendering and mode/tap setting changes; compact screen layout; regions rendering; target/pulse rendering; pulse expiration; image library/crop rendering; floating-control collapse/expand.
- Native rendered screens were visually inspected for layout, contrast and spacing. Start/Stop were moved to a fixed area for compact displays, editor buttons received consistent spacing, and destructive teaching labels use red on a dark surface.
- Signature and manifest verification performed on the delivered APK. No Internet permission is present.
- The decorative focus illustration is not a live feed. The operational overlay draws actual scan regions and selected candidates and is hidden before screenshots. Touch pulses are called from completed-gesture callbacks, not from detections or cancelled gestures.
- Recognition algorithms and training semantics were retained from version 7. The native vision suite was validated in version 7 and was not rerun for this UI-only iteration.
- No physical Android phone/emulator was available. Native JVM renders do not establish OEM overlay behavior, physical gesture placement, sustained battery use or real-ad accuracy. Check these on the phone with actual taps off first.

Build: ./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
Pure regressions: sh tests/run-tests.sh
Renders: app/build/ui-previews/
