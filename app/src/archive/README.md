# Archived AliveTasks source snapshot

This folder is a point-in-time copy of the source tree before the Day Thread redesign work.

## Contents
- `main/` — Android application source and resources
- `test/` — JVM test source

## Restore or compare
The Android build uses `app/src/main` and `app/src/test`. To restore this snapshot, first back up the current live directories, then copy the contents of `archive/main` to `app/src/main` and `archive/test` to `app/src/test`. Keep `archive/` intact so this snapshot remains available. Restart Android Studio or sync Gradle after restoring.

The archive is intentionally not part of the active Android source sets.

## Legacy UI pages moved out of the active app
`legacy-ui/com/example/alivetasks/ui/` contains the older page and shared-widget source files moved out of `app/src/main/java` during the redesign. The active build reads only `app/src/main/java`; the archive folder is not compiled. To refer to or selectively restore an old page, copy the needed files back under `app/src/main/java/com/example/alivetasks/ui/` with their original package paths, then sync and build. The new Day Thread does not depend on these archived pages.
