# AliveTasks architecture

## Current architecture

AliveTasks is a single Android application module built with Kotlin, Jetpack Compose, Room, Hilt, and DataStore. The dependency direction is intended to be:

```text
Compose feature UI -> ViewModel/state holder -> domain rules/use cases -> repository -> Room/Android integrations
```

Room is the local source of truth. Repositories expose `Flow` for observed state and suspend functions for writes. Compose screens render state and send user actions upward. The `ui` package is mostly grouped by feature already, while `data` is grouped by persistence concern.

## Findings from the review

- `MainViewModel.kt` coordinates tasks, projects, notes, habits, settings, backup, and navigation. That makes unrelated features change together and makes screen state harder to reason about.
- `AppRepository.kt` combines several entity areas and still owns reminder workflows. Its name and size hide which feature owns each operation.
- MainActivity enters AppHost, which owns the shared shell, route stack, and external entry points. The destination dispatch uses ThreadDestination. Existing route names are kept for the saved stack and legacy callers.
- Task loading, retry/error state, and derived task feeds now live in `ui.tasks.TaskFeedStateHolder`; it depends on the narrow `TaskFeedRepository` read contract.
- Notes, projects, and habits now have their own feature feed state holders, and `MainViewModel` composes those public state flows instead of implementing each feature feed itself.
- Task date classification, persisted-filter matching, and grouping now live in pure `domain.task.TaskCollections` functions. The feature state holder and `MainViewModel` use these shared rules.
- Sample workspace creation and cleanup now live in the focused `SampleWorkspaceRepository`. `WidgetDataNotifier` centralizes task and note widget refresh side effects used by both repositories.
- Project CRUD, milestone synchronization, attachments, and project feeds now live in `ProjectRepository`; task workflows call its milestone sync boundary when task completion or project assignment changes.
- Note CRUD, reminders, encrypted/pinned state, and note widget refresh now live in `NoteRepository`; task note-link updates remain part of the task transaction path.
- Library collection routing now uses `LibraryCollectionKind` instead of repeating route-name strings across list renderers and controls.
- Priority labels and ordering remain domain data; light and dark priority colors now live in `ui.theme.TaskPriorityColors` so model code no longer owns presentation colors.
- Added a root `.editorconfig` for consistent UTF-8, whitespace, line endings, and Kotlin/XML indentation.
- Home, Tasks, Projects, and Notes own their page rendering. Home derives its day content inside the Home feature. The three collection pages share list controls and selection UI, and each page supplies its own filtering, grouping, and available actions.
- Habit persistence and completion updates live in HabitRepository. HabitFeedStateHolder owns habit screen actions. The app view model delegates to it for existing callers.
- `ui/common` has accumulated broad components. New shared components should be added only when two or more features need the same behavior and visual contract. Feature-specific controls stay beside their feature.

## Rules for new code

1. **Organize by feature, then by responsibility.** Put a feature's screen, state holder, and feature-specific components together. Keep `common` for genuinely cross-feature UI, `domain` for Android-free rules, and `data` for persistence and platform integrations.
2. **Keep UI declarative.** A composable receives immutable state and callbacks. It does not query DAOs, perform persistence, or own business rules. Screen state holders expose observable UI state and accept user intents.
3. **Keep one source of truth.** Room owns persisted task, note, project, and habit data. Derived collections are computed from that stream by domain rules or database queries, not copied into separate mutable UI stores.
4. **Keep domain rules pure.** Date grouping, task status rules, and other reusable decisions belong in small domain functions/use cases with no Compose or Android dependencies.
5. **Keep repositories cohesive.** Split the current broad repository by entity/use case as work touches it: task, project, note, and habit repositories. Put reminder and widget effects behind focused collaborators instead of calling them from unrelated CRUD code.
6. **Share behavior, not entire screens.** Reuse stable controls and row primitives with explicit state/callback parameters. Keep screen composition and feature flows local. Avoid stringly typed feature selection where a sealed type or enum communicates the available choices.
7. **Prefer small files with one reason to change.** Extract a cohesive component, state model, or mapper when a file starts mixing responsibilities; do not split only by line count.
8. **Preserve public behavior during migrations.** Refactor one feature slice at a time. Do not move database entities or change Room schema as part of presentation-only cleanup.

## Incremental target layout

```text
com.example.alivetasks/
  app/                 # application setup, activity, top-level navigation
  core/
    design/            # theme, tokens, reusable primitives
    platform/          # reminder/widget adapters and platform helpers
  domain/
    task/              # task rules and use cases
    note/
    project/
    habit/
  data/
    local/             # Room database, entities, DAOs
    repository/        # cohesive repository implementations
  feature/
    home/              # screen, state holder, planning components
    tasks/             # task collection screen, state, reusable task row
    notes/
    projects/
    habits/
    settings/
    vault/
```

This is a package-level target first. Gradle modules should be introduced only when feature boundaries are stable and compile-time isolation or build performance justifies the extra configuration. The current `ui` packages can migrate gradually without a risky whole-project move.

## Suggested migration order

1. Extract and consolidate pure task rules and task feed state (implemented in `TaskCollections` and `TaskFeedStateHolder`).
2. Continue reducing `MainViewModel` by moving task actions, note, project, and settings state into feature state holders while preserving existing call behavior during transition.
3. Separate task reminder workflows from the remaining task and shared-trash operations in AppRepository when changing those workflows.
4. Continue breaking down the app host and other large Compose files where cohesive responsibilities can move into a feature. Keep genuinely reusable controls in shared packages.
5. Add package/module dependency checks and tests as each boundary becomes stable.

## Reference guidance

- Android's [architecture recommendations](https://developer.android.com/topic/architecture/recommendations) call for repositories as data-layer entry points, observable state with Flow/coroutines, unidirectional UI state, and an optional domain layer when logic is complex or reused.
- The [Android architecture guide](https://developer.android.com/topic/architecture) describes UI and data as core layers, with an optional domain layer between them.
- Martin Fowler's [presentation-domain-data layering](https://martinfowler.com/bliki/PresentationDomainDataLayering.html) supports keeping UI rendering, business rules, and data access independently changeable.

AliveTasks uses these principles with feature-oriented packages because a single flat `ui`/`services`/`utils` split would still make feature changes span unrelated code.
