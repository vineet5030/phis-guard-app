# Setup on Windows 11

You write code in **VS Code**, but building an Android app needs Android's own tools.
The simplest way to get all of them at once is **Android Studio** (free, from Google).
It brings Java, the Android SDK, Gradle support and a phone emulator.

## 1. Install (one time, about 15 minutes)

1. Download **Android Studio** from https://developer.android.com/studio and install it
   with the default options.
2. Open it once. The setup wizard downloads the Android SDK. Choose **Standard**.
3. (Optional, for VS Code) install the **Kotlin** extension by fwcd for code colours.

Your PC (16 GB RAM, 300 GB free) is fine for this.

## 2. Open the project

1. Android Studio → **Open** → choose the folder `Downloads\ANTI SPAM PREVENTION APP`.
2. Wait for "Gradle sync" to finish (first time downloads libraries, about 5–10 minutes).
   - If it asks to *upgrade the Android Gradle Plugin*, click **Don't ask again** for now.
3. Create the command-line helper once: open the **Gradle** panel (elephant icon on the
   right) → `PhishGuard` → `Tasks` → `build setup` → double-click **wrapper**.
   This adds `gradlew.bat`, so the commands below also work from the VS Code terminal.

## 3. See the UI on Windows 11

In the Android Studio terminal (or VS Code terminal in this folder):

```powershell
.\gradlew.bat :composeApp:run
```

A phone-sized window opens with demo data loaded.

## 4. Build the APK and put it on your phone

```powershell
.\gradlew.bat :composeApp:assembleDebug
```

The APK is at `composeApp\build\outputs\apk\debug\composeApp-debug.apk`.

**Easiest way to install:** copy that file to your phone (USB, Google Drive or WhatsApp
to yourself), tap it, and allow "Install unknown apps" when asked.

**Or with a USB cable:** on the phone, enable *Developer options → USB debugging*
(tap *Build number* 7 times in *Settings → About phone*), connect it, then press the green
▶ Run button in Android Studio with your phone selected.

## 5. Turn protection on (on the phone)

Open PhishGuard → **Settings** tab:

1. **Call screening → Allow** → choose PhishGuard as your *Caller ID & spam app*.
2. **Read SMS → Allow** → allow SMS, contacts, phone and notifications.
3. **Notification access → Allow** → switch on PhishGuard (for email and chat links).

> **Android 13+ note:** because the APK is not from the Play Store, Android may grey out
> step 2 or 3 as a "restricted setting". Fix: *Settings → Apps → PhishGuard → ⋮ (top
> right) → Allow restricted settings*, then try again.

To try it without real scams: **Settings → Load demo data**, or use the **Check** tab.

## 6. Run the tests (checks detection and the 5 ms speed)

```powershell
.\gradlew.bat :composeApp:desktopTest
```
