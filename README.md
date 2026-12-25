# Credyat

"Debts" in Moroccan Arabic. The code and data folders still use the original name, `debts`: renaming the Android
app id or the folders would cut existing installs off from their data and Google sign-in.

Personal debt and loan tracker for Android and Linux, built with Compose Multiplatform.

- `shared/`: UI and logic used by both apps
  - `data/`: the ledger, its storage and Drive sync (`DebtsRepository`)
  - `presentation/`: `DebtsViewModel`, the state each screen draws (`UiState`) and what it can ask for (`Actions`)
  - `ui/`: draws that state and calls those actions, nothing else
- `androidApp/`: Android entry point
- `desktopApp/`: Linux entry point

## Commands

```sh
./gradlew :desktopApp:run              # run on Linux
./gradlew :androidApp:installDebug     # install on a connected phone
./gradlew :desktopApp:packageDeb       # build a .deb package
./gradlew spotlessApply                # format the code (ktfmt, Kotlin style)
./gradlew spotlessCheck                # fail if anything is not formatted
```

Needs JDK 21 and the Android SDK 37.2 platform. `local.properties` must contain `sdk.dir`.

## Data and sync

Everything is saved on the device first (`~/.local/share/debts` on Linux). With Google Drive connected, each
device writes its own file to the app's private Drive folder and merges the others in. The newest edit of a
person, record or charge wins. The app cannot see any other files in your Drive.

It syncs when opened, a couple of seconds after a change, and every five minutes while open.

## Google Drive setup (once)

In https://console.cloud.google.com, using one project for both apps:

1. Create a project and enable the **Google Drive API**.
2. Set up the OAuth consent screen: audience **External**, and add the scope `.../auth/drive.appdata`.
3. Publish the app (**In production**). In testing mode Google signs you out every 7 days.
4. Create an OAuth client of type **Desktop app**, download its JSON and save it as
   `~/.config/debts/google-oauth.json`.
5. Create an OAuth client of type **Android** with package name `app.debts` and the SHA-1 of the key the
   app is signed with. For debug builds:

   ```sh
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
   ```

Then choose Settings > Connect Drive on each device, with the same Google account.

## Tests

`./gradlew :shared:desktopTest` runs the tests and draws every screen into `shared/build/screens`.
