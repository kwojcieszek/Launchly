# Launchly

Launchly replaces the Android home screen with a simple grid of selected apps. On a senior's phone, you can set up large tiles for contacts and photos and pin shortcuts for calls and text messages to the bottom bar. On a tablet or terminal, you can show only the tools needed for work.

**Android 9 or later** · **Version 1.1.1** · Works offline · [MIT License](LICENSE)

| Easy view | Layout editing | Dark theme |
| :---: | :---: | :---: |
| [![Large tiles and a bottom bar with phone and SMS](src/docs/screenshots/home.png)](src/docs/screenshots/home.png) | [![Moving icons between the grid and the bottom bar](src/docs/screenshots/edit.png)](src/docs/screenshots/edit.png) | [![Home screen with a dark background and light labels](src/docs/screenshots/dark.png)](src/docs/screenshots/dark.png) |

<details>
<summary>See the home screen in landscape</summary>

![Four tiles in a single row and a wide bottom bar](src/docs/screenshots/landscape.png)

</details>

## Getting started

1. [Build and install the debug version of the app](#build-and-install), then open Launchly. The default **Easy view** template, designed for seniors, picks from the apps available on the device.
2. Hold the sliders icon in the top right corner. Set a PIN (4–12 digits) or choose **Continue without a PIN**. Without a PIN, anyone using the device can change the settings.
3. Go to **Apps → All** and choose which icons appear on the home screen or the bottom bar. The **Selected** tab shows only the apps from these two places.
4. Choose **System settings → Choose default home → Launchly**. From now on, the HOME button or gesture opens Launchly.

To change the order, tap **Unlock** in the top left corner and enter the PIN if one is set. Hold an icon and drag it to a new place, or tap it to choose a position from a list. Changes are saved automatically. Tap **Done** to finish editing.

## Admin panel

| Settings | Selected apps | Appearance preview |
| :---: | :---: | :---: |
| [![Admin panel with the list of settings](src/docs/screenshots/settings.png)](src/docs/screenshots/settings.png) | [![Selected tab with four apps in the grid and two on the bar](src/docs/screenshots/selected.png)](src/docs/screenshots/selected.png) | [![Tile preview and sliders for icon size, spacing and text size](src/docs/screenshots/appearance.png)](src/docs/screenshots/appearance.png) |

*Screenshots were taken on an Android 16 emulator. The admin panel is shown in a demo build because the standard app protects it from screen capture.*

- **Layout and appearance** — choose the Easy view, Classic or Compact template. Adjust the number of columns, icon size, labels, wallpaper and clock.
- **Language** — by default, Launchly follows the Android language preferences. You can also choose Polish, English, German or Ukrainian.
- **Autostart** — set the order and delays for launching apps after the device restarts. If Android restricts background starts, Launchly waits until you return to the home screen.
- **Import and export** — save the [configuration to a JSON file](src/CONFIGURATION.md) to recreate the layout on another device.

> **Kiosk mode** requires a managed device with Launchly as Device Owner and a PIN set. In standard mode, hiding an icon does not block access to the app through other Android features. See the [deployment guide](src/DEPLOYMENT.md).

## Build and install

Open the [`src`](src) directory in Android Studio. You need JDK 17 or later to run the included Gradle Wrapper. Install Android SDK Platform 36, Build Tools 36.0.0 and Platform Tools. Set the SDK location in `ANDROID_HOME` or `src/local.properties`.

From the repository root, build the APK, run the tests and check the code with Android Lint.

**Windows (PowerShell)**

```powershell
Set-Location src
.\gradlew.bat assembleDebug test lintDebug
```

**Linux and macOS**

```sh
cd src
./gradlew assembleDebug test lintDebug
```

Connect a device with USB debugging enabled or start an emulator. Install the app by running this command from the `src` directory.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The release variant requires a signed APK. The [technical guide](src/README.md) covers the Gradle configuration, build variants and report locations.

## Documentation

- [Installation, kiosk mode and on-device testing](src/DEPLOYMENT.md)
- [JSON configuration format and sample settings](src/CONFIGURATION.md)
- [App architecture and lifecycle](src/ARCHITECTURE.md)
- [Changelog](src/CHANGELOG.md)
