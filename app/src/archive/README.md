# Archived AliveTasks source snapshot

This folder is a point-in-time copy of the source tree before the Day Thread redesign work.

## Contents
- `main/` — Android application source and resources
- `test/` — JVM test source

## Restore or compare
The Android build uses `app/src/main` and `app/src/test`. To restore this snapshot, first back up the current live directories, then copy the contents of `archive/main` to `app/src/main` and `archive/test` to `app/src/test`. Keep `archive/` intact so this snapshot remains available. Restart Android Studio or sync Gradle after restoring.

The archive is intentionally not part of the active Android source sets.
