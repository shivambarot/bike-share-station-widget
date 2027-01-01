# Bike Share Toronto Widget (unofficial)

An Android home screen widget for **Bike Share Toronto**. It shows how many **bikes** and **docks** are available at the Toronto stations you choose, and updates every time you unlock your phone.

This is an independent project, not an official Bike Share Toronto app.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/widget-dark.png">
  <img src="docs/widget-light.png" width="420" alt="Widget listing Union Station, City Hall and Ferry Terminal, each with its number of available bikes and docks">
</picture>

It starts with Union Station, City Hall and the Ferry Terminal, and you can change them in the app. It can also be set up for [other cities](#another-city).

## Features

- Shows one to six stations per widget. You can add several widgets, each with its own stations.
- Updates when you unlock the phone, or when you tap the widget.
- Lets you shorten station names to fit, and shrinks the text when many stations share a small widget.
- Follows the phone's light or dark theme and can be resized.
- Keeps the last numbers and says "Offline" when there is no connection.
- Has no account, ads, tracking or API key. It only contacts Bike Share Toronto's data feed, or the other system you choose.

## Requirements

- A phone with Android 7.0 or later. Unlock updates were tested on Android 16 (Samsung Galaxy S23 FE) and Android 17 (emulator).

## Reading the widget

| On the widget | What it means |
| --- | --- |
| **Bikes** | Bikes you can take right now, e-bikes included |
| **Docks** | Empty spots where you can return a bike |
| Time in the corner | When the numbers were last updated |
| "Offline" and a time | The update did not get through, so these are the last numbers, from that time |
| A dash (–) | The station has not reported a number |

## Install

You do not need to be a developer. It takes a few minutes, all on your phone.

1. On your Android phone, **[download the app (APK)](https://github.com/shivambarot/bike-share-station-widget/releases/latest/download/bike-share-toronto-widget.apk)**. An APK is an Android app file.
2. Open the downloaded file. You can find it in your browser's downloads or in the Files app.
3. Android will ask you to allow your browser to install apps. Allow it, go back, and tap **Install**. You can turn this off again afterwards.
4. Google Play Protect may warn you, because the app does not come from Google Play and it does not know it. Samsung's **Auto Blocker** stops such installs while it is on. Only continue if you are comfortable with that. All the code is here to read, and you can [build the app yourself](#build-it-yourself) instead.

Then set it up:

<img src="docs/get-started.png" width="270" alt="The app's first screen, with three steps to get started and buttons for adding a widget and allowing updates on unlock">

1. Open **Bike Share Widget** and tap **Add a widget to the home screen**.
2. Go back to the app, tap **Allow updates on unlock**, and choose **Allow**. Without this, many phones, including Samsung, stop the widget from updating when you unlock.
3. Tap **Change stations** to choose your own.

Android may say the app was built for an older version. That is expected; see [How it works](#how-it-works).

The app does not update itself. To update, download the new APK and install it over the old one; your stations are kept.

## Choose your stations

<img src="docs/choose-stations.png" width="270" alt="Settings screen with the chosen stations at the top and a search for more below">

Open the app and tap **Change stations**. On Android 12 or later you can also touch and hold the widget and choose its settings.

- Search by street or place, and tap a station to add it.
- Edit a name to change how it appears on the widget.
- Tap ✕ to remove a station.
- Tap **Save**.

### Another city

The widget reads [GBFS](https://gbfs.org), the open format that many bike share systems publish. At the bottom of the settings screen, enter the address of the system's main GBFS file and tap **Load stations**. MobilityData keeps a [list of systems](https://github.com/MobilityData/gbfs/blob/master/systems.csv) with their addresses, in the "Auto-Discovery URL" column.

| System | Address |
| --- | --- |
| Bike Share Toronto (default) | `https://tor.publicbikesystem.net/ube/gbfs/v1/` |
| Citi Bike, New York | `https://gbfs.lyft.com/gbfs/2.3/bkn/gbfs.json` |
| BIXI, Montréal | `https://gbfs.velobixi.com/gbfs/gbfs.json` |

Toronto and New York were tested in the app. Systems that need an API key are not supported.

## Troubleshooting

**It does not update when I unlock.** The phone is probably blocking the app in the background. Open the app and tap **Allow updates on unlock**, or open Settings > Apps > Bike Share Widget > Battery and choose **Unrestricted**.

**It says "Offline" just after unlocking.** The connection took too long to come back. Tap the widget to try again.

**A station shows a dash.** The system did not report a number for it. If it stays that way, the station may have been removed, so choose another.

**Installing fails with `INSTALL_FAILED_VERIFICATION_FAILURE`.** Play Protect asked about the app and got no answer. Unlock the phone, install again, and answer the prompt.

## How it works

Android tells apps when the phone is unlocked through a broadcast called `USER_PRESENT`. Apps built for Android 8 or later only receive it while they are already running, which would need a permanent notification. This app sets `targetSdk` to 25 instead, so Android starts it on unlock and it stops again a few seconds later. The trade-offs are the "older version" message and that it cannot be published on Google Play this way.

Each update downloads the system's `station_status` feed, about 13 KB for Toronto. If the connection is not back yet, it tries again for up to 8.5 seconds. Numbers less than 10 seconds old are not downloaded again.

| File | What it does |
| --- | --- |
| `BikeWidget.java` | Draws the widget and handles unlocks and taps |
| `WidgetConfig.java` | Saves each widget's stations and last numbers, and holds the defaults |
| `Gbfs.java` | Reads GBFS versions 1, 2 and 3 |
| `Http.java` | Downloads the feeds |
| `StationPickerActivity.java` | The settings screen |
| `MainActivity.java` | The app's first screen |

To ship different default stations, edit the `DEFAULT_` values in `WidgetConfig.java`. Colours are in `res/values/styles.xml` and `res/values-night/colors.xml`.

## Build it yourself

You need JDK 17 or later and the Android SDK with platform 36. [Android Studio](https://developer.android.com/studio) includes both.

1. Download or clone this repository.
2. On the phone, turn on [USB debugging](https://developer.android.com/studio/debug/dev-options), then connect it to the computer and keep it unlocked.
3. Open the project in Android Studio and press **Run**. Or use a terminal:

   ```
   ./gradlew :app:assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

   On Windows, use `.\gradlew.bat`. Outside Android Studio, set `JAVA_HOME` to your JDK and `ANDROID_HOME` to your Android SDK.

A version you build is signed with your own key, so it cannot be installed over the downloaded one. Uninstall that first.

Run the tests with `./gradlew :app:testDebugUnitTest`.

### Release signing

`./gradlew :app:assembleRelease` signs the APK if a `keystore.properties` file in the project folder gives `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Git ignores that file and key files, so they stay out of the repository.

## Data and credits

Toronto station data comes from Bike Share Toronto through [City of Toronto Open Data](https://open.toronto.ca/dataset/bike-share-toronto/). Contains information licensed under the Open Government Licence – Toronto. Other systems have their own terms.

This is an independent project. It is not affiliated with Bike Share Toronto, the City of Toronto or any other operator.

## License

[MIT](LICENSE). You can use, change and share the code as long as you keep the copyright notice. The station data has its own terms, described above.
