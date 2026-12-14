# NewColorXPsc

Root and LSPosed toolbox for OnePlus / ColorOS, with a Compose-based control app and
system UI hooks for ColorOS 17.

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:lintDebug :coloros17-ui:lintDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
```

`assembleRelease` is intentionally minified and resource-shrunk. Without a local
signing configuration it produces `app-release-unsigned.apk`, which is suitable for
pre-release inspection but not for distribution. To sign it during the build, copy
`signing.properties.example` to `signing.properties` and fill in the values, or set
the same `RELEASE_*` names as Gradle properties / environment variables.

The module entry point is declared in `app/src/main/resources/META-INF/xposed` and
requires a compatible LibXposed/LSPosed installation. The app itself cannot enable
hooks without the framework.

If the module causes a boot or SystemUI problem, enable **Module safe mode** in
the app before rebooting. It is a persistent recovery switch: the next process
start skips hook installation. Disable it and reboot again after recovery.

Shared bug reports include on-demand compatibility details such as Oplus/OnePlus
detection, AOD/UDFPS/freeform support, and legacy-device classification.

## Release checklist

- Run debug build, both lint tasks, unit tests, and the minified release build.
- Install the release APK on a supported device and verify hooks after a reboot.
- Check the module scope and permissions in LSPosed.
- Verify AOD/media provider access from SystemUI and Settings.
- Configure and verify release signing before publishing.
- Add the project’s chosen license and dependency notices before uploading to GitHub.
