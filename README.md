# NewColorXPsc

[Telegram · @NewColorXPsc](https://t.me/NewColorXPsc) · [Скачать APK](https://github.com/kernel-boy/NewColorXPsc/releases/latest) · [История изменений](CHANGELOG.md)

Модуль LSPosed и приложение для настройки OnePlus и ColorOS 17. Позволяет менять оформление AOD и системных настроек, настраивать вибрацию и параметры дисплея.

## Обновление на телефоне

1. Откройте **Настройки → Обновление ПО**. Для публичных релизов вход в GitHub не требуется.
2. Нажмите **Скачать пакет**. В версии 1.1.4 и новее загрузка идёт в приложении. Её можно приостановить и продолжить. Если закрыть экран, сохранённая часть файла останется в кеше до его очистки.
3. После проверки APK нажмите **Обновить**. При первом запуске разрешите установку из NewColorXPsc, затем подтвердите обновление в Android.
4. Для применения изменений модуля перезагрузите устройство.

Версия 1.1.3 и более ранние версии открывают загрузку в браузере. Встроенный загрузчик станет доступен после установки 1.1.4.

## Устройство интерфейса

Код экранов приложения находится в `app/src/main/java/com/oneplus/newcolorxpsc/ui`.

- В `ModuleApps.kt` задаются разделы, подписи и приоритет пакетов разных производителей. Если пакет отсутствует, экран использует встроенную пиктограмму. Общий кеш находится в `common/UiCommon.kt`.
- В `UpdateLayout.kt` размеры зависят от ширины и высоты окна в dp и системного масштаба текста. Граничные случаи проверяет `UpdateLayoutTest`.
- В `UpdateBackdrop.kt` фон готовится вне основного потока. Для основного пользователя с подтверждённым root приложение читает статичные обои рабочего стола. Для живых обоев и при отсутствии доступа используется градиент на основе системных цветов.
- Окно обновления должно оставаться непрозрачным при закрытии. Проверьте возврат стрелкой, системный жест, переход на главный экран и возврат из установщика. На каждом переходе проверьте, что значки рабочего стола не дублируются.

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

## In-app updates

The update screen checks the latest public GitHub release on entry, then every
two minutes while visible and idle (every minute with an optional read-only token).
The downloader uses HTTPS and resumes partial transfers with Range requests.
Only a matching SHA-256 digest, package name, newer version code and matching
signing certificates enable installation. Android requests user confirmation.

Set the repository variable AUTO_PUBLISH to true after configuring signing to publish verified pushes to main. It requires Actions
secrets RELEASE_KEYSTORE_B64 (base64 keystore), RELEASE_STORE_PASSWORD,
RELEASE_KEY_ALIAS and RELEASE_KEY_PASSWORD. Keep an offline backup of the key.
Only the signing step receives those secrets. The version code is 1000 plus
the Android CI run number. Preserve increasing numbers if replacing this workflow.
The release tag must be build-<versionCode> with an asset named NewColorXPsc.apk.
An older run finishing after a newer push skips publishing.

A release signed with a different certificate cannot replace a debug installation.
Back up settings before switching signing identities.


### Иконки приложения

Основная иконка входит в базовый APK. Три дополнительных варианта и их изображения загружаются с GitHub только при открытии этого раздела настроек; полоска выбора скрыта, пока все изображения не загрузятся и не пройдут проверку SHA-256. При выборе варианта приложение загружает соответствующий APK той же версии, проверяет пакет, подпись и контрольную сумму и передаёт Android на штатное подтверждение обновления. После подтверждения меняется значок самого приложения. Дополнительные изображения не входят в базовый APK.
