# Validation

Run the following with JDK 17, SDK platform 35 and Build Tools 35.0.0.

- `./gradlew testDebugUnitTest` checks material candidates, stationary vertices and continuous bounded displacement at time offsets up to two million seconds.
- `./gradlew lintDebug assembleDebug assembleRelease` checks Android API use, manifest integration and packaging.
- `./gradlew connectedDebugAndroidTest` exercises the native runtime on a reference segmentation image, imports the included illustration, reloads preferences, draws a comparison frame and checks the failed import path.
- `python3 scripts/verify-apk.py unsigned.apk signed.apk` compares the entire APK payload. Verify the APK signature separately with apksigner.

## Device qualification

Import a rotated photograph, transparent PNG, tall illustration and large panorama through Documents. Compare the source image after import. Test portrait and landscape framing, effect switches, editing an active wallpaper, picker cancellation, relaunch after process death, screen off/on, low power and sustained battery use. Check home/lock picker behavior on multiple OEM launchers. These checks require recording actual device and OS results before declaring a stable release.

## 0.1.0-alpha.1 verification record

The Android 9 x86_64 software emulator passed all three instrumented tests. The host passed three JVM tests and Android lint completed with warnings. A separate host LiteRT inference reproduced the upstream reference class mask pixel-for-pixel. A multi-animal photo outside that reference set produced an incorrect class prediction, illustrating the model’s accuracy limits.

The signed release APK installed on the emulator. From the app, the system document picker imported a JPEG from Downloads. The scene opened in full-screen preview and the system live wallpaper picker applied it to the home screen. Android reported LivingWallpaper as the bound component. Two home-screen captures three seconds apart differed within the image area. The editor survived an orientation change, the collection reopened, and Android reported the service hidden behind the foreground activity.

A clean offline rebuild matched all 13 uncompressed entries in the signed APK. Build Tools verified APK Signature Scheme v3 and 16 KB ZIP alignment. These checks cover this emulator and the packaged artifact. Physical handset rendering, power consumption, 16 KB runtime behavior and OEM lock-screen configurations remain pending.
