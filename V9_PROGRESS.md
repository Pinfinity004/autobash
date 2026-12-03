# AutoBash v9 development checkpoint

Reviewed integration beta 9.0-preview-Beta1 / code 31. The full v9 roadmap remains in progress. See V9_RELEASE_NOTES.md for verified scope and limits.

## Implemented in source in this checkpoint
- Bounded 250-event in-memory diagnostics; consecutive duplicates suppressed.
- Status and Settings entry points for diagnostic history, refresh, confirmed clear, and explicit text export via Android document picker.
- Recognition action-block reasons recorded in history.
- Per-target confirmation override (global or 1–5 independent frames).
- Per-target dispatch cooldown (0–3600 seconds); cooling targets are skipped when choosing the highest eligible match.
- Optional ambiguity lead over another target (0–25 score points).
- Target tags and name/tag search.
- Home readiness summary.
- Pure regression cases passed under Java 17 for rules, frame identity, movement boundary and journal retention. 218 Android regression tests passed (including ten added Beta 1 cases).

## Remaining acceptance work
See V9_RELEASE_NOTES.md and tests/release-beta1-evidence for current build, test and lint results. Physical-device tests, warning remediation and all unchecked roadmap work remain. Desktop timings do not establish phone performance. Ambiguity currently compares returned matches across target entries, not multiple positions of the same template. Runtime cooldown history is intentionally in-memory and clears on new session, Stop or process recreation; cancellation releases the affected target cooldown. Manual regenerated for this preview.

## Complete 44-item roadmap
1 Region-first expanded search — pending
2 Shared preprocessing — normal frames implemented; tiny/full-resolution remains per lane
3 Discovery/tracking — existing partial support; improve
4 Changed-area reuse with fresh checks — pending
5 Dynamic worker balancing — measured cost allocation every 16 scans implemented
6 Measured automatic worker tuning — pending
7 Buffer reuse — pending
8 Template precomputation — existing caches; extend
9 Adaptive pulse — pending
10 Recognition styles — pending
11 Shape/background matching — pending
12 Sample groups — pending
13 Negative examples — pending
14 OCR — pending
15 Accessibility semantic matching — pending
16 Ambiguity rejection — implemented across entries; multi-position pending
17 Per-target confirmation — implemented; Android regression tests passed
18 Outcome verification — pending
19 Shared scheduler — existing gesture gate; scheduler overhaul pending
20 Block reasons — existing reasons now logged
21 Session history — implemented in memory
22 Diagnostic export — implemented; no screenshot export
23 Recognition regression dataset — pending
24 Physical-device/long-session tests — pending; requires device
25 Performance metrics — pending
26 Recovery explanations — existing; review pending
27 Conditional steps — pending
28 Wait-until steps — pending
29 Failure branches — pending
30 Reusable sequences — pending
31 Multiple Side timers — pending
32 Per-target cooldown — implemented; Android regression tests passed
33 Application profiles — pending
34 Multi-match policies — pending
35 Session limits — pending
36 Progressive disclosure — existing; redesign pending
37 Improved mask editor — pending
38 Test-this-target — offline expected-size screenshot lab implemented
39 Search/tags/bulk — search/tags implemented; bulk pending
40 Undo destructive edits — existing merge undo; others pending
41 Popup snapping/locking — pending
42 Readiness checklist — initial summary implemented
43 Practice explanations — pending
44 Import inspection and merge — pending

Next dependency order: physical-device acceptance and lint triage; centralize scheduling; implement recognition data-model additions and test sets; implement conditional automation; refine UI; benchmark and package only after acceptance.
