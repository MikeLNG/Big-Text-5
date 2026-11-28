# Big Text 5

Type anything and show it as big as it fits on a landscape screen, or pin it to your notifications. Built for Android 13+.

- **Layout:** the text box and your 3 pin slots stay fixed at the top; everything else scrolls underneath. The small round buttons in the text box's corner are **Full screen** and **Pin**. Tap a pin slot to show it full screen; long-press it to **Remove** it or **Load into text box**.
- **Full screen:** landscape, no status or navigation bars, screen stays on. The text is sized as large as it fits, wrapping only between words. Tap to show **Invert colours** and **Close**; back also closes.
- **Pin:** up to 3 notes, each its own notification.
  - Shown in full on the lock screen. It can't be swiped away while the phone is locked.
  - Once unlocked you can swipe it away, or remove it in the app.
  - On Android 16+ it asks to be a Live Update, so it can show as a chip in the status bar.
  - Tap it to open full screen. On the lock screen, use its **Full screen** button: it opens over the lock screen the way an alarm's ring screen does (needs the *Full screen notifications* permission; the app shows a card if it's off). When unlocked, the button shows a pop-up to tap.
  - Pins come back after a reboot (once you first unlock) and after app updates.
  - If a pin doesn't show, a red card in the app says why, including when Do Not Disturb or a Mode is hiding it.
  - The notification uses the system font: Android doesn't let notifications use custom fonts without dropping the Live Update chip.
- **Fonts:** 27 fonts, most of which keep look-alike characters apart. Every one is previewed with `AaBbCc 0oO 1Il`. Tap ☆ to add a font to Favourites at the top of the list.
  - Monospace: Atkinson Hyperlegible Mono, JetBrains Mono, B612 Mono, Intel One Mono, Source Code Pro, IBM Plex Mono, Fira Mono, Fira Code, Cascadia Mono, Red Hat Mono, Hack, DejaVu Sans Mono, Inconsolata, Overpass Mono, and the five Monaspace styles (Neon, Argon, Xenon, Radon, Krypton).
  - Distinct characters: Atkinson Hyperlegible, Andika, Inclusive Sans, OpenDyslexic.
  - Everyday: system default, system serif, Roboto Condensed, Anton.
  - Bold on or off. Anton only has one weight.
- **Colours:** 14 one-tap schemes, or pick custom text and background colours. **⇄ Swap** flips them.
- **Presets:** save the current font and colours under a name. Presets appear as preview cards; tap one to use it, long-press to rename or delete.

## Install

Download the APK from **Releases** (tags starting `bigtext5-`) or from the **Big Text 5** workflow's artifacts in **Actions**. All builds are signed with the same key (`keystore/`), so updates install over each other.

## Permissions

| Permission | Why |
|---|---|
| Notifications | For pinned notes. Asked the first time you pin. |
| Promoted notifications | Lets pins show as a Live Update chip (Android 16+). |
| Run at startup | Re-posts pinned notes after a reboot. |
| Full screen notifications | Lets the pin's **Full screen** button open over the lock screen. |

No internet permission. The only things stored are your text, pins, presets, favourites and settings.

## Fonts

All fonts are bundled (Latin characters only, to keep the app small) under their own free licences: mostly the SIL Open Font License, plus Bitstream Vera (DejaVu) and MIT + Bitstream Vera (Hack). The licence texts are in `app/src/main/assets/licenses/` and in the app under **Font licences**.

## Build

```bash
cd Big-Text-5
./gradlew assembleRelease
```
