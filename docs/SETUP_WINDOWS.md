# Run PhishGuard on Windows 11 (VS Code)

## Where the UI code is

```
composeApp\src\commonMain\kotlin\com\phishguard\ui\
├── App.kt          puts the 4 screens + bottom bar together
├── theme\          colours, text sizes, spacing
├── strings\        every word on screen
├── model\          the protection unit cards, log filters
├── navigation\     bottom tabs, Android back gesture
├── components\     small building blocks, one folder per screen
│   ├── common  topbar  bottombar  home  shield  logs  settings  verdict
└── screens\        home\  logs\  shield\  settings\
```

The same UI code is used by the Android APK **and** the Windows preview window.

## 1. Install (one time)

Open **PowerShell** and run:

```powershell
# Java 17 (needed by Gradle / Kotlin)
winget install --id EclipseAdoptium.Temurin.17.JDK -e
# Git
winget install --id Git.Git -e
```

Android SDK (needed only for building the APK):

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
New-Item -ItemType Directory -Force "$sdk\cmdline-tools" | Out-Null
Invoke-WebRequest https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip -OutFile "$env:TEMP\clt.zip"
Expand-Archive "$env:TEMP\clt.zip" "$sdk\cmdline-tools" -Force
Rename-Item "$sdk\cmdline-tools\cmdline-tools" latest
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" --licenses
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" "platform-tools" "platforms;android-36" "build-tools;36.0.0"
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")
```

VS Code extensions (for code colours and the Gradle panel):

```powershell
code --install-extension fwcd.kotlin
code --install-extension vscjava.vscode-gradle
```

Languages used: **Kotlin** (all app code), Gradle Kotlin scripts (`*.gradle.kts`).
Libraries (Compose, Material 3 …) download automatically the first time you build.

> Already done on this PC (10 Dec 2026): Java 17, Android SDK 36, both VS Code extensions.

## 2. Get the latest code

In the VS Code terminal (**Terminal → New Terminal**), inside this folder:

```powershell
git pull
```

## 3. See the UI on Windows in a phone-sized window

```powershell
.\gradlew.bat :composeApp:run
```

A 412 × 915 dp window opens (a normal Android phone size), loaded with demo scams.
If your screen is shorter, the window shrinks in height to fit. Click the tabs, the
switches, a log entry, or try **Shield → Quick Scan**. Close the window to stop.

First run downloads libraries and takes a few minutes; later runs take ~20 seconds.

## 4. Check every screen as an image (UI test)

```powershell
.\gradlew.bat :composeApp:desktopTest
```

Renders Home, Logs, Shield and Settings at phone size into
`composeApp\build\screenshots\*.png` and runs the 17 detection tests.

## 5. Build the APK and put it on your phone

```powershell
.\gradlew.bat :composeApp:assembleDebug
```

APK: `composeApp\build\outputs\apk\debug\composeApp-debug.apk`. Copy it to the phone
(USB, Drive or WhatsApp to yourself), tap it, allow "Install unknown apps".

## 6. (Optional) A real Android emulator on Windows

About 3 GB download. Only needed if you want to test the real APK without a phone.

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" "emulator" "system-images;android-36;google_apis;x86_64"
& "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n Pixel8 -k "system-images;android-36;google_apis;x86_64" -d pixel_8
& "$sdk\emulator\emulator.exe" -avd Pixel8          # leave this window open
# in a second terminal:
& "$sdk\platform-tools\adb.exe" install -r composeApp\build\outputs\apk\debug\composeApp-debug.apk
```

## 7. Turn protection on (on the phone)

Open PhishGuard → **Settings**, then under *Phone permissions*:

1. **Call Screening Role → Allow** → choose PhishGuard as your *Caller ID & spam app*.
2. **Read SMS → Allow** → allow SMS, contacts, phone and notifications.
3. **Notification Access → Allow** → switch on PhishGuard (for email and chat links).

> **Android 13+ note:** because the APK is not from the Play Store, Android may grey out
> step 2 or 3 as a "restricted setting". Fix: *Settings → Apps → PhishGuard → ⋮ (top
> right) → Allow restricted settings*, then try again.

To try it without real scams: **Settings → Load Demo Data**, or **Shield → Quick Scan**.
