# MaterialBuds

An Android companion app for **OnePlus Buds 4** built with Kotlin, Jetpack Compose, **Material 3 Expressive** (Google Sans Flex, Dynamic Color), Glance widgets, a Quick Settings tile, and a Fast Pair-style popup.

Forked from [numlock14/MaterialPods](https://github.com/numlock14/MaterialPods) and adapted to the native OnePlus `enco link` RFCOMM protocol. No root is required.

## Screenshots

| Device | Controls (Gestures) | Fast Pair popup |
| :---: | :---: | :---: |
| <img src="screenshots/main.jpg" width="240" alt="Main device screen" /> | <img src="screenshots/controls.jpg" width="240" alt="Touch controls tab" /> | <img src="screenshots/popup.jpg" width="240" alt="Fast Pair popup" /> |

## Supported Features (OnePlus Buds 4)

- **Battery & charging** (`1%` resolution): Left, Right, and Charging Case with placement detection (`In ear`, `Out of ear`, `In case`) and charging flag decoding (`0x80` bit).
- **Audio-reactive battery wave**: `LinearWavyProgressIndicator` animates smoothly both while charging and while audio is actively playing on connected earbuds out of the case.
- **Noise control**: Noise Cancellation (`High`, `Mid`, `Low`, `Auto`), Adaptive, Transparency, and Off.
- **Device management**: Dual Connection toggle with live connected-device list, firmware version display, renaming, and manual reconnect.
- **Audio effects**:
  - Hi-Res mode (`LHDC 5.0` toggle);
  - OnePlus 3D Audio (`Off` / `On`, automatically disables Hi-Res when enabled);
  - Sound Master EQ (`Balanced`, `Serenade`, `Bass`, and 6-band `Custom` EQ `62 Hz – 16 kHz`, `−6..+6 dB`) plus **BassWave™** dynamic bass (`-5..+5`);
  - Golden Sound toggle (uses calibration stored on the earbuds).
- **Gaming & utility**: Low-latency Game Mode, Auto-Pause/Resume on ear removal, and per-channel Find Earbuds tone.
- **Touch controls (Gestures)**: Separate Left/Right settings for Single tap, Double tap, Triple tap, Slide (`Volume` / `Switch track` / `None`), Touch & Hold noise-control cycle (global mask, 2–4 modes), and in-call Double tap / Long press.
- **Android integration**: Glance home screen widgets (`1x1`, `2x1`, `2x2`, `2x3`, `2x4`), Quick Settings tile, ongoing battery notification, and Fast Pair-style overlay popup.
- **Languages**: Russian, Ukrainian, and English (`Auto` follows system locale, with override in the developer console).

## Protocol (`enco link`)

Communicates over classic Bluetooth RFCOMM/SPP on the verified OnePlus `enco link` service:

- **Service UUID**: `0000079a-d102-11e1-9b23-00025b00a5a5` (RFCOMM channel `15`)
- **Framing**: `[0xAA] [remainingLen: LEB128] [0x00, 0x00] [category] [cmdType] [seq] [payloadLen: u16 LE] [payload]` (no CRC)
- **Fallback**: Reads standard Android Bluetooth `METADATA_UNTETHERED_*` battery/charging values when RFCOMM is unavailable.
- **Tested on**: Google Pixel 10 Pro XL with OnePlus Buds 4 (firmware `138.138.105`).

## Installation Notes (Android 15+)

When sideloading outside Google Play, Android blocks **Display over other apps** by default ("Restricted settings"). To enable the Fast Pair popup:

1. Open **Settings → Apps → MaterialBuds**.
2. Tap the three-dot menu and select **Allow restricted settings**.
3. Enable **Display over other apps**.

## Developer Console

Long-press the connection status pill in the top-right corner of the app to open the diagnostic sheet:

- Inspect discovered SDP UUIDs and live `TX`/`RX` hex packets on `enco link`;
- Copy logs to clipboard;
- Override the interface language (`Auto`, `RU`, `UK`, `EN`);
- Enable local OnePlus Buds 4 demo preview without connected earbuds.

## Requirements & Building

- `minSdk`: 31 (Android 12+)
- `JDK`: 21 (or 17+), Android SDK 36, Gradle 9.1

```bash
gradle assembleDebug
```

## Credits

Based on [numlock14/MaterialPods](https://github.com/numlock14/MaterialPods).

## License

[MIT](LICENSE)
