# Reflex Keyboard

An offline Android input method for text, code and terminal apps. The five-row English (US) layout and gesture engine come from Reflex Code Keys and LocalTerm. Android 8.0 (API 26) or later and a current Android System WebView are required.

## Try it

Install the APK, open **Reflex Keyboard**, tap **Enable Reflex Keyboard** and enable it in Android settings. Return to the app, tap **Choose keyboard**, select Reflex Keyboard and use the sample field. Android displays its standard third-party keyboard warning. Keep another keyboard enabled while testing.

With an authorized USB debugging device, install a local debug build using the following commands.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.reflex.keyboard/.SetupActivity
```

Debug builds signed with different keys require uninstalling the previous build, which clears preferences. Use a stable private signing key for distribution.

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

Tap **Aa Text** to select **Terminal** for the current input session. This sends terminal sequences including Ctrl+C, escape-prefixed Alt combinations and cursor keys. Only use it with apps that accept those sequences. Some terminal apps handle Android key events better in Text mode. Changing fields or reopening the keyboard resets the mode.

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

## Architecture and privacy

- Java implements the Android InputMethodService and setup activity. React and TypeScript manage the active session, toolbar and preferences. A TypeScript pointer controller owns the key grid, multi-touch gestures, previews and repeat timers.
- The APK requests no Internet permission. WebView serves only the packaged HTML, CSS and JavaScript on a reserved origin. File and content URL access are disabled. If the renderer fails, native controls offer retry and keyboard switching.
- A dedicated WebMessagePort transports commands. The service validates session IDs and dispatches through InputConnection. The web UI receives editor flags and an Enter label. It never receives surrounding text or clipboard contents. Paste delegates to the editor.
- The app persists only keyboard preferences. Adaptive taps use transient key history. Password and no-personalized-learning fields disable adaptive taps, previews and terminal mode. Privacy detection depends on the flags supplied by the host app.
