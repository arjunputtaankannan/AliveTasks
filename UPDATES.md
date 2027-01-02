# Publishing AliveTasks updates

**Settings → App updates → Check for updates** shows the installed version and checks the source selected at build time. The user chooses whether to open the store or release page. The app does not install APKs or check in the background.

| Distribution | Build type | Update source |
| --- | --- | --- |
| Google Play | `release` | Google Play for this device and account |
| Public APK | `github` | Latest stable GitHub release |
| Local testing | `debug`, `staging` | GitHub metadata only for testing |

## Before publishing

1. In `app/build.gradle.kts`, increase `versionCode` for each new build and set the visible `versionName`. Use the same code for the same release across channels. For example, move from code `1` and name `1.0` to code `2` and name `1.1`.
2. Configure the existing local `app/release-signing.properties` with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Use the required signing credentials for each channel. Keep the keys and this file out of source control.
3. Both published builds use `com.application.alivetasks`. Android requires compatible signing certificates for in-place updates. A Play upload key can differ from the key that signs installed APKs. To support switching between stores, plan [Play App Signing](https://developer.android.com/studio/publish/app-signing) before the first release. Supply your own app signing key to Play and sign the GitHub APK with that same app signing key. Use a separate upload key for Play if configured. Never publish a debug or staging APK.

## GitHub Releases

From the repository root in PowerShell, run

```powershell
.\gradlew.bat :app:githubReleaseApk
```

Attach the generated `app/build/outputs/github/AliveTasks-<versionCode>.apk` to a **public, stable** GitHub release in [arjunputtaankannan/AliveTasks](https://github.com/arjunputtaankannan/AliveTasks/releases). Keep the generated filename, for example `AliveTasks-2.apk`. Mark the release as latest. A Git push, tag, source archive or prerelease alone won't produce an update prompt.

The app requests [GitHub's latest release](https://docs.github.com/en/rest/releases/releases#get-the-latest-release) without credentials. It checks uploaded APK filenames against the installed version code. A missing or private release cannot be checked publicly. Forks should update `REPOSITORY` in `app/src/main/java/com/example/alivetasks/data/updates/AppUpdates.kt`.

To test, install a signed GitHub build with a lower code, publish the higher build, then check from Settings. Open GitHub, install the new APK and check again. It should now report that the app is current.

## Google Play

From the repository root, run

```powershell
.\gradlew.bat :app:bundleRelease
```

Upload the signed `app/build/outputs/bundle/release/app-release.aab` to Play Console. Start with an internal testing track. Install the older version through Google Play with an enrolled account, then make the higher code available to that account. Check from Settings after Play processes the release.

The [Play update API](https://developer.android.com/guide/playcore/in-app-updates/kotlin-java) checks availability for that installation. When an update is available, **Open Google Play** opens its listing. Play handles delivery and installation. See [testing Play updates](https://developer.android.com/guide/playcore/in-app-updates/test) for the account, signing and version requirements.
