# Notes — Android UI handoff

Source of truth: `Notes.pen` (pen.dev document) + the PNGs in `./handoff/`.
Target: Android app ("TODO" app), Notes feature. Compose + Material 3 recommended.

This doc is written to be read by a coding agent. Every screen section lists: purpose,
composition (top → bottom with px), data shown, states, interactions, and edge cases.
Use the PNG next to each section for visual reference; use the numbers here for layout.

---

## 1. What's in this folder

| File | Frame | Purpose |
| --- | --- | --- |
| `handoff/01-notes-grid.png` | Notes · 01 Grid | Notes home, masonry grid + favorites strip |
| `handoff/02-notes-list.png` | Notes · 02 List | Notes home, list layout |
| `handoff/03-search-results.png` | Notes · 03 Search results | Search with results (highlighted matches) |
| `handoff/04-search-start.png` | Notes · 04 Search start | Search idle state (recents, scopes, suggestions) |
| `handoff/05-multi-select.png` | Notes · 05 Multi-select | Long-press selection mode |
| `handoff/06-note-editor.png` | Notes · 06 Editor | Create + edit note (same screen) |
| `handoff/07-note-detail.png` | Notes · 07 Detail | Read note + quick action rail |
| `handoff/08-link-task-sheet.png` | Notes · 08 Link task | Link note → task (single-select) |
| `handoff/09-project-picker-sheet.png` | Notes · 09 Project picker | Move note → project (single-select) |
| `handoff/10-note-menu-sheet.png` | Notes · 10 Note menu | ⋮ overflow for note management |
| `handoff/11-lock-note-sheet.png` | Notes · 11 Lock note | Confirm + explain encryption |
| `handoff/12-locked-note.png` | Notes · 12 Locked note | Editor state for an encrypted note |

The frames named `Notes — Redesign™` / `Notes — Polished` in the `.pen` doc are the *previous*
iteration; ignore them. Use `Notes · 01` … `Notes · 12`.

## 2. Product intent (non-negotiables)

1. **Writing first.** The editor is a document, not a form. Title and body are flat, edge-to-edge text.
2. **Filters are chips, not dashboards.** Compact, combinable, thumb-reachable, count-inline.
3. **Favorite ≠ pin.** A heart is a *save* state and must have a visible home (the FAVORITES strip).
4. **One action lives in one place.** Quick, reversible actions in the bottom rail; management
   actions in the ⋮ sheet; single-field values (project/task/reminder) in picker sheets.
5. **Locked means locked.** Encryption is explained once, at the moment of the decision, then
   reduced to a one-line state indicator.

## 3. Global frame & tokens

### Layout
- Screen: **412 × 900 dp** (Pixel-class). Design assumes status bar **44dp**; bottom system
  navigation is *not* drawn — render nav bar/insets yourself.
- Horizontal page padding: **20dp** (sheets use **16dp**; full-bleed sections use 16/20 per spec).
- Fixed bottom elements are anchored: FAB, nav bar, action rails, sheet footers.

### Color tokens
```
bg                #121216   screen background
surface           #1B1B21   cards, pills, nav bar, sheets
surfaceRaised     #23232B   popovers, inputs inside sheets, secondary buttons
surfaceHi         #2A2A31   chip tiles inside rows, pressed icon buttons
hairline          #26262E   dividers
textPrimary       #F4F4F7
textSecondary     #A3A3AE
textTertiary      #71717C
textFaint         #5C5C66   timestamps, footnote, screen-level meta
heartActive       #FF6E8A   favorite
heartInactive     #4A4A55
accentSearchMatch #F0C674   matched term in search results
lockPurple        #C9B6F0   icon/label on lock UI
lockSurface       #2C2740   lock tile background
lockBanner        #241E33   locked banner background
okGreen           #8FD3A6   "saved" check
noteBlue          #16212D   tinted note card / blue project
noteGreen         #17241C   tinted note card / green project
notePurple        #1D1A28   tinted note card / purple project
```
Project/note accent colors (rails, dots, tiles): green `#8FD3A6`, blue `#7FB8E8`,
purple `#B69CF0`, amber `#F2C063`, neutral rail `#3A3A44`.
Overlays used as fills in the design (white 4–8%, black 60%): implement as
`Color.White.copy(alpha = .06f)` etc. Scrim over sheets: `#0B0B0E` at 60%.

### Type scale (Inter; use Roboto/Inter on Android)
```
Display / screen title   30sp / 800 / ls -0.9
Sheet title              17sp / 700
Note title (editor)      25sp / 700 / ls -0.4 / lineHeight 1.25
Note title (detail)      24sp / 700 / ls -0.4 / lineHeight 1.25
Note title (card)        13.5sp / 700 / lineHeight 1.28
Note title (favorites)   13sp / 700 / lineHeight 1.3
Note title (list row)    14sp / 600 / lineHeight 1.25
Body (editor)            14sp / 400 / lineHeight 1.65 / #DCDCE4
Body (detail)            15sp / 400 / lineHeight 1.75 / #E2E2E9
Card preview             12sp / 400 / lineHeight 1.5 / textSecondary
Row preview              12sp / 400 / lineHeight 1.4 / textSecondary
Chip label               12sp / 600
Chip count               11sp / 600
Meta chip label          11.5sp / 600
Section label            10.5sp / 700 / ls 1.0 / uppercase / #8A8A95
Timestamp                10.5sp / 400 / textFaint
Footnote                 10.5sp / 400 / #5C5C66
Action rail label        9.5sp / 600
Nav label                9sp / 600
```
Icons: **Lucide** (outline). Sizes: 24 (FAB), 22 (AI), 17–18 (nav/toolbar/icon buttons),
15–16 (inline actions), 13–14 (row leading, hearts in cards), 11–12 (chips, section labels).

### Spacing / radii
Spacing steps: **2, 4, 6, 8, 10, 12, 14, 16, 20**. Gap between grid columns: **10**.
Radii: pill **17–18** (chips), **16** (cards/list rows), **14** (icon buttons 40dp),
**12** (icon buttons 36dp, small tiles, buttons), **22** (nav bar), **26** (sheet top corners),
**19 / 27** (FAB, 56dp).

## 4. Component specs

### 4.1 SearchEntry (collapsed)
Height **46**, radius **16**, fill surface, inner padding **14**, gap **10**.
Leading icon `search` 17 textTertiary; placeholder **13.5sp** textTertiary
("Search notes, tasks, links"); trailing `mic` 16. Whole surface is a tap target →
navigates to Search (03/04) with the field focused.

### 4.2 FilterChip (with count)
Height from padding **7/11**, radius **17**, gap **5**, label 12/600, count 11/600.
- **inactive:** fill surface, label textSecondary, count `#6E6E79`, optional icon 12.
- **active:** fill textPrimary, label + count `#121216`, count at 60% alpha.
Icons: `heart` (Favorites, always heartActive pink even when inactive), `lock`, `bell`.
Chips are **combining** filters; "All" is exclusive (tapping it clears others).

### 4.3 NoteCard (grid, masonry)
Width = `(screen - 40 - 10) / 2` ≈ **170**. Padding **13**, gap **8**, radius **16**,
fill surface (or a note tint), `clip`.
- Header row: optional 6dp color dot (aligned to first line, top offset 5) + title
  (fill width, max 2 lines, ellipsis) + **heart 14** (right, `#4A4A55` / `#FF6E8A`).
- Preview: 12sp, max 2 lines, textSecondary, **stripped of metadata** (never prefix with project name).
- Footer row (space-between, centered): project chip (icon 9 + 9.5sp label, padding 4/7,
  radius 7, fill white 6%) and timestamp 10.5 textTertiary.
- Vault/locked variant: header gets a `lock` 12 in lockPurple, preview replaced by a
  lock box (fill `#2C2740`, radius 10, padding 9/10, `lock` 11 + "Encrypted · AES-256" 11/600 `#D6C8F5`).
Masonry: two independent columns (`LazyVerticalStaggeredGrid`, 2 columns, gap 10).

### 4.4 NoteRow (list)
Height auto (~58–62), padding **10/13**, radius **16**, gap **11**, fill surface, clip.
- Left rail **3 × 22**, radius 2, project color (neutral `#3A3A44` if none); locked notes
  show `lock` 13 lockPurple instead of a rail.
- Title 14/600 (1 line), preview 12 textSecondary (1 line, truncated).
- Right column (end-aligned, gap 6): **heart 15**, timestamp 10.5.
- **Favorited** row: 2dp inner left stroke `#FF6E8A` at 30% + filled heart.
No "member initials" avatars — there is no such data.

### 4.5 FavoritesStripCard
Fill-into `(screen - 40 - 10) / 2`, padding **12**, gap **7**, radius **15**, tinted fill.
Title 13/700 max 2 lines + filled heart 13. Preview 11.5sp, max 2 lines, tinted secondary.
Section header above: filled heart 11 + "FAVORITES 2" (section label) + "See all" 11/600 textTertiary.

### 4.6 SectionHeader + SortChip
Label: 10.5/700, ls 1, uppercase, `#8A8A95`, e.g. `RECENT · 6`.
Right: SortChip padding 5/9, radius 9, fill surface, label 11/600 ("Updated") + `chevron-down` 11.
Tapping opens sort menu: **Updated / Created / Title A–Z / Project**.

### 4.7 MetaChip (editor)
Padding **7/10**, radius **10**, gap 5, label 11.5/600, icon 12.
- linked: fill white 8%, 1dp stroke white 10%, label textPrimary, trailing `chevron-down` 11, leading icon in the project color.
- empty: fill surface, 1dp stroke white 6%, label textSecondary, icon textTertiary.
Trailing lock icon button 34×34, radius 10, fill lockSurface when active.

### 4.8 IconButton
40×40 / radius 14 (screen-level) or 36×36 / radius 12 (inside top bars). Fill surface,
icon 17 `#D8D8DE`. Active state: fill surfaceHi, icon textPrimary.

### 4.9 BottomSheet shell
Width = screen, radius **26** top corners only, fill surface, padding **4/16/16/16**, gap **10–12**.
Handle: 36×4, radius 2, `#3E3E48`, centered, 6dp vertical padding.
Header row: title 17/700 + `x` close button 30×30 radius 10 (fill white 6%).
Scrim `#0B0B0E` 60%. Drag-to-dismiss, tap-outside-dismiss. Max height ~85%.

### 4.10 SelectableRow (radio) — task/project pickers
Padding **9–10 / 10–11**, radius **13–14**, gap 10–11, fill surface; **selected**:
fill surfaceHi + 1dp stroke `#3E3E48`.
- Leading variant A (task): radio 19 → ring 1.5dp, unselected `#4E4E58`, selected textPrimary + 9dp filled dot.
- Leading variant B (project): tile 32×32 radius 10 fill white 6% + icon 15 in project color, radio at trailing edge.
- Text: title 12.5–13/600 + meta 10.5 textTertiary ("Project · due Nov 12" / "3 notes").
- **Radio, not checkbox**: one note → one task / one project.
- Unlink option is always the first row ("No task" / "No project").

### 4.11 ActionRail (note detail)
Height **64**, radius **20**, fill surface, padding **10/8**, 5→4 equal-width items, page inset 16.
Item: icon 17 + label 9.5/600, gap 4, 44dp tall tap area.
Contents: **Favorite · Remind · Copy · Share**. (Delete intentionally not here.)

### 4.12 Selection mode
Row leading check: 21×21 circle, unselected = 1.5dp stroke `#4E4E58`; selected = filled
textPrimary + `check` 12 in `#121216`. Selected row: fill white 6% + 1dp stroke `#F4F4F7` 30%.
Context bar replaces the screen title: `x` 36 + "2 selected" 18/700 + "Tap notes to add or remove"
11.5 + "Select all" pill. Bottom action bar (docked, height 66, radius 20, fill surface):
**Favorite · Lock · Move · Duplicate · Delete** (Delete label/icon heartActive).

### 4.13 FAB / NavBar / Assistant
FAB 56×56, radius 19, fill textPrimary, `plus` 24 dark, shadow 0/10/24 black 53%,
16dp above the nav, 20dp from the right edge.
NavBar: height **64**, radius **22**, fill surface, padding 6, gap 2; 4 equal items,
active item = textPrimary pill radius 17 with dark icon 18 + label 9/600.
Assistant button sits **outside** the bar: 64×64, radius 22, fill surfaceRaised, `sparkles` 22.

### 4.14 LockedBanner
Fill lockBanner, radius 12, padding 9/12, gap 8: `lock` 13 lockPurple,
text "Locked · hidden from search and previews" 10.5 `#C9C3DC` (fill width),
"Unlock" 10.5/600 lockPurple. One line, never a 50dp hero banner.

## 5. Screen specs

### 01 — Notes · Grid (home)
Purpose: browse all notes; favorites surfaced; enter note; create note.
Composition: StatusBar 44 → TitleRow (title "Notes" 30/800 + meta
"8 notes · 2 favorites · synced" 12 `#71717C`; trailing `list` toggle + `ellipsis-vertical`,
40×40, gap 8) → SearchEntry (46) → FilterChips row (All 8 · ♥ Favorites 2 · 🔒 Vault 0 · 🔔 Reminders 3)
→ FavoritesSection (label row + 2 tinted cards, height ~99) → SectionHeader ("RECENT · 6" + "Updated ⌄")
→ masonry grid (2 columns, gap 10) → FAB → NavBar + Assistant.
Data: 8 notes total, 2 favorited (shown in the strip **and excluded** from RECENT so counts add up),
2 locked, 3 with reminders.
Interactions: tap card → 07; tap heart → toggle favorite (with undo snackbar; card may move
between strip/grid after a short animation); tap chip → filter in place; tap view toggle → 02;
tap search → 03/04; long-press card → 05; FAB → 06 (new).
Empty states: no notes → illustration/short text + "Create a note" button, chips row still visible
with all-zero counts; favorites empty → strip collapsed (show only the section labels if the filter
is active with 0 results, plus "No favorites yet — tap the heart on any note").

### 02 — Notes · List (home, list layout)
Same header, chips, FAB, nav as 01; content is grouped rows:
`FAVORITES 2` (2 rows, rose left stroke) → `RECENT · 6` (6 rows).
Row spec 4.4. View toggle now shows `grid-2x2`. Tapping a row → 07. Long-press → 05.
Sorted by the chosen sort (default: Updated desc).

### 03 — Search · Results
Purpose: find notes/tasks/projects and act on the result.
Composition: StatusBar → SearchHeader (`arrow-left` 36 + focused field 46 + "Cancel" 13/600) →
scope chips (`Everything` active, Favorites, Vault, This week) → meta row ("8 results" 11.5/600
+ "Relevance ⌄") → results grouped by entity:
`NOTES · 4` (result cards), `TASKS · 2`, `PROJECTS · 1` → ghost action row
(`+ New note called “design”` with "Enter" hint) → footer microcopy
"Titles, bodies, tasks and projects are searched".
Result card: padding 11/13, radius 15, gap 7, fill surface. Title 14/700 with the matched
substring in `#F0C674`; snippet 12.5 with the match highlighted the same way; meta row =
project chip + timestamp; trailing heart 14.
Task row: tile 30 radius 10 (white 6%) + `circle-check` 16, title 13.5 with highlight,
meta "Project · due Nov 12". Project row: tile 34 with `folder` in project color, name with
highlight, "Revamp the entire UI/UX · 12 notes", `chevron-right`.
Behaviour:
- Search across note titles, note bodies, task titles, project names (and encrypted notes only
  after unlock — see §7).
- Debounce 250ms, min 2 chars; show skeletons above the fold while querying.
- Highlight is case-insensitive substring, first 2 occurrences per field.
- Group order fixed: Notes → Tasks → Projects; empty groups are hidden; if all empty show
  "No matches" + the create-note ghost row.
- Scope chips filter the same result set; "Cancel" returns to 01/02 with the query cleared.

### 04 — Search · Start (idle)
Purpose: make search feel like a tool before typing.
Composition: header (empty field, autofocus, `mic` trailing) → `RECENT` + "Clear" + dismissible
recent chips (history icon 12 + term 12.5 + `x` 12) → `QUICK FILTERS` chips (Favorites active,
Vault, Reminders, This week) → `SEARCH INSIDE` rows (Fitness Goals "3 notes · green",
Mobile App Redesign "12 notes · 8 tasks", Encrypted vault "2 locked notes", each with
tile 32 + chevron) → `SMART SEARCHES` rows (Untitled notes "1 empty note",
With reminders "3 upcoming", Edited this week "5 notes") → `TRY` suggestion pills
("meeting notes", "shopping", "aes-256", "priya") → tip card: "Press and hold a note to select
several, then favorite, lock or delete them at once."
Behaviour: recent searches persist last 8, MRU, removable individually and with Clear.
Tapping a scope row runs a scoped query immediately.

### 05 — Multi-select
Entered by long-press on any card/row (also from ⋮ "Select notes" if added).
Composition: context bar (see 4.12) → list rows with leading check circles, grouped
`FAVORITES 2` / `RECENT · 6` → docked action bar.
Behaviour: tap toggles; "Select all" toggles all visible; close (x) or back exits;
actions apply to the selection and show a snackbar ("3 notes locked" / "Deleted 2 notes · Undo");
Delete from a locked note requires biometric confirmation.

### 06 — Note editor (create + edit)
Purpose: the single writing surface.
Composition: StatusBar → TopBar (`x` 36 + text block: "Editing note" 14/600 / "Saved just now"
10.5 with `circle-check` 10 in okGreen; `Done` pill padding 9/16 radius 12 fill textPrimary
label 13/700) → LockedBanner (only when locked, see 12) → Title (25/700, multiline, placeholder
"Title") → MetaRow chips (`project chip` linked/unlinked, `Link task`, `Remind`; trailing lock
toggle) → 1dp hairline → Body (rich text: paragraph 14/1.65, checklist, bullets, inline linked-task
card, then "38 words · 1 min read" + "edited 2h ago") → spacer → Toolbar
(height 52, radius 16, fill surface, 6 buttons 36×36: bold, italic, list, checklist, image, link;
active button fill white 8%).
Behaviour:
- Autosave on change (debounce 600ms) + on pause; state text: "Saving…" → "Saved just now" →
  "Saved · locked" for encrypted notes. `x` on a dirty note asks Discard/Save draft. `Done` commits and returns.
- New note: title placeholder, empty body, project chip empty. Editing: prefilled.
- Checklist rows: 20×20 box radius 6; checked = filled textPrimary + `check` 12 dark,
  label 13.5 with strikethrough in `#7C7C88`. Tap toggles; long-press reorders.
- Toolbar acts on the selection/caret; keyboard-open state docks the toolbar directly above the IME.
- Word count = whitespace-split tokens; read time = ceil(words / 200) min.
- Linking a task inserts the inline task card at the caret (tap card → task; `x` unlinks).

### 07 — Note detail (read)
Composition: StatusBar → TopBar (`arrow-left` 36, spacer, heart 36, `ellipsis-vertical` 36,
`Edit` pill with `pencil` 13 + label 13/700) → Title 24/700 → chip row (project, linked task,
reminder, 11sp) → meta line "38 words · 1 min read · edited 2h ago" 11 `#5C5C66` → hairline →
reading body (15/1.75, text `#E2E2E9`, checklist 21×21 boxes, bullets, linked-task card) →
spacer → **ActionRail**: Favorite · Remind · Copy · Share.
Interactions: heart = favorite (snackbar with undo); `Edit` → 06; ⋮ → 10; rail items are
single-tap, non-destructive; long-press body → text selection with Android handles.
No delete in the rail (destructive work lives in the ⋮ sheet).

### 08 — Link task (bottom sheet)
Composition: scrim + sheet (docked; height = content) → handle → header "Link a task" + `x` →
subtitle "A note links to one task. Pick the task this standup block belongs to." →
search field (40, radius 12, fill surfaceRaised, "Search tasks in every project") →
chips `All 6` (active) `Today 2` `This week 4` `Overdue` → rows (radio) starting with
"No task · Keep this as a standalone note", then tasks with tile 26 + `circle-check` in project
color, title 12.5/600, meta "Project · due Nov 12" → ghost "+ Create a task from this note" →
footer: `Cancel` (fill surfaceRaised) + `Link task` (primary, fill textPrimary, label 13/700).
Behaviour: radio single-select; confirming links the note (writes `note.taskId`, task shows the note);
"No task" clears the link; `Link task` disabled until a row differs from current value.
Opening from the editor chip or from ⋮ replaces the inline card immediately on confirm.

### 09 — Project picker (bottom sheet)
Same shell. Header "Move to project" + `x`, subtitle "A note lives in one project. Move this one,
or keep it independent." No search field. Rows: tile 32 + `folder` in project color,
title 13/600, meta "30-day transformation · 3 notes"; first row "No project · Keep this note
independent" with `sparkles`; trailing radio; ghost "+ New project"; footer `Cancel` + `Move here`.
Behaviour: single-select; changes note project (and therefore colors/rail/filters);
move is immediate on confirm, snackbar "Moved to Mobile App · Undo".

### 10 — Note menu (⋮ → bottom sheet)
Composition: scrim + sheet → handle → header = note title 15/700 + "Manage this note" 10.5 →
`ORGANISE` rows: Move to project (trailing current project), Lock note (2-line, sub
"AES-256 · hides content in lists"), Duplicate, Details (trailing "38 words · 2h ago") →
`DANGER`: Delete note (red tile `#3A2027`, label heartActive, sub "Moves to trash · undo available")
→ full-width `Cancel` (46, radius 13, fill surfaceRaised).
Behaviour: every row is a management action; **no duplicates with the rail**.
Locked note: the Lock row becomes "Unlock note · requires fingerprint". Duplicate copies content
and metadata but never the encryption state (copy is plain unless explicitly locked).
Delete → soft delete to trash, snackbar with Undo (10s).

### 11 — Lock note (confirm sheet)
Composition: scrim + sheet → handle → header tile 40 radius 13 fill lockSurface + `lock` 18
lockPurple, title "Lock this note", sub "End-to-end encrypted on this device" →
three points with 13dp icons: `eye-off` "Hidden from lists, widgets and search",
`key` "Opens with fingerprint or device PIN", `cloud-off` "Stays on the device — never synced" →
toggle row (fill surfaceRaised, radius 12): "Hide preview in lists" + sub "Shows “Locked note”
instead of the first line", switch 42×24 (on: track `#7C5FD3`, thumb 18 white) →
footnote "AES-256-GCM · keys are held in the Android Keystore. If you forget your key, the note
cannot be recovered." → footer `Cancel` + primary `Lock note` with `lock` icon.
Behaviour: authenticating confirms with biometric/PIN; on success the note is re-encrypted,
removed from the search index, and its preview becomes "Locked note"; if biometrics are
unavailable, fall back to device credential. Aborting leaves the note untouched.

### 12 — Locked note (editor state)
Same as 06 plus: slim LockedBanner under the top bar ("Locked · hidden from search and previews" +
"Unlock"), lock toggle in the meta row is active (fill lockSurface), save state reads
"Saved · locked", and the list preview for the note is "Locked note".
Unlocking re-authenticates and returns the note to normal search/preview behaviour.

## 6. Navigation graph

```
01 Grid ⇄ 02 List            (view toggle, persisted per user)
01/02 ──tap note──▶ 07 Detail ──Edit──▶ 06 Editor
01/02 ──FAB──▶ 06 Editor (new) ──Done──▶ back
01/02 ──search──▶ 03 Results ⇄ 04 Start (empty query)
01/02 ──long-press──▶ 05 Multi-select ──action──▶ back with snackbar
07 ──⋮──▶ 10 Menu ──Lock──▶ 11 Confirm ──▶ 12 Locked editor
06/07 ──project chip / menu row──▶ 09 Project picker
06/07 ──task chip / menu row──▶ 08 Link task
```
Back behaviour: sheets dismiss on back; editor back = save + confirm if dirty; search back
returns to the previous list state (query cleared, scroll restored).

## 7. Data model (suggested)

```kotlin
data class Note(
  val id: String,
  val title: String,
  val body: RichText,             // blocks: paragraph | heading | checklistItem | bullet | taskRef
  val projectId: String?,         // null = independent
  val taskId: String?,            // null = standalone note
  val favorite: Boolean,
  val locked: Boolean,            // encrypted at rest
  val hidePreviewInLists: Boolean,
  val reminderAt: Instant?,
  val createdAt: Instant,
  val updatedAt: Instant,
  val deletedAt: Instant?,        // soft delete / trash
  val wordCount: Int,
  val colorTag: ColorTag?         // drives tinted card + rail
)
```
Derived: `preview = firstMeaningfulLine(body)` (strip markdown/blocks, never include project name),
`readTime = ceil(wordCount / 200)`, list subtitle `"$wordCount words · $readTime min read"`.
Filter counts shown in chips are computed over **non-deleted** notes only; the FAVORITES chip
count and the strip must match.

Search index fields: `title`, `bodyPlain`, `projectName`, `taskTitle`, `tags`.
A note with `locked = true` is excluded from the index until unlocked in the session.

## 8. Compose / Material 3 mapping

| Design | Compose |
| --- | --- |
| Screen frame 412×900 | `Scaffold` + `WindowInsets`; content in `LazyColumn`/`LazyVerticalStaggeredGrid` |
| TitleRow / top bars | `TopAppBar` (custom `title`/`actions` slots) or a plain `Row` for full control |
| SearchEntry | `Surface(onClick=…)` with `Row { Icon; Text; Spacer; Icon }` |
| FilterChip | `FilterChip` (custom colors) or `AssistChip` with trailing count |
| Masonry grid | `LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2))` |
| List rows | `LazyColumn` with stable keys |
| Bottom sheets | `ModalBottomSheet(onDismissRequest, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), dragHandle = { custom })` |
| Radio rows | `Row` + `RadioButton` (or custom ring) with `selectableGroup` |
| Action rail | `Surface` + `Row` of `Column(icon,label)` with `Modifier.clickable` |
| Toggle (hide preview) | `Switch` with custom track/thumb colors |
| Toolbar | `Row` of `IconToggleButton` inside a `Surface`, `Modifier.imePadding()` |
| Editor body | Compose `TextField`/`BasicTextField` with block model, or a rich-text lib |
| Scanner/lock | `BiometricPrompt` (BIOMETRIC_STRONG | DEVICE_CREDENTIAL) |

## 9. Build order & acceptance

1. Tokens + `Surface`/chip/icon-button primitives.
2. 01/02 home (grid + list) with real data, sort, filters, view toggle.
3. 07 detail + 06 editor with autosave.
4. 08/09 pickers (one sheet component, two data sources).
5. 10 menu + 11/12 lock flow.
6. 05 selection, then 03/04 search.

Acceptance checks per screen:
- No text is clipped; long titles ellipsize at 2 lines (cards) / 1 line (rows).
- Every chip/row/button has ≥44dp touch height and a pressed state.
- Filters combine correctly; counts equal the number of cards shown.
- Contrast: body text ≥4.5:1 on its surface; timestamps ≥3:1.
- Sheets are reachable one-handed; nothing destructive is a single accidental tap.
- Rotation/dark-light: the design is dark-only for now (see open questions).

## 10. Open questions for the implementer

1. Manual `Done` vs pure autosave — keep both (autosave + explicit Done) or drop Done?
2. Are hearts and "pinned to top" the same concept in the data model? This design assumes
   **favorite only** (no pin order). If you need pinned-to-top, add `pinnedAt` and a pinned section.
3. Encrypted notes: do they sync at all, or device-only (design copy says device-only)?
   Needs a product decision before implementation.
4. Reminder picker screen not designed (only the state chip + menu row exist).
5. Light theme: not designed; tokens are structured so a light palette can be swapped.
6. Multi-language: all labels are short; German/Russian will overflow chips — plan for
   horizontal scroll on the chips row.
