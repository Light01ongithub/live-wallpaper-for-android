# Publishing an alpha

The application ID is `studio.stillwater.app`. Increase versionCode for each distributed update and use a semantic prerelease version matching the Git tag. Keep the same signing certificate for compatible updates. Debug builds use the development key and cannot update a prerelease in place.

The release key stays with the maintainer, outside Git and outside Actions. Keep an encrypted offline backup of the keystore and store its password separately. Only its public SHA-256 fingerprint is tracked in signing-cert.sha256. Loss of the private key prevents compatible updates.

1. Update Gradle version metadata, CHANGELOG.md and RELEASE-NOTES.md. Commit all source changes and run the full test suite.
2. On the source commit, run `./gradlew clean assembleRelease`. Sign the unsigned APK with Build Tools 35.0.0 apksigner using the persistent keystore. Supply its password through a protected file or prompt. Verify with `apksigner verify --verbose --print-certs` and compare the fingerprint with the repository pin.
3. Store only the signed APK, named Stillwater-VERSION.apk, in a Git tree referenced by `apk-vVERSION`. Push that artifact tag before pushing `vVERSION` on the corresponding source commit. This lets an offline signer submit an APK without giving CI access to the private key. The source branch contains no binary releases.
4. GitHub Actions builds from the source tag, tests on an emulator, runs lint, verifies the certificate, and compares every uncompressed APK entry with the independently built unsigned package. A mismatch stops publication. Successful tags publish a GitHub prerelease with the APK, notes and SHA-256 checksum.

If runner infrastructure fails after tagging, push a CI repair to the corresponding release/vVERSION branch. That workflow checks out the original source tag for its build and tests. The source and signed APK tags stay immutable. Use `--v1-signing-enabled false --v4-signing-enabled false` for this Android 9+ APK to preserve every ZIP entry when signing.
