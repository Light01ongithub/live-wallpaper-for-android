# Validation

Run the following with JDK 17, SDK platform 35 and Build Tools 35.0.0.

- `./gradlew testDebugUnitTest` checks material candidates, stationary vertices and continuous bounded displacement at time offsets up to two million seconds.
- `./gradlew lintDebug assembleDebug assembleRelease` checks Android API use, manifest integration and packaging.
- `./gradlew connectedDebugAndroidTest` exercises the native runtime on a reference segmentation image, imports the included illustration, reloads preferences, draws a comparison frame and checks the failed import path.
- `python3 scripts/verify-apk.py unsigned.apk signed.apk` compares the entire APK payload. Verify the APK signature separately with apksigner.

## Device qualification

Import a rotated photograph, transparent PNG, tall illustration and large panorama through Documents. Compare the source image after import. Test portrait and landscape framing, effect switches, editing an active wallpaper, picker cancellation, relaunch after process death, screen off/on, low power and sustained battery use. Check home/lock picker behavior on multiple OEM launchers. These checks require recording actual device and OS results before declaring a stable release.
