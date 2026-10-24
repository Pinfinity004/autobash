# ImageTap_UI_Proto_1

UI prototype 1 · version code 8 · version name 0.7.1-ui-proto-1. Android 11+, ARM64 / x86_64.

## Interface

Charcoal surfaces, emerald accents, readable typography, rounded cards and four navigation tabs: Run, Images, Studio and Settings. Crop, teaching, region and duplicate dialogs share the dark theme. A new adaptive launcher icon matches the floating control. Short entrance animations and an animated focus illustration respect Android animation settings and the app’s Reduce motion switch.

The floating control collapses to a draggable focus icon. Tap the icon to expand; drag it or the status text to reposition. Teach and Stop remain in the expanded panel.

Subtle green corner guides indicate the scanned screen / configured regions; excluded zones are clipped from the guides. A brighter green outline and center point mark the selected candidate. A fading green pulse appears only after Android reports that a dispatched gesture completed. This is touch feedback, not proof that the target app accepted the action. Effects are temporarily hidden before each screenshot so recognition does not see its own drawing. They are available in both Smart and Image modes. Settings includes switches for focus guides, touch pulses and reduced motion.

## Installation

Install ImageTap_UI_Proto_1.apk over ImageTap 7. It uses the same package (com.pratik.imagetap.v7) and signing certificate with a higher version code, so version 7 targets, teaching examples and settings are retained. The launcher name becomes ImageTap UI Proto 1. Do not uninstall version 7 first.

Version 6 uses a different package/signing key; its private data cannot transfer automatically. Keep it installed if you need its saved data, but disable its accessibility service while using this build.

The source includes the existing personal development signing key so future builds can update this installation. Keep it private; production distribution needs your own protected signing setup.

## Start here

1. Enable **ImageTap 7** in Android Accessibility settings. It now requests window-content access as well as screenshot and gesture capability. Allow restricted settings from Android App info if Android requires it for a sideloaded app.
2. Leave **Enable actual taps** off. Smart dismissal mode starts on by default, with a decision threshold of 85.
3. Start a session and open the screen you want to inspect. The floating panel explains candidates/rejections; a yellow outline marks the selected candidate. Drag the status area to move the panel out of the way. Its covered area is excluded from recognition.
4. Use **TEACH** to capture the current screen. Draw around one button, zoom if needed, then label it **Skip / close**, **Do not click**, or **Unsure**. Enable location learning only for a complete screenshot of an ad. Cropped standalone icons must leave this off.
5. Supply both real dismissal controls and misleading controls. Inspect preview behavior on unfamiliar layouts before enabling taps.
6. After a real tap, use **Review last attempted tap**. Your correct/wrong/unclear feedback saves a positive/negative/unsure example of the tapped box. It is applied once per saved attempt. You can also adjust the box manually in the teaching editor.

## Smart recognition pipeline

- Read available UI text, content descriptions, clickable/enabled state and bounds through Android Accessibility. Some games/WebViews do not expose useful nodes; this is optional evidence, not a requirement to scan an app.
- Bundled ML Kit Latin OCR supplies text and bounding boxes. English dismissal/promotion rules recognize common phrases; this is not a multilingual semantic model.
- OpenCV generates small visual candidates and searches saved positive patterns in a bounded round robin.
- A small **example-trained nearest-neighbour classifier** compares normalized 24x24 grayscale features with your positive, negative and unsure examples. Normalization supports light/dark variations and scale changes, but it is not a pretrained neural model that already understands all ad designs.
- Original examples retain button crops, a reduced surrounding screenshot, relative location and explicit label. Imported old image-mode targets are not silently treated as confirmed safe controls: use **Teach from an existing saved target** to label them.
- Decision scoring combines semantics, UI state, appearance and learned location. Position alone never authorizes tapping. Negative or unsure examples, promotional wording, active countdowns and excluded regions can veto a click. Nearby isolated countdown numbers are also considered.
- Independent evidence, a minimum decision score, two stable observations, a minimum one-second interval and unambiguous selection are required. Scores are heuristic evidence strength, not calibrated probabilities.
- After one tap, the same visible button is blocked until it disappears for three scans. Smart mode does not honor Image mode's repeat-tap switch. It waits for an observed outcome before attempting another control.
- Screen changes are recorded as **unconfirmed observations**, never automatic positive training. A changed app triggers observation-only behavior in that destination; returning to another app clears that restriction. Feedback remains manual because a changed screen does not establish success.
- Local history keeps the latest 100 events. Only the latest attempted-tap screenshot is retained for outcome review. Teaching examples have a separate limit of 100. Delete teaching data/history from the app when no longer needed.

## Regions and controls

The black screen map is global and supports zoom/pan, independent accuracy areas and red **Do not scan** areas. Exclusions mask pixels before Smart OCR/proposals and reject intersecting UI candidates; screenshot capture itself still includes the entire display. Region coordinates scale with the screen. Non-excluded regional thresholds override the global default; highest wins when regions overlap.

In **Smart mode**, regional percentages set minimum decision scores. A 100% region additionally requires an exact saved-example pixel match. It still cannot guarantee the button's true destination. The main image-accuracy slider applies only to **Image mode**, while Smart mode has its own labeled decision threshold.

In **Image mode**, version 6's OpenCV structural/color matcher remains: 75–100% match threshold, up to 100 targets, exact pixels at 100%, 0–5000 ms tap delay, optional two-frame confirmation and repeat taps. Duplicate review scans all saved image entries at 99/100%, keeps your selected original and supports undo. The duplicate tool does not merge differently labelled teaching examples.

Smart mode has a one-second minimum interval plus recognition time and an outcome observation period. It intentionally does not perform repeated rapid taps. Image mode keeps the original fastest option.

Sessions retry temporary failures and wait through screen locks. Stop ends the session. Android can still suspend/kill the service or deny protected screenshots. Opening ImageTap's settings/teaching UI leaves the session active but suppresses Smart taps on its own controls.

## Limits and evaluation

A fake close icon can be visually identical to a real one. Pixels, text labels and a few examples cannot guarantee destination or behavior. This build is a functioning, conservative recognition framework, not a universally trained ad-skipping model. Novel patterns may be missed. OCR currently uses the Latin model with English keyword rules; animations, tiny symbols, misleading labels, video content and rendering changes can still cause errors.

Use diverse examples and counterexamples. Test on ads not used for teaching. Track wrong clicks separately from missed dismissals. Record device, display settings, candidate score, region settings and outcome. Preview mode is the first evaluation step; do not interpret an automated 'screen changed' event as verified success.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 35. Run `./gradlew :app:assembleDebug :app:lintDebug` (Windows: `gradlew.bat`). Gradle 8.11.1 / AGP 8.9.2. Dependencies: OpenCV Android 4.12.0 and bundled ML Kit text recognition 16.0.1. First build requires network downloads. The application itself has no Internet permission.

## Tests

`tests/run-tests.sh` runs pure Java regression tests for crop coordinates, fair target scheduling, timing, regions, duplicate grouping, recoverable merges, Smart policy vetoes/stability/ambiguity, and learned-feature normalization.

For the native matcher suite, set `OPENCV_DESKTOP_JAR` to the OpenPnP OpenCV 4.9.0-0 desktop jar. Android uses 4.12.0. The native test covers exact pixels, brightness, scale, wrong text/color, transparent icons, exclusions, regional thresholds, coordinate refinement and tracking.

Android compilation/lint and the automated test results are reported with the release. Physical-phone UI, OCR behavior and real-ad reliability still require device testing; desktop tests do not establish real-world accuracy.

OpenCV's license is included in app assets. ML Kit is distributed under Google's applicable terms; see https://developers.google.com/ml-kit/terms .
