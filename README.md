<p align="center">
  <img src="store/feature.png" width="900" alt="Reflex Keyboard — slide for symbols, move the cursor with Space">
</p>

<h1 align="center">Reflex Keyboard</h1>

<p align="center">
  <a href="https://github.com/monotykamary/reflex-keyboard/releases/latest/download/reflex-keyboard.apk"><strong>Download APK</strong></a> ·
  <a href="#gestures">Gesture guide</a> ·
  <a href="store/privacy.md">Privacy</a> ·
  <a href="https://github.com/monotykamary/reflex">Reflex</a>
</p>

<p align="center">
  <a href="https://github.com/monotykamary/reflex-keyboard/actions/workflows/android.yml"><img alt="Android CI" src="https://github.com/monotykamary/reflex-keyboard/actions/workflows/android.yml/badge.svg?branch=main"></a>
  <a href="https://github.com/monotykamary/reflex-keyboard/releases"><img alt="Latest release" src="https://img.shields.io/github/v/release/monotykamary/reflex-keyboard?color=416deb"></a>
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8%2B-32be86">
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/license-MIT-64748b"></a>
</p>

Write `git switch -c fix/ime`, edit a message, or send Ctrl+C to a terminal. Numbers stay visible, punctuation lives on the corners, and Space doubles as a four-way cursor pad.

This is the standalone Android port of **Code Keys** from [Reflex](https://github.com/monotykamary/reflex) and [LocalTerm](https://github.com/monotykamary/localterm). It runs offline with an English (US) layout on Android 8.0 or newer and a current Android System WebView.

## Get started

1. Download the signed [APK](https://github.com/monotykamary/reflex-keyboard/releases/latest/download/reflex-keyboard.apk) from [GitHub Releases](https://github.com/monotykamary/reflex-keyboard/releases). The AAB is for Play distribution.
2. Open **Reflex Keyboard** and tap **Enable Reflex Keyboard**. Enable it in Android settings. Android shows its standard warning for third-party keyboards.
3. Return to the app, tap **Choose keyboard**, and pick Reflex Keyboard. Try the sample field. Slide Ctrl down-left to switch back.

<p align="center">
  <img src="store/phone/1-typing.png" width="30%" alt="Typing a git command in the Android sample field">
  <img src="store/phone/2-settings.png" width="30%" alt="Changing settings while typing">
  <img src="store/phone/3-preferences.png" width="30%" alt="Android settings for timing and feedback">
</p>

## Make it yours

Open **Keyboard settings** in the app or Android's input method settings. While typing, slide **Alt down-left** toward the gear for settings, Paste and Terminal mode.

| Appearance | Touch and feedback | Privacy |
| --- | --- | --- |
| Auto, dark or light | Slide sensitivity and Shift lock delay | Always private mode |
| Three keyboard heights | Hold repeat, delay and interval | Optional Paste shortcut |
| Animations and key previews | Adaptive targets, sound and haptics | Automatic private fields |

Use **Restore defaults** on the Android settings screen to reset all preferences.

<p align="center"><img src="store/compact.png" width="360" alt="Compact light layout"></p>
<p align="center"><img src="store/landscape.png" width="780" alt="Landscape layout"></p>

## Gestures

| Gesture | Result |
| --- | --- |
| Tap a key, or slide toward a corner legend and release | Center character or alternate symbol |
| Slide Q or A up-left | Escape or Tab |
| Tap Shift, or hold Shift | One uppercase character or Caps Lock |
| Hold Shift, Ctrl or Alt and tap a second key | Chord |
| Tap Ctrl, Alt, Fn or Cmd once, twice or three times | One-shot, locked or off |
| Slide Ctrl or Alt up-right | Fn or Cmd |
| Slide Space left, right, up or down | Move the cursor |
| Fn + slide Space | Home, End, Page Up or Page Down |
| Fn + Backspace | Forward delete |
| Slide Ctrl or Alt down-left | Keyboard picker or settings |
| Slide Enter down-right | Hide keyboard |

**Text** uses Android editor actions including Search, Next and Send. Ctrl or Cmd with A/X/C/V/Z invokes select all, cut, copy, paste or undo. Add Shift to Z for redo. The host editor determines which actions it supports.

Slide **Alt down-left** and toggle **Terminal mode** for the current input session. This sends terminal sequences including Ctrl+C, escape-prefixed Alt combinations and cursor keys. Only use it with apps that accept those sequences. Some terminal apps handle Android key events better in Text mode. Changing fields or reopening the keyboard resets the mode.

Settings include height, theme, key previews, adaptive tap targets, hold repeat and haptics. The globe opens Android's input picker in place of the Reflex image upload gesture. There is no dependency on a Reflex server, no word autocorrection and no language dictionary service.

## Build and verify

Use JDK 17 or 21, Android SDK Platform 36, Build Tools 35.0.0, Bun 1.4.4 and Node 24.14.0. Set ANDROID_HOME and put Bun and Node on PATH.

```sh
bun install --frozen-lockfile
bun run check
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
CHROME_PATH=/path/to/chromium bun run smoke
```

Gradle builds the local web assets before packaging. To run the Chromium tests separately, run `bun run build` first. The tests emulate touch input and the native message port. Robolectric tests the Android service, asset policy and editor adapter. The gdp-wired proof checks the modifier transitions against the generated table. Regenerate it after policy changes with `node laws/modifiers.ts --write`.

Before a release, test cold start, fast two-thumb typing, app switching during repeat, rotation, password fields, selection deletion, multiline Enter, Search, keyboard switching and terminal input on a device. Verify offline operation and TalkBack behavior.

Install your own debug build on an authorized device with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Android requires matching signatures for updates. Note your preferences before uninstalling a differently signed build.

<details>
<summary><strong>Release pipeline</strong></summary>

Code changes on pull requests and main are checked for TypeScript, unit tests, React Doctor, gdp-wired laws, Chromium gestures, Gradle builds and Android lint. A Pixel emulator enables the IME and checks that a real key tap reaches an EditText.

For a release, bump the package and Android version names together, increment the Android version code, and push the matching `vX.Y.Z` tag. The protected `release` environment supplies `ANDROID_KEYSTORE` (base64 PKCS12 with alias `reflex`) and `ANDROID_PASSWORD`. Only the signing job receives those secrets. It verifies both packages and publishes the universal APK, Play bundle and SHA-256 checksums.

</details>

## Architecture and privacy

- Java implements the Android InputMethodService and setup activity. React and TypeScript manage the active session and preferences. A TypeScript pointer controller owns the key grid, multi-touch gestures, previews and repeat timers.
- The APK requests no Internet permission. WebView serves only the packaged HTML, CSS and JavaScript on a reserved origin. File and content URL access are disabled. If the renderer fails, native controls offer retry and keyboard switching.
- A dedicated WebMessagePort transports commands. The service validates session IDs and dispatches through InputConnection. The web UI receives editor flags and an Enter label. It never receives surrounding text or clipboard contents. Paste delegates to the editor.
- The app persists only keyboard preferences. Adaptive taps use transient key history. Password and no-personalized-learning fields disable adaptive taps, previews, sounds and terminal mode. Privacy detection depends on the flags supplied by the host app.
