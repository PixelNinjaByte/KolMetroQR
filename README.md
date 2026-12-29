# KolMetro QR

A very small Android app (about 21 KB) that opens the Kolkata Metro web QR ticketing page for the station you pick.

> **Unofficial.** This project is not affiliated with or endorsed by Metro Railway Kolkata, Indian Railways or CRIS. Tickets and payments are handled by the website it loads.

## Features

- Station picker with favourites and last-used station on top
- Edit a station's link value inside the app (long press)
- UPI and payment app links open in the matching app
- Save the visible QR ticket for offline viewing (a backup; gate acceptance is not verified)
- Brightness boost and an offline retry screen
- No third-party libraries, ads or analytics. Only the `INTERNET` permission.

## Status

Early version. It builds and passes APK signature verification, but has not yet been tested on a device or against the live site. Most station values are assumed to be the lowercase station name; only `howrah metro` comes from a real link.

## How it works

The app loads:

    https://kmafc.indianrailways.gov.in/webQRTicketing/kolkatametro/home?src_station=<value>

Stations live in `assets/stations.txt`, one `Name|value` per line.

## Build

On Ubuntu 24.04:

    sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 default-jdk zip
    ./build.sh

The APK is written to `out/KolMetroQR.apk`, signed with a throwaway key. For a release:

    KEYSTORE=/path/to/your.jks KS_PASS='your-password' ./build.sh

Never commit your keystore.

The code compiles against API 23 (from the Ubuntu packages), targets API 34 and runs on Android 7.0 or newer. Because of the old compile API, avoid newer Android classes and Java lambdas.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Confirmed station values are the most useful contribution.

## License

[MIT](LICENSE)
