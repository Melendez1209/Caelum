# Android release checklist

## Signing

Signing is done in Android Studio with **Build → Generate Signed App Bundle / APK**, so the keystore
and its passwords are not stored in the project. Never commit the keystore.

The upload key and the app signing key are different things: register the upload key's SHA-1 with
Firebase, and the Google Play app signing certificate as well, so Google sign-in and App Check keep
working.

## Building

```powershell
.\gradlew.bat :mobile:testDebugUnitTest
.\gradlew.bat :mobile:lintRelease
.\gradlew.bat :mobile:bundleRelease
```

Play Console takes the `.aab` from `mobile/build/outputs/bundle/release/`. The APK in
`mobile/build/outputs/apk/release/` is for local testing.

`android.injected.testOnly=false` in `gradle.properties` stops AGP from marking builds against the
preview compileSdk as test packages, which Play Console rejects.

## Versioning

Bump `versionCode` by one for every upload. `versionName` is the user-facing version and does not
have to match `versionCode`.

## Database migrations

`AppDatabase` is still at version 1 because the app has not shipped yet. It exports its schema to
`mobile/schemas/`, which is gitignored for now; un-ignore it if you want to keep the schema history
in the repository. Add a `Migration` before bumping `version`. Databases from older pre-release
builds are rebuilt destructively, which is acceptable until the first release.