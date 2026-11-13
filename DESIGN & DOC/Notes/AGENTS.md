# AGENTS.md — Notes feature (Android)

Read `notes-handoff.md` first: it contains the design tokens, the component specs and a
per-screen breakdown. Reference renders are in `handoff/01-…` … `handoff/12-…` (2× PNG).

## Scope
Implement the **Notes** feature of this app in Jetpack Compose (Material 3, dark-only for now).
Screens, in build order:

1. `handoff/01-notes-grid.png`, `handoff/02-notes-list.png` — notes home (grid + list, masonry, filters)
2. `handoff/07-note-detail.png` — read view + action rail
3. `handoff/06-note-editor.png` — create/edit note (one screen, autosave)
4. `handoff/08-link-task-sheet.png`, `handoff/09-project-picker-sheet.png` — one picker component, two data sources
5. `handoff/10-note-menu-sheet.png`, `handoff/11-lock-note-sheet.png`, `handoff/12-locked-note.png` — management + encryption
6. `handoff/05-multi-select.png` — long-press selection
7. `handoff/03-search-results.png`, `handoff/04-search-start.png` — search

## Ground rules
- Tokens live in one place (`NotesTokens`): colors, type, spacing, radii from §3 of the handoff.
  No hard-coded hex values inside composables.
- Build shared primitives once: `SurfaceCard`, `IconButton`, `FilterChip`, `NoteCard`, `NoteRow`,
  `SheetShell`, `SelectableRow`, `ActionRail`, `SectionHeader`. Screens compose them.
- **One action, one place** (§4 / §6): rail = Favorite/Remind/Copy/Share; ⋮ sheet =
  Move to project/Lock/Duplicate/Details/Delete; pickers = single-field values.
  Do not add an action to two surfaces.
- Favorite uses a **heart**; there is no pin concept. Locked notes show "Locked note" as their preview.
- Every row/chip/button ≥44dp tall, visible pressed state, and correct `contentDescription`.
- Empty, loading (skeleton for search), error and offline states must exist even though only the
  populated state is in the PNGs — describe what you chose in the PR/summary.
- Data: follow the model in §7. Soft delete only; undo snackbars for favorite/move/delete/lock.

## Definition of done
- All 12 screens reachable in a debug-only screen index, matching the PNGs at 412×900dp.
- Light/dark: dark only; a `TODO` comment where a light palette would slot in.
- Ui tests or screenshot tests for: filter counts, favorite toggle moving a card between
  FAVORITES and RECENT, autosave state text, locked note hidden from search, single-select pickers.
- Anything ambiguous is listed in the PR description with the option you picked and why.

## When you're unsure
Prefer the numbers in `notes-handoff.md` over the PNG; prefer the PNG over inventing a pattern.
If a behaviour is not specified, implement the least surprising Material 3 behaviour and note it.
