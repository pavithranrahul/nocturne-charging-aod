<div align="center">
  <img src="docs/screenshots/app_icon.png" alt="Nocturne App Icon" width="96" height="96" />

  <h1>Nocturne</h1>
  <p><strong>Minimalist OLED Always-On Charging Display for Android</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024)-34D399?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/OLED-True%20Black%20%23000000-000000?style=flat-square" alt="True Black OLED" />
  </p>
</div>

---

**Nocturne** turns your charging phone into a bold, distraction-free, true-black OLED nightstand clock showing only the **time** and **battery percentage**. Built with Jetpack Compose, it automatically launches over your lock screen when plugged in, rotates across all 4 orientations based on how your phone is placed, drops refresh rate on LTPO panels, and smoothly shifts to dim nocturnal red in dark rooms.

## Screenshots

### Portrait Mode & Settings

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/portrait_aod.png" alt="Portrait Always-On Display" width="300" />
      <br />
      <sub><strong>Portrait Full-Screen AOD</strong> — Giant stacked dual-color clock filling ~75% of the screen</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/settings_screen.png" alt="Home Settings and Color Picker" width="300" />
      <br />
      <sub><strong>Home &amp; Display Preferences</strong> — Live preview, Night preview toggle, styles &amp; color pickers</sub>
    </td>
  </tr>
</table>

### Landscape Mode & Dark-Room Night Red Mode

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/landscape_aod.png" alt="Landscape Always-On Display" width="460" />
      <br />
      <sub><strong>Landscape Nightstand Mode</strong> — Edge-to-edge bold numerals with live charging readout</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/night_red_mode.png" alt="Dark-Room Night Red Mode" width="460" />
      <br />
      <sub><strong>Automatic Night Red Mode</strong> — Eye-safe dim crimson triggered automatically in dark rooms</sub>
    </td>
  </tr>
</table>

## Features

- **Pure `#000000` OLED Canvas** — Turns off unused pixels on AMOLED/OLED screens for maximum contrast and minimal glow.
- **Giant Full-Screen Typography (~70–75% of Display)** — Dynamically scales to fill the screen as stacked poster digits in portrait and edge-to-edge numerals in landscape without clipping.
- **3 Bold, Funky Clock Styles** — Switch between **Groovy** (*Righteous*), **Chunky** (*Bungee*), and **Funky** (*Syne*).
- **Independent Dual-Tone Bright Colors** — Pick separate bright OLED colors for **Hours** and **Minutes** from 10 curated swatches or one-tap **Bright combos** (*Miami, Citrus, Vapor, Sunset, Mint, Classic*).
- **Automatic Lock-Screen Charging Display** — Launches automatically over the lock screen (without unlocking) when plugged in or locked while charging, dismisses on unplug, and automatically returns after you exit to peek at lock-screen notifications and re-lock. Also includes an Android **Screen Saver (`DreamService`)** fallback.
- **4-Way Automatic Orientation** — Rotates seamlessly across portrait, landscape-left, landscape-right, and upside-down positions based on how the phone is kept.
- **Automatic Night Red Mode** — Uses the hardware ambient light sensor (`TYPE_LIGHT`, no extra permissions) with hysteresis (< 5 lux to enter, > 15 lux to exit) to fade smoothly into extra-dim nocturnal red in dark bedrooms.
- **LTPO Low-Refresh Battery Optimization** — Drops to the lowest supported display refresh rate, sets Android 15+ Adaptive Refresh Rate (`REQUESTED_FRAME_RATE_CATEGORY_LOW`), pauses idle animations, and updates strictly on minute ticks (`ACTION_TIME_TICK`).
- **OLED Burn-In Protection** — Gently drifts the clock position every minute along a subtle path.

## Setup on Device

1. Open **Nocturne** and expand the **Lock-Screen Charging Display** card.
2. Tap **Allow** on **1. Allow "Appear on top"** so Android permits displaying the clock over the lock screen when power connects.
3. Turn on **2. Lock-screen charging monitor**.
4. *(Optional)* Tap **Open Screen Saver Settings** to also set **Nocturne Charging Display** as Android's built-in Screen Saver (*While charging*).

## Building from Source

### Prerequisites
- Android Studio Ladybug+ (or JDK 17+ with Android SDK 36)
- Minimum Android version: **Android 7.0 (API 24)** · Target SDK: **36**

### Build & Install

```bash
./gradlew assembleDebug
```

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3
- **Persistence:** Jetpack DataStore Preferences
- **System Integration:** `DreamService` (Android Screen Saver), Foreground `ChargingMonitorService` (`specialUse`), `AodLockScreenActivity` (`showWhenLocked` / `turnScreenOn`), `OrientationEventListener`, `Sensor.TYPE_LIGHT`, `Display.Mode` & Android 15+ Adaptive Refresh Rate APIs
- **Bundled Fonts:** Righteous, Bungee, Syne, Outfit, JetBrains Mono

## License

MIT
