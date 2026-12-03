# Changelog

Reconstructed from the build transcript of the original ChatGPT session
(2026-10-22 → 2026-10-28). Early versions were not individually tagged, so the
0.x/ImageTap rows are grouped.

## AutoBash 9.0-preview-Beta1 — 2026-12-03

Reviewed integration release, version code 31. 18 production Java files changed against
Preview 1, without replacing the recognition engine. AutoTap, SmartTap, Chrono Tap and the
concurrent Side action are preserved; the 44-item v9 roadmap is still incomplete.

- Cancellation fix: cancelling the current gesture now clears that target's cooldown and
  consumed-frame marker; completion keeps the cooldown. New sessions and Stop clear history.
- Search shows match counts, gains a direct Clear filter, an accurate empty message and
  disabled-target labels. Filtered results stay non-draggable.
- Target editor uses numeric keyboards with field-specific validation; invalid advanced rules
  expand their section and focus the offending input.
- Accessibility: labelled sliders with live values, consistent bottom-navigation selection
  and an active mask-tool indicator.
- Home gains a direct *Enable Android access* action as a compact button.
- Drawing reuses Paint, Path, RectF and Typeface objects; the reusable mask path resets its
  fill rule before each edit.
- Side timer polls at 250 ms when paused/idle and 50 ms when playing/pending, without changing
  the configured action interval.
- A shared main-thread gesture handler covers delivery and timeouts, cleared on service
  destruction.
- Explicit target-order files on preset and global restore, plus a file-move fallback;
  order reads/writes/moves are serialized.
- Backup validation now runs the strict decoder: numeric types, 0–1 bounds, non-empty
  rectangles, integer accuracy 75–100, boolean exclusion, at most 20 regions. Invalid backups
  fail before anything is installed.
- File operations guard missing handlers, URIs and streams; global restore lets the worker own
  and close staging files until installation completes.
- 8 new review tests and 2 recognition-delivery tests. **218 tests passed**; lint 0 errors /
  143 warnings.

Note: an external QA report claiming 212 tests and a `QaFiveCycleRegressionTest.java` was not
accepted as evidence — that file is absent and permissive region decoding was still in use.
The report ships as `AutoBash_v9_5Cycle_QA_Notes.txt`, explicitly historical.

## AutoBash 9.0-preview1 — 2026-11-28

First installable preview of the v9 work, version code 30. AutoTap, SmartTap and Chrono Tap
are preserved; the remaining 44-item roadmap lives in `V9_PROGRESS.md`.

- Normal-frame preprocessing — resized pixels, grayscale, edges, regional accuracy map and
  blocked-area sums — is shared across workers. Worker jobs are assigned by measured search
  cost and rebalanced every 16 full scans, preserving cache reuse.
- Per-target confirmation (inherit the global rule, or require 1–5 distinct matching frames),
  per-target cooldown of 0–3600 s, and an optional ambiguity margin of 0–25 points over
  competing targets.
- **Target lab**: Image options → *Test this target* runs an offline screenshot test showing
  the best match box, score, threshold and pixel position, dispatching nothing.
- Explicit persistent target order, searchable tags, and expandable advanced recognition
  rules so the main editor stays readable.
- **Session insights**: up to 250 in-memory events with consecutive duplicates suppressed,
  exportable as a text report. Reading diagnostics blocks automation on that screen.
- Compact Android-access/actions readiness summary on Home; regenerated offline manual.
- 208 automated tests passed; lint 0 errors / 156 warnings. Not lint-clean, and not a
  physical-device test.

## AutoBash 7.7 — November 2026

- Routine screenshot capture no longer hides and restores the floating controls. On Android
  14+ the service captures the focused window without accessibility overlays, maps it to
  display coordinates and excludes uncaptured margins; a changed window triggers recapture
  rather than stretching stale pixels.
- On Android 11–13, and when window info is missing, the fallback keeps controls visible and
  excludes the area they cover — content underneath the panel cannot be recognised, so move
  it off your targets.
- Intersecting gestures briefly make the controls non-touchable, then restore them on
  completion, cancellation or timeout.
- Side timer: dragging the button no longer toggles Play/Pause or restarts its deadline. A
  due action waits for release and fires once, with no catch-up burst; cancelling a drag
  restores the original position.
- The sketch guides and their buttons are gone, replaced by a searchable offline **Manual**
  of 18 chapters with expandable source listings.
- 200 Android/Robolectric tests passed. Lint: 0 errors, 155 warnings.

## AutoBash 7.6 — 2026-10-28

- Floating controls rebuilt: dedicated Pause/Stop row, separate full-width Quick save,
  15 sp labels on 52 dp buttons, and reserved space for status and statistics so the panel
  no longer jumps as text changes.
- Auto Tap keeps Play/Pause and Stop above secondary controls; visibility, count, speed and
  layouts use a consistent two-column layout, and secondary controls scroll on short displays.
- One help entry per form. Auto Tap dialogs and the crop editor gain help; the duplicate
  guide buttons are gone. Number selection shows an explicit readable count.
- 180 ms fade for content transitions; dialogs and action buttons do not slide while in use.
- **Export everything**: whole-setup backup covering all 7 actions × 3 preset slots, target
  images and options, names/order, active slots, regions, timed actions, timelines, Auto Tap
  plan and saved layouts, plus portable recognition and appearance settings. Restore
  validates, warns before replacing, and leaves actions **off**. An interrupted restore rolls
  back from a persistent journal.
- 168 automated Android/Robolectric tests; see `USABILITY_7.6.md`.

## AutoBash 7.5 — 2026-10-28

- Home reorganised around three plain-language tasks plus an Android access/setup card that
  leads into Practice.
- `How to use this · ?` on every main tab. Guides advance one step at a time with Next, Back,
  Close and a topic index; help never starts automation or enables Allow actions.
- Contextual guides inside Settings groups, Auto Tap dialogs and the crop editor.
- Advanced session controls collapsed by default so the main choices stay clear.
- Usability review scored 9.1/10 provisionally — an internal heuristic walkthrough, not a
  user study. See `USABILITY_7.5.md`.
- 160 automated tests passed.

## AutoBash 7.4 — 2026-10-27

- Resizable overlay popups, in both simple and advanced mode. Size is persisted per
  screen and clamped to the display bounds.
- Final deliverable of the original session.

## AutoBash 7.3 — 2026-10-27

- Auto-tap section: place N numbered tap targets, configure interval and action,
  play/pause the runner independently of target scanning.

## AutoBash 7.2 — 2026-10-27

- Session checkpointing and recovery. Ongoing session state survives the process
  being killed and restarts, instead of silently resetting to the start.

## AutoBash 7.1 — 2026-10-27

- Non-linear preset traversal. Previously targets at the end of the preset were always
  checked last and could be starved indefinitely; scanning now covers all positions.

## AutoBash 7.0 — 2026-10-27

- Parallel scan engine (`ScanEngine`): targets checked concurrently rather than in a
  sequential loop, targeting the 4.5 s full-pass time down toward 1–2 s.
- Fixed a stall where the UI sat on a stale frame showing "new frame required" while a
  valid target was on screen.

## AutoBash 6.11 — 2026-10-27

- Fresh-frame recheck fix — stale frame rejection no longer drops valid detections.

## AutoBash 6.10 — 2026-10-26

- UI/UX pass: spacing normalisation, varied typography, grouped sections, sharper
  per-section layout, redesigned launcher icon.

## AutoBash 6.9 — 2026-10-26

- Target grid: targets shown as boxes in rows/columns instead of a long scroll.
- Pulse slider minimum lowered to 0.1 s.
- Merge-duplicates threshold slider extended.

## AutoBash 6.8 — 2026-10-26

- Multi-action support: tap, swipe left/right/up/down, back, home.
- Best-match-only tapping — when several elements match, the highest-confidence one is
  chosen instead of an arbitrary one.
- Quick-save now opens an action menu (tap / back / other).
- Manual marker button to place a tap or swipe on screen, fired on an interval.

## AutoBash 6.7 — 2026-10-26

- Scan engine work; version identity moved into `setTitle`.

## AutoBash 6.6 — 2026-10-25

- Continued scan-speed work on the hybrid matcher.

## AutoBash 6.5 — 2026-10-25

- Rebrand to **AutoBash**. Cream + dark-navy palette.
- Hollow digital-punk brain logo; pulsing green nerve background reacting to touches.
- Logo interaction and redesigned home screen.

## Skiptap 6.4.1 / 6.4 — 2026-10-24

- Target-pack workflow: batch crops of ad skip/close buttons exported as transparent PNGs.
- Independent-evidence confirmation (`TapConfirmation`) so a match is verified before the
  tap fires, reducing mis-taps.

## Skiptap 6.2 — 2026-10-24

- Renamed to **Skiptap 6.2**.
- Removed the "smart plan" training feature — it was not worth the effort.
- Added a pulse slider controlling how often the screen is scanned.

## ImageTap 7 — 2026-10-23

- Ad-skip heuristics: recognise likely skip/close affordances rather than requiring an
  exact match for every possible ad variant.

## ImageTap 0.1 – 0.7 / 1.x — 2026-10-22

- Initial prototype: save image targets, detect on screen, tap the location.
- Up to 100 targets; zoomable crop confirmation.
- Accuracy floor lowered to 75–100; click-delay slider.
- Removed the auto-pause/restriction states — the session now runs until explicitly stopped.
- Per-region accuracy (loose at top, 100 % in the middle).
- Merge-duplicates feature for targets matching at 99–100 %.
