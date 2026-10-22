# Version 7 validation

- Android Gradle assembleDebug: passed (AGP 8.9.2, Gradle 8.11.1, JDK 17, SDK 35).
- Android lintDebug: passed, 0 errors / 64 warnings. Remaining warnings primarily concern programmatic UI localization, legacy widget styling, custom-view conventions and deprecated patterns retained from the earlier app.
- Pure Java regression suites passed: CropGeometry, TargetSchedule, TapTiming, RegionRules, DuplicateSimilarity, MergeStorage, SmartPolicy, LearnedFeatures.
- Native VisionMatcher regression suite passed using desktop OpenCV 4.9.0. Android packages OpenCV 4.12.0.
- Smart-policy tests include promotional-text veto, required context, disabled controls, active countdowns, excluded regions, negative/unsure-example vetoes, independent signals, exact-image requirement, ambiguous choices, stable frames, one tap per appearance, reappearance, movement, OCR failures and coordinate jitter.
- APK signature verification passed. Package com.pratik.imagetap.v7, version code 7, version name 0.7.0, Android 11 minimum.
- Final APK has no Internet permission. Bundled OCR and native libraries included. ARM64 ML Kit ELF segments use 16 KB alignment.
- No physical device or emulator was available. UI appearance, actual OCR recognition, timing, sustained operation and real-ad performance have not been validated on a phone. These remain required acceptance checks before relying on automatic tapping.

Manual acceptance scenarios: preview known and unseen controls; place misleading install/close lookalikes nearby; add a negative example; test countdown ending; move a button between frames; test global exclusions and a 100% region; test wrong-navigation observation-only behavior; confirm feedback becomes a label; stop/restart; rotate display; lock/unlock; merge/undo; confirm no gestures occur with actual taps off.
