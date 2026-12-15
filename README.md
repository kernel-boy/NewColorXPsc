# NewColorXPsc

[Telegram · @NewColorXPsc](https://t.me/NewColorXPsc) · [Скачать APK](https://github.com/kernel-boy/NewColorXPsc/releases/latest) · [История изменений](CHANGELOG.md)

Модуль LSPosed и приложение для настройки OnePlus и ColorOS 17. Позволяет менять оформление AOD и системных настроек, настраивать вибрацию и параметры дисплея.

## Обновление на телефоне

1. Откройте **Настройки → Обновление ПО → Доступ к GitHub**.
2. Для приватного репозитория создайте fine-grained token только для `kernel-boy/NewColorXPsc` с правом чтения Contents. Введите его в приложении и сохраните.
3. Когда появится новая сборка, нажмите **Скачать пакет**. В браузере войдите в аккаунт с доступом к репозиторию.
4. Подтвердите установку в Android. Для применения изменений модуля перезагрузите устройство.

Приложение проверяет обновления при открытии экрана и раз в минуту, пока экран открыт. Если Android сообщает о несовместимой подписи, сохраните настройки перед сменой канала сборок.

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

## Private updates

Settings → Software update checks GitHub Releases on entry and every 60 seconds
while visible with a token. Background polling is disabled. For private access,
use a fine-grained GitHub token restricted to this repository with read-only
Contents access. The app encrypts it using Android Keystore and excludes it
from backups. Downloads open in a browser signed into a GitHub account with
repository access. Installation requires user confirmation.

Set the repository variable AUTO_PUBLISH to true after configuring signing to publish verified pushes to main. It requires Actions
secrets RELEASE_KEYSTORE_B64 (base64 keystore), RELEASE_STORE_PASSWORD,
RELEASE_KEY_ALIAS and RELEASE_KEY_PASSWORD. Keep an offline backup of the key.
Only the signing step receives those secrets. The version code is 1000 plus
the Android CI run number. Preserve increasing numbers if replacing this workflow.
The release tag must be build-<versionCode> with an asset named NewColorXPsc.apk.
An older run finishing after a newer push skips publishing.

A release signed with a different certificate cannot replace a debug installation.
Back up settings before switching signing identities.
