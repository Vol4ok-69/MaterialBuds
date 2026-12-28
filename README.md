# MaterialPods

An Android companion app for Apple AirPods. It uses Material 3 Expressive, Dynamic Color, and Google Sans Flex. I built and tested it on a Google Pixel 9 (Android 17) with AirPods 4 (no ANC). No root is required.

## Screenshots

| Main screen | Widget & Fast Pair popup | Notification |
| :---: | :---: | :---: |
| <img src="screenshots/main.jpg" width="240" alt="Main screen" /> | <img src="screenshots/popup-widget.jpg" width="240" alt="Widget and Fast Pair popup" /> | <img src="screenshots/notification.jpg" width="240" alt="Status bar notification" /> |

## What it does

- Reads 1% battery levels, charging state, ear detection, and metadata over classic Bluetooth L2CAP (Apple Accessory Protocol, PSM `0x1001`). When L2CAP isn't available, it falls back to BLE advertisements (10% steps).
- Auto-detects the AirPods model via BLE model ID and AAP `0x1D` metadata (model number, case/left/right serial numbers, firmware string).
- Noise control modes (Off, Transparency, Adaptive, ANC), Conversation Awareness, and Adaptive Volume on models that support them.
- Auto-pause/resume when you take a bud out, microphone selection (Auto / Left / Right), renaming (up to 20 chars), and per-channel Find AirPods sound.
- Fast Pair-style popup when you open the case.
- Glance home screen widget in `1x1`, `2x1`, `2x2`, `2x3`, and `2x4` sizes, a Quick Settings tile, and an optional status bar notification.
- Comes in English, Russian, and Ukrainian. By default it follows the system language, with a manual override in the developer console.

## Model support

| Model | Detection | Icons | Tested on hardware |
| --- | --- | --- | --- |
| AirPods 1 / 2 | BLE + `0x1D` | Yes | No |
| AirPods 3 | BLE + `0x1D` | Yes | No |
| AirPods 4 (no ANC) | BLE + `0x1D` | Yes | Yes (`A3053`) |
| AirPods 4 (ANC) | BLE + `0x1D` | Yes | No |
| AirPods 5 / Wireless | `0x1D` (BLE fallback) | Yes | No |
| AirPods Pro 1 | BLE + `0x1D` | Yes | No |
| AirPods Pro 2 (Lightning / USB-C) | BLE + `0x1D` | Yes | No |
| AirPods Pro 3 | BLE + `0x1D` | Yes | No |

I only have AirPods 4 without ANC, so the other models and noise control packets are based on the open AAP specs in LibrePods and AAP-Protocol-Definition. If you have another model and something breaks, open an issue with the logs from the app.

## Installation notes (Android 15+)

When sideloading an APK outside Google Play, Android blocks **Display over other apps** by default ("Restricted settings"). To turn on the Fast Pair popup:

1. Open **Settings > Apps > MaterialPods**.
2. Tap the three-dot menu in the top-right corner and select **Allow restricted settings**.
3. Go back to **Display over other apps** and enable it.

For reliable background auto-pause with the screen off, also allow unrestricted battery usage when the app prompts for it.

## Developer console & bug reports

Long-press the connection status pill in the top-right corner of the main screen to open the hidden console. From there you can:

- Inspect raw AAP/BLE logs and copy them to the clipboard for bug reports.
- Override the app language (`Auto`, `RU`, `UK`, `EN`).
- Preview the UI and icons for other AirPods models locally without sending Bluetooth commands.

## Limitations

- Spatial Audio rendering and AirPods Pro 3 heart rate are not available on Android over standard APIs.
- Playing sound inside a closed charging case is not supported (and non-ANC AirPods 4 cases have no speaker).
- Non-Pixel phones or older Android versions may block unprivileged classic L2CAP sockets; on those devices the app falls back to BLE battery readings.

## Building

Requires JDK 17, Android SDK 36, and Gradle 8.13:

```bash
gradle assembleRelease
```

The app uses `HiddenApiBypass` to open classic L2CAP sockets (`createL2capSocket(0x1001)`). Release builds are shrunk with R8.

## Support

If you find this useful: [CloudTips](https://pay.cloudtips.ru/p/ff89901a)

## Disclaimer

Unofficial open-source project. Not affiliated with Apple Inc. AirPods is a trademark of Apple Inc.

## License

[MIT](LICENSE)
