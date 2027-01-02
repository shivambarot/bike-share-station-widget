# Bike Share Toronto Widget (unofficial)

An Android home screen widget for **Bike Share Toronto**. It shows how many **bikes** and **docks** are available at the Toronto stations you choose, and updates every time you unlock your phone.

It works with BIXI in Montréal and Citi Bike in New York too. This is an independent project, not an official app of any of them.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/toronto-dark.png">
  <img src="docs/toronto-light.png" width="420" alt="Widget listing Union Station, City Hall and Ferry Terminal, each with its number of available bikes and docks">
</picture>

It starts with Union Station, City Hall and the Ferry Terminal, and you can change them in the app.

## Features

- Shows one to six stations per widget. You can add several widgets, each with its own stations.
- Updates when you unlock the phone, or when you tap the widget.
- Can be made small for one or two stations, and adjusts its text and layout to the size you choose.
- Lets you rename stations on the widget, for example to shorten them.
- Follows the phone's light or dark theme, in dark blue or off-white.
- Keeps the last numbers and says "Offline" when there is no connection.
- Has no account, ads, tracking or API key. It only contacts the bike share system of the city you choose.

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

<img src="docs/choose-stations.png" width="270" alt="Settings screen with a choice of three cities, the chosen stations with Rename and remove buttons, and a search for more">

Open the app and tap **Change stations**. On Android 12 or later you can also touch and hold the widget and choose its settings.

- **City:** choose Toronto, Montréal or New York.
- **Add:** search by street or place, and tap a station.
- **Remove:** tap ✕. To swap a station, remove it and add another.
- **Rename:** changes only the name you see on the widget. It stays the same station.
- Tap **Save** when you are done.

### Cities

| City | System | Light | Dark | Data per update |
| --- | --- | --- | --- | --- |
| Toronto | Bike Share Toronto | <img src="docs/toronto-light.png" width="230" alt="Toronto widget, light"> | <img src="docs/toronto-dark.png" width="230" alt="Toronto widget, dark"> | about 13 KB |
| Montréal | BIXI | <img src="docs/montreal-light.png" width="230" alt="Montréal widget, light"> | <img src="docs/montreal-dark.png" width="230" alt="Montréal widget, dark"> | about 70 KB, more in summer |
| New York | Citi Bike | <img src="docs/newyork-light.png" width="230" alt="New York widget, light"> | <img src="docs/newyork-dark.png" width="230" alt="New York widget, dark"> | about 1 MB |

New York uses much more data because its system only offers one large, uncompressed file for all stations. Keep that in mind on a limited mobile plan.

### Make it smaller

<img src="docs/small.png" width="200" alt="Small widget with one station, showing its bikes and docks below its name">

Touch and hold the widget, then drag its edges. With one or two stations it can be very small. If a widget is too small for all its stations, it shows as many as fit and says how many are hidden.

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
| `City.java` | The cities people can choose, with their data addresses and example stations |
| `WidgetConfig.java` | Saves each widget's stations and last numbers |
| `WidgetSize.java` | Works out the layout and text sizes that fit a widget |
| `Gbfs.java` | Reads GBFS versions 1, 2 and 3 |
| `Http.java` | Downloads the feeds |
| `StationPickerActivity.java` | The settings screen |
| `MainActivity.java` | The app's first screen |

To add a city, add an entry to `City.java`. Any system that publishes [GBFS](https://gbfs.org), the open format many bike share systems use, should work if it does not need an API key. MobilityData keeps a [list of systems](https://github.com/MobilityData/gbfs/blob/master/systems.csv) with their addresses. Colours are in `res/values/styles.xml` and `res/values-night/colors.xml`.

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

Toronto station data comes from Bike Share Toronto through [City of Toronto Open Data](https://open.toronto.ca/dataset/bike-share-toronto/). Contains information licensed under the Open Government Licence – Toronto. Montréal data comes from [BIXI](https://bixi.com/en/open-data/) and New York data from [Citi Bike](https://citibikenyc.com/system-data), under their own terms.

This is an independent project. It is not affiliated with Bike Share Toronto, the City of Toronto, BIXI, Citi Bike or any other operator.

## License

[MIT](LICENSE). You can use, change and share the code as long as you keep the copyright notice. The station data has its own terms, described above.
