# 💧 WaterEjector

### Android Speaker Cleaner & Acoustic Water Ejection Tool

WaterEjector is an Android application designed to generate controlled audio frequencies through a device's speaker. It provides frequency adjustment, waveform selection and different audio playback modes to help users attempt to remove moisture from compatible phone speakers using sound.

## ✨ Features

- **Frequency Control:** Adjustable audio frequency from 20 Hz to 500 Hz.
- **Frequency Presets:** Multiple predefined frequencies, including the recommended 165 Hz preset.
- **Waveform Selection:** Sine, Cosine and Mixed waveforms.
- **Playback Modes:**
  - Fixed Tone
  - Sweep Up
  - Sweep Down
  - Sweep Cycle
  - Pulse
- **Audio Controls:** Start, pause, resume and stop playback.
- **Volume Control:** Adjust playback volume.
- **Phase Adjustment:** Configure the audio signal's phase.
- **Playback Timer:** Set a duration for automatic playback termination.
- **Live Monitoring:** View frequency, volume and audio telemetry information.
- **Animated Interface:** Visual waveform and playback feedback.
- **Dynamic Theme:** Supports system light and dark themes.

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Primary programming language |
| Jetpack Compose | Declarative UI development |
| Material 3 | UI components and design |
| Android AudioTrack | Real-time audio generation |
| Kotlin Coroutines | Asynchronous audio processing |
| Navigation Compose | Screen navigation |
| Hilt | Dependency injection |
| Room | Local database framework |
| Google AdMob | Advertisement integration |
| Android SDK 36 | Android development platform |

## 🏗️ Architecture & Implementation

The application uses a custom audio engine built with Android's `AudioTrack` API.

The engine generates PCM audio samples at a 44.1 kHz sample rate and supports different waveforms and playback patterns.

Key implementation components include:

- Custom audio generation engine.
- Frequency and waveform processing.
- Coroutine-based playback lifecycle.
- Audio volume synchronization.
- Playback state management.
- Real-time telemetry updates.
- Automatic playback termination using a timer.

## 🚀 Getting Started

### Prerequisites

- Android Studio
- JDK 17
- Android SDK 36
- Kotlin-compatible Gradle environment

### Installation

Clone the repository:

```bash
git clone https://github.com/ishanmall/WaterEjector.git
```

Open the project in Android Studio, allow Gradle synchronization, and run the application on a compatible Android device.

## 📱 Application Details

| Property | Value |
|---|---|
| Application Name | WaterEjector |
| Package Name | `com.waterejector` |
| Version | 1.0 |
| Version Code | 8 |
| Minimum SDK | 26 |
| Target SDK | 36 |
| Language | Kotlin |

## ⚠️ Important Note

WaterEjector generates audio intended to help dislodge moisture from compatible speakers. Results may vary depending on the device, speaker design and amount of moisture.

This application cannot guarantee water removal or repair water-damaged hardware. Keep playback volume at a safe level and do not use it as a substitute for proper device drying or repair.

## 👨‍💻 Developer

**Ishan Mall**

- GitHub: https://github.com/ishanmall
- Portfolio: https://portfolio-b1973.web.app/

---

*Developed independently by Ishan Mall.*
