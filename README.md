# Metro Dash

A vibrant 3D endless runner Android game built with Kotlin, Jetpack Compose, OpenGL ES 2.0, Room, and procedural synthesized audio.

## Features

- **Real-Time 3D Engine (OpenGL ES 2.0):** Smooth 60 FPS hardware-accelerated 3D rendering with dynamic sky gradients, atmospheric fog, directional lighting, contact shadows, articulated character animations, and configurable graphics quality (Low / Medium / High).
- **Responsive Controls:** 3-lane swipe left/right movement, swipe up to jump onto barriers and train roofs, swipe down to slide under overhead signs or fast-fall slam, and double-tap (or HUD button) to deploy Hoverboards.
- **7 Original City Districts:** Metro Central, Grand Junction, Neon Underpass, Carnival Mile, Skyline Crossing, Midnight Loop, and Frostpeak Line.
- **8 Unlockable Characters & Outfits:** Kai, Maya, Bolt, Zara, Rex, Nora, Sora, and Nova—each with unique headgear, unlockable outfits, passive bonuses, and 5 upgrade levels.
- **6 Hoverboards & 6 Upgradeable Power-Ups:** Coin Magnet, Aero Jetpack, Super Sneakers, Hoverboard, 2x Score Multiplier, and Pulse Shield.
- **4 Offline Game Modes:** Endless Run, City Tour (14 progressive stages), Daily Challenge, and 60-Second Time Trial.
- **Local Offline Progression:** Room SQLite persistence for coins, revive keys, XP/leveling, missions, achievements, 7-day daily rewards, and offline high-score leaderboards.
- **Original Procedural Audio:** Built-in synthesized synthwave background music and low-latency sound effects with independent volume controls.
- **Optional Monetization Architecture:** Clean non-intrusive AdMob/IAP-ready slots for rewarded revives, 2x post-run coin bonuses, and optional post-run intermissions (never shown mid-run).

## Installation

Download the latest APK from the Releases section and install it on your Android device (Android 7.0+ / API 24+, portrait orientation).

## Build & Test Instructions

- **Build Debug APK:** `gradle :app:assembleDebug`
- **Build Release Bundle (AAB):** `gradle :app:bundleRelease`
- **Run Unit Tests:** `gradle :app:testDebugUnitTest`

## Developer

nafizurrahman370-gif

## License

MIT License
