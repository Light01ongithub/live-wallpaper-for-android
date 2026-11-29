# Stillwater · Live Wallpaper for Android

Turn a photo or illustration into a quiet, continuously moving Android wallpaper. Stillwater analyzes the image on your phone, protects recognized subjects and adds small movements to suitable background regions. The app runs offline and requests no network or media-library permission.

[Download an Android prerelease](https://github.com/Light01ongithub/live-wallpaper-for-android/releases)

<img src="docs/images/collection.png" alt="Stillwater collection on Android" width="235"> <img src="docs/images/editor.png" alt="Stillwater scene editor with the Alpine lake illustration" width="235">

## Make a wallpaper

1. Open **Import an image** and choose a picture from the Android document picker. Tap **Alpine lake** to try the included original illustration.
2. Stillwater saves an editable scene. Compare the original, adjust the finish or framing and choose which effects to keep.
3. Open **Full-screen preview**. Tap **Apply wallpaper** in the editor and choose a destination in the Android system picker. Available home and lock screen combinations depend on the device.
4. Reopen a scene in **Your collection** to edit its settings. Edits save automatically.

Android 9 or newer and live wallpaper support are required. JPEG, PNG, WebP and other formats supported by the device image decoder work. The original file stays in its existing location. The app stores optimized working copies privately. Clearing application data deletes the collection.

## Build

Use JDK 17, Android SDK platform 35 and Build Tools 35.0.0. From the checkout run:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew connectedDebugAndroidTest
```

The second command requires an attached Android device or emulator. The development APK is under `app/build/outputs/apk/debug/`.

See [architecture](ARCHITECTURE.md), [requirements](REQUIREMENTS.md), [test coverage](TESTING.md), [release signing](RELEASE.md) and [roadmap](ROADMAP.md).
