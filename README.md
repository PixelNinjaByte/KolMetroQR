# KolMetro QR

<div align="center">

**A lightweight Android shortcut for Kolkata Metro QR ticketing**

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Libraries](https://img.shields.io/badge/dependencies-none-blue)
![Size](https://img.shields.io/badge/APK-~21%20KB-lightgrey)

</div>

> [!IMPORTANT]
> **Unofficial project**
> KolMetro QR is not affiliated with or endorsed by Metro Railway Kolkata, Indian Railways, or CRIS. Ticket creation and payment are handled by the official website loaded inside the app.

---

## Download

Get the [KolMetro QR v1.0 APK](releases/KolMetroQR-v1.0.apk) and read the [v1.0 release notes](releases/v1.0.md).

## Why KolMetro QR?

KolMetro QR removes the extra searching by opening the Kolkata Metro QR ticketing page for a selected source station. It also keeps recent stations close at hand and includes a few practical tools for using the page comfortably.

## Features

| Feature | Description |
| --- | --- |
| **Station picker** | Choose from the Kolkata Metro stations included in the app. |
| **Smart ordering** | The last-used station appears first, followed by favourites. |
| **Favourites** | Long press a station to add or remove it from favourites. |
| **Editable station values** | Long press a station and edit the `src_station` value if needed. |
| **Payment handoff** | Opens UPI and supported payment links in a matching installed app. |
| **Saved QR view** | Saves the currently visible ticket page as a local PNG for offline viewing. |
| **Display boost** | Brightens the screen while viewing or saving a QR ticket. |
| **Offline recovery** | Shows a clear retry screen and an option to open a previously saved ticket. |
| **Private and lightweight** | No third-party libraries, ads, analytics, or keystore data in the app. |

## How it works

The app opens the ticketing website with the selected station value:

```text
https://kmafc.indianrailways.gov.in/webQRTicketing/kolkatametro/home
    ?src_station=<station-value>
```

Station names and values are stored in [`assets/stations.txt`](assets/stations.txt), with one entry per line:

```text
Name|value
Howrah|howrah metro
Kalighat|kalighat
```

## Project status

The project builds successfully and the generated APK passes signature verification. It has not yet been comprehensively tested on a physical device or against the live ticketing service.

> [!WARNING]
> Saving a visible QR page is only a **visual backup**. The app does not verify whether an offline or previously saved QR will be accepted at a gate.

Most station values are currently inferred from their lowercase station names. Confirmed corrections are especially welcome.

## Build

### Requirements

- Ubuntu 24.04 with Android SDK build tools
- JDK
- `zip`

Install the required packages:

```bash
sudo apt-get install aapt apksigner zipalign dalvik-exchange \
  android-sdk-platform-23 default-jdk zip
```

Build a test APK:

```bash
./build.sh
```

The signed test APK is generated at:

```text
out/KolMetroQR.apk
```

Test builds use a temporary throwaway keystore. For a release build:

```bash
KEYSTORE=/path/to/your.jks KS_PASS='your-password' ./build.sh
```

Never commit a keystore or password to the repository.

## Compatibility

- **Minimum Android:** 7.0 (API 24)
- **Target Android:** API 34
- **Compile API:** 23
- **Java:** Source/target 8
- **Required permission:** `INTERNET`

Keep the code compatible with the older compile API: avoid newer Android classes and Java language features such as lambdas.

## Contributing

Contributions are welcome. See [`CONTRIBUTING.md`](CONTRIBUTING.md) for testing and station-data guidelines.

The most valuable contributions include:

- Confirmed or corrected station values
- Android device testing and compatibility reports
- Build script improvements
- Live-site compatibility fixes

Please never post ticket QR codes, payment details, or keystores in screenshots or issues.

## Privacy

The app does not contain ads or analytics. It only requests internet access and stores favourites, station overrides, the last-used station, and the saved ticket on the device.

## License

Released under the [MIT License](LICENSE).
