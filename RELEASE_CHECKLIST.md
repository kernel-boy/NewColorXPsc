# Release checklist

- [ ] Choose and add a project license and third-party notices.
- [ ] Build with the intended release keystore; never commit the keystore or `signing.properties`.
- [ ] Run unit tests, both lint tasks, debug build, and minified release build.
- [ ] Generate `SHA256SUMS.txt` for the published APK.
- [ ] Verify the final version name/code and that the release APK is signed.
- [ ] Install on each supported ColorOS/Android target and reboot once.
- [ ] Verify LSPosed scope, SystemUI hooks, AOD/media access, settings hooks, and rollback.
- [ ] Verify safe mode: enable it, reboot, confirm hooks are skipped, then disable it and reboot again.
- [ ] Keep a debug APK and the previous release available for recovery.
