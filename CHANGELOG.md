# Changelog

## 1.1.21

- Center the logo and remove its extra border and mask.
- Match Settings badges and module tiles to the launcher shape.

## 1.1.20

- Share the current launcher artwork and ColorOS icon palette across Home and Settings.

## 1.1.19

- Restore switch colors and outline the white slider thumb in light mode.
- Follow the Oplus icon style when available, with a graphite gradient for dark icons.

## 1.1.18

- Give switch thumbs a dark contrasting color in the light theme.
- Use a black adaptive icon background in dark mode while retaining the white cube artwork.
- Restore a more saturated adaptive icon gradient matched to the original app icon.

## 1.1.17

- Let Android recolor the launcher icon for system icon palettes, including dark themes.
- Match the Notes preview and switch track to the app's light theme.
- Hide the LSPosed scope reminder once every installed recommended package is selected.

## 1.1.16

- Remove the yellow strip below the launcher icon by using a continuous gradient background.
- Keep the white cube and orbit artwork within Android's adaptive icon mask.

## 1.1.15

- Rebuild the in-app icon from the high-resolution original and show it without clipping.
- Fit the complete launcher artwork inside Android's adaptive icon mask.

## 1.1.14

- Crop the black padding from launcher and in-app icon artwork.
- Match the adaptive icon background to the icon gradient.

## 1.1.13

- Replace the separate home-screen and Settings profile artwork with the supplied app icon.

## 1.1.12

- Use the exact supplied icon artwork in adaptive launcher resources and every density.

## 1.1.11

- Refresh every launcher icon density from the supplied gradient cube artwork.

## 1.1.10

- Remove the optional launcher icon picker and its remote APK variants.
- Use the supplied gradient cube as the app's only launcher icon.

## 1.1.9

- Load the base icon preview remotely so it stays correct after switching app icon variants.

## 1.1.8

- Allow switching back to the base launcher icon from the icon strip.
- Automatically continue the selected icon update after granting install permission.

## 1.1.7

- Replace the app's default launcher icon with the supplied ColorOS gradient cube mark.
- Add a horizontal icon picker that appears after remote GitHub previews are verified.
- Download signed same-package APK variants to update the app's actual launcher icon; do not create home-screen shortcuts.
- Keep optional icon artwork out of the base APK.

## 1.1.6

- Replace the default launcher icon with the new ColorOS gradient cube mark.
- Add an optional icon shortcut picker that downloads three extra icons on demand.
- Keep optional icon artwork out of the APK.

## 1.1.5

- Keep the update window opaque during exit and render a static home wallpaper or a palette-based background.
- Adapt the header and controls to narrow windows, large text and split screen.
- Share one icon loader for module and application lists, and avoid repeated package lookups.
- Isolate download progress updates from the rest of the screen.

## 1.1.4

- Add elastic press and drag feedback to the update controls.
- Download public APKs in the app, with progress, pause, resume and retry.
- Verify the digest, package, build number and signing certificates before launching the Android installer.

## 1.1.3

- Show the current Android wallpaper behind Software update without root reads or bitmap caching.
- Add GitHub and Telegram icons in Settings.
- Match the update controls to the ColorOS theme and remove the extra GitHub Releases link.

## 1.1.2

- Show the available version and APK download size before opening the browser.

## 1.1.1

- Speed up tab transitions and reuse dialog gradients between frames.
- Remove redundant root checks on the update screen and legacy Android branches.
- Add GitHub and Telegram links and a Settings entry for private GitHub Releases.
- Prepare signed release publishing after verified pushes to main.

- Keep existing AOD and Settings media if a replacement fails or the storage indicator rejects a video.
- Recognize HEIC, HEIF and AVIF photo headers before checking for MP4 video.

## 1.1.0 — pre-release

- Hardened root command execution with bounded output, timeouts, and process cleanup.
- Added module safe mode to skip hook installation after reboot while recovering a device.
- Added compatibility details to shared bug reports.
- Kept wallpaper and device capability work off the UI thread and disabled expensive visual effects on legacy/low-end devices.
- Added unit coverage for localized settings and CI verification.

## 1.0.0

- Initial ColorOS 17 toolbox and LSPosed module baseline.
