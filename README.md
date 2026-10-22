# ImageTap 7 (0.7.0)

Personal Android 11+ application for image matching and cautious dismissal-control recognition. ARM64 phones and x86_64 devices. Everything runs locally. The bundled Latin OCR model works without a model download; the merged manifest removes Internet permission.

## Installation

This release installs as **ImageTap 7**, package `com.pratik.imagetap.v7`, beside version 6. The old signing key was not in the saved source and could not be restored. Android therefore cannot accept this build as an in-place update to the old package. Keep version 6 installed to preserve its saved targets. Disable its accessibility service before running version 7 to avoid two tappers operating together. Version 7 cannot read version 6's private app data; re-import your original screenshots.

The source includes `signing/development.jks` so subsequent personal builds can update this version without losing settings. This is a development key (alias `imagetap-v7`, password `android`), not a production publishing credential. Keep the source archive private if you want to retain sole control of signing personal updates. Production distribution needs your own protected signing setup.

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
