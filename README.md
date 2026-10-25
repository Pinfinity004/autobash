# Skiptap_6.3

Personal Android image-recognition tapper. Android 11+, ARM64 and x86_64.
Version name 6.3; internal version code 10. Package remains com.pratik.imagetap.v7 so this is an in-place update of ImageTap 7 / ImageTap_UI_Proto_1 with the included existing development signing key.

## Install

Install Skiptap_6.3.apk over your existing 6.2, version 7 or UI prototype. Do not uninstall first: saved images, regions and settings are retained. Older ImageTap version 6 has a separate package and cannot transfer its private data automatically. Enable **Skiptap_6.3 recognition** in Android Accessibility settings. No Internet permission is requested; matching runs on the phone.

## New in 6.3 after review

Tap an image to edit its name, active state, source screenshot width and allowed search area. Use Top right for controls that must only match there, or draw a custom area. The complete candidate box must fit; global exclusions still apply. For the supplied 709-pixel screenshot crops, enter 709 as source width, not the icon width. Quick save remembers the full capture width by default. Imports with unknown width retain the original pixel-size behavior.

Priority scheduling now yields under limited processing budgets. Capture tickets and screenshot timestamp checks reject stale work. The floating status reports cycle coverage, and tiny targets reuse one full-resolution frame per batch. Crop selections/masks survive activity recreation. Image writes are atomic; malformed target settings disable the target. Two-frame confirmation defaults on unless an explicit preference was saved.

See REVIEW.md for reproduced failures, results, practical limitations and phone acceptance checks. No semantic training or Smart mode has been reintroduced.

## Existing features

- Smart recognition, OCR, teaching, outcome review, semantic classification and training UI are removed. No training is required. Old teaching files are unused; existing image targets and global regions remain.
- Up to **500 image targets**, with gallery pages of 30 and a bounded native template cache. Duplicate review and recoverable merge remain; undo supports the new 500-image limit.
- **Scan pulse: 0.5–10.0 seconds**, in 0.1-second steps. This sets a minimum interval between capture starts, not a guaranteed processing time. Capture preparation adds about 80 ms; slower devices/large targets can take longer. The floating control shows a live countdown/progress bar and an indeterminate bar while capturing/analyzing.
- Each pulse checks a fair rotating batch of 1–4 saved images. It does NOT promise all 500 images every half-second. A likely match is prioritized for confirmation; unfinished targets retry with bounded deferrals so one expensive image cannot permanently starve the library. At 500 images, a full sweep may take several minutes. Keep the active library focused and use duplicate merge.
- **Quick save** replaces Teach. It hides the overlay, captures the current screen, opens the crop/mask editor, and returns to the previous screen after saving or cancelling. Scanning waits while the app/editor is open so the editor itself cannot be tapped. The session remains active. The temporary capture is removed after loading.
- Crop supports any rectangular aspect ratio, freehand **Lasso**, **Erase / Restore** brushes (1–32 original pixels), mask undo, pinch/pan and up to **48×** zoom relative to fit. PNG transparency stores the ignored pixels. Zoom changes the editing view, not the source resolution.
- Retained-symbol matching uses color and silhouette edges. Erased/transparent background pixels do not contribute to color verification. Flat areas are not accepted as symbols just because their colors match. A cross is still a visual template, not a semantic understanding of a close button; different styles, colors or sizes may need additional targets.
- A numerical failure in normalized masked edge matching (nonfinite scores on quiet regions) is eliminated by bounded edge overlap scoring. Repeated identical screenshots are processed; no screen motion or accessibility content-change event is required.
- Small templates use native screenshot resolution when their shortest side would be below 24 pixels at the regular working resolution. Larger templates use a 720-pixel-wide working image plus full-resolution verification at 100%.

## Capture a cross on a moving background

1. Leave **Tap on detection** off while checking a new target.
2. Start a session; press **Quick save** on the desired screen.
3. Draw a tight rectangle around the cross, pinch to zoom, then use Lasso or Erase to remove the surrounding scenery. The dark green underlay indicates ignored pixels. Restore can bring back accidentally erased parts. Use a 1–3 pixel brush for fine edges.
4. Save. Set image similarity around 90–94% initially and check the green candidate outline. 100% compares the retained RGB pixels exactly and is easily broken by anti-aliasing, scaling or changed edge colors.
5. Enable **Tap on detection** once your target locations behave as intended. **Repeat visible targets** permits further taps on an unchanged screen; turn it off to tap once per appearance. **Two-frame confirmation** adds another pulse before a tap.

## Size and recognition limits

The crop accepts 8×8 through 1200×1200 original pixels, with at least 16 retained pixels. Search rejects a scaled candidate below 8 pixels on either side. A distinctive synthetic 8×8 target passes the native-resolution test, but this is not a real-world minimum accuracy guarantee. Prefer clear symbols around 16×16 or larger. Blurry, compressed, low-contrast, partially hidden or heavily anti-aliased symbols can fail at any size. Large zoom cannot create missing image detail.

The entire visible screenshot is searched, excluding configured do-not-scan areas and the floating control's covered rectangle. Regional thresholds use the candidate center and apply independently of the chosen image; the highest applicable region threshold wins. Exclusions reject overlapping target boxes. Scaling searches approximate sizes from 65% to 150% of the source-width-calibrated size, with refinement around viable matches. Rotation and arbitrary perspective are not supported.

A mask ignores erased scenery; it does not infer all possible skip controls or guarantee that a cross will dismiss an ad. Match scores are similarity measures, not probabilities. A fading touch ring means Android completed the gesture, not that the destination app accepted or acted on it.

## Session behavior

The loop is timer-driven and independent of screen animation. Android screenshot failures, screen-off and lock states show a reason and retry. Android may still suspend/terminate accessibility services or deny protected screenshots; an app cannot guarantee uninterrupted operation against those OS restrictions. The service resumes a previously active session when Android reconnects it. Stop clears that request.

Tap delay is a separate minimum interval between dispatched taps (0–5000 ms). A zero tap delay does not bypass the chosen scan pulse. No overlapping capture jobs or gestures are intentionally queued. Scan results older than 2 seconds are discarded and retried to avoid touching obsolete coordinates.

## Build and tests

JDK 17, Android SDK 35, Gradle 8.11.1 / AGP 8.9.2. OpenCV Android 4.12.0. Source includes a personal development signing key for updates; keep it private.

```
./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
sh tests/run-tests.sh
OPENCV_DESKTOP_JAR=/path/to/opencv-4.9.0-0.jar sh tests/run-tests.sh
```

The optional desktop OpenCV JAR is the org.openpnp distribution for the native matcher regression suite. Android ships OpenCV 4.12.0; device validation is still required. See VALIDATION.md for checks actually performed and remaining limits.
