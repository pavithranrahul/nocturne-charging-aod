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

**Nocturne** turns your charging phone into a bold, distraction-free, true-black OLED nightstand clock showing the **time**, **battery percentage**, and an optional **live weather** readout. Built with Jetpack Compose, it automatically launches over your lock screen when plugged in, lets you swipe up anytime to peek at lock-screen notifications, rotates across all 4 orientations, drops refresh rate on LTPO panels, protects against OLED burn-in with golden-angle pixel shifting, and smoothly shifts to dim nocturnal red in dark rooms.

## Screenshots

### Portrait Mode & Settings

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/portrait_aod.png" alt="Portrait Always-On Display with Weather" width="300" />
      <br />
      <sub><strong>Portrait Full-Screen AOD</strong> — Giant stacked dual-color clock with charging &amp; live weather readout</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/settings_screen.png" alt="Home Settings and Color Picker" width="300" />
      <br />
      <sub><strong>Home &amp; Display Preferences</strong> — Live clock &amp; weather preview, Night toggle, styles &amp; color pickers</sub>
    </td>
  </tr>
</table>

### Landscape Mode & Dark-Room Night Red Mode

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/landscape_aod.png" alt="Landscape Always-On Display with Weather" width="460" />
      <br />
      <sub><strong>Landscape Nightstand Mode</strong> — Edge-to-edge bold numerals with live charging &amp; weather readout</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/night_red_mode.png" alt="Dark-Room Night Red Mode with Weather" width="460" />
      <br />
      <sub><strong>Automatic Night Red Mode</strong> — Eye-safe dim crimson clock, battery &amp; weather in dark rooms</sub>
    </td>
  </tr>
</table>

## Features

- **Pure `#000000` OLED Canvas** — Turns off unused pixels on AMOLED/OLED screens for maximum contrast and minimal glow.
- **Giant Full-Screen Typography (~70–75% of Display)** — Dynamically scales to fill the screen as stacked poster digits in portrait and edge-to-edge numerals in landscape without clipping.
- **3 Bold, Funky Clock Styles** — Switch between **Groovy** (*Righteous*), **Chunky** (*Bungee*), and **Funky** (*Syne*).
- **Independent Dual-Tone Bright Colors** — Pick separate bright OLED colors for **Hours** and **Minutes** from 10 curated swatches or one-tap **Bright combos** (*Miami, Citrus, Vapor, Sunset, Mint, Classic*).
- **Automatic Lock-Screen Charging Display** — Launches automatically over the lock screen (without unlocking) when plugged in or locked while charging, dismisses on unplug, and includes an Android **Screen Saver (`DreamService`)** fallback.
- **Quick Swipe-Up to Peek Notifications** — Swipe up from anywhere on the charging screen (with tactile lift animation and haptic click) or tap to reveal the **Peek Notifications** pill to drop straight to your native lock-screen notifications; Nocturne automatically returns the moment you lock the screen again while charging.
- **Subtle Live Local Weather** — Optional compact weather icon and temperature displayed inline below the clock with a **°F / °C** unit switch and manual refresh button. Fetches live data every 30 minutes from the keyless **Open-Meteo** API using approximate device location (with automatic approximate IP-coordinate fallback indoors or when no location fix is available) and shifts to dim red in Night mode.
- **4-Way Automatic Orientation** — Rotates seamlessly across portrait, landscape-left, landscape-right, and upside-down positions based on how the phone is kept.
- **Automatic Night Red Mode** — Uses the hardware ambient light sensor (`TYPE_LIGHT`, no extra permissions) with hysteresis (< 5 lux to enter, > 15 lux to exit) to fade smoothly into extra-dim nocturnal red in dark bedrooms.
- **LTPO Low-Refresh Battery Optimization** — Drops to the lowest supported display refresh rate, sets Android 15+ Adaptive Refresh Rate (`REQUESTED_FRAME_RATE_CATEGORY_LOW`), pauses idle animations, and updates strictly on minute ticks (`ACTION_TIME_TICK`).
- **Golden-Angle OLED Burn-In Protection** — Smoothly glides the clock position once per minute along a non-repeating 12-hour golden-angle Lissajous path to distribute OLED pixel wear evenly while staying completely stationary between ticks for LTPO efficiency.

## Setup on Device

1. Open **Nocturne** and expand the **Lock-Screen Charging Display** card.
2. Tap **Allow** on **1. Allow "Appear on top"** so Android permits displaying the clock over the lock screen when power connects.
3. Turn on **2. Lock-screen charging monitor**.
4. *(Optional)* Customize clock style, dual-tone colors, **Show weather while charging** (**°F / °C**), and Night Red mode in **Display Preferences**.
5. *(Optional)* Tap **Open Screen Saver Settings** to also set **Nocturne Charging Display** as Android's built-in Screen Saver (*While charging*).
6. While charging on the lock screen, **swipe up anywhere** (or tap and press **Peek Notifications**) to check your notifications — locking the screen again brings Nocturne right back.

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
- **Weather & Location:** Keyless **Open-Meteo** HTTPS API with `LocationManagerCompat` coarse location and approximate IP-coordinate fallback
- **Bundled Fonts:** Righteous, Bungee, Syne, Outfit, JetBrains Mono

## License

MIT
