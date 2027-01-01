<div align="center">

<img src="docs/assets/inknest.svg" width="80" height="80" alt="">

# InkNest

**An offline Android launcher for E-Ink readers**

Pick up where you left off in KOReader, right from your Home screen.

[![Latest release](https://img.shields.io/github/v/release/2techy/inknest?label=InkNest&color=385A78)](https://github.com/2techy/inknest/releases/latest)
[![Android 8.0 or later](https://img.shields.io/badge/Android-8.0%2B-385A78)](docs/en/setup.md)
[![CI](https://github.com/2techy/inknest/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/2techy/inknest/actions/workflows/ci.yml)
[![MIT license](https://img.shields.io/badge/License-MIT-385A78)](LICENSE)

[**Download APK**](https://github.com/2techy/inknest/releases/latest) · [Get started](docs/en/setup.md) · [Documentation](docs/en/README.md) · [Tiếng Việt](docs/vi/README.md)

</div>

<p align="center">
  <a href="docs/assets/screenshots/home.png"><img src="docs/assets/screenshots/home.png" width="31%" alt="Home with the current book, reading calendar and pinned apps"></a>
  &nbsp;
  <a href="docs/assets/screenshots/library.png"><img src="docs/assets/screenshots/library.png" width="31%" alt="Library with book covers, authors and reading progress"></a>
  &nbsp;
  <a href="docs/assets/screenshots/statistics.png"><img src="docs/assets/screenshots/statistics.png" width="31%" alt="Statistics with reading time, monthly trends and an activity calendar"></a>
</p>

<details>
<summary>See apps, book and day details, settings and updates</summary>

<p align="center">
  <a href="docs/assets/screenshots/apps.png"><img src="docs/assets/screenshots/apps.png" width="31%" alt="Pinned and installed apps"></a>
  &nbsp;
  <a href="docs/assets/screenshots/book-details.png"><img src="docs/assets/screenshots/book-details.png" width="31%" alt="Reading progress and history for Walden"></a>
  &nbsp;
  <a href="docs/assets/screenshots/day-details.png"><img src="docs/assets/screenshots/day-details.png" width="31%" alt="Books, pages and time recorded on a selected day"></a>
</p>

<p align="center">
  <a href="docs/assets/screenshots/settings.png"><img src="docs/assets/screenshots/settings.png" width="31%" alt="Reading, appearance and launcher settings"></a>
  &nbsp;
  <a href="docs/assets/screenshots/app-updates.png"><img src="docs/assets/screenshots/app-updates.png" width="31%" alt="App updates and release notes"></a>
</p>

</details>

<sub>Captured in grayscale on an Android 14 emulator with sample covers and synthetic reading data.</sub>

## Make it your Home screen

**Pick up where you left off.** Home shows your current book and progress alongside a clock, reading activity and pinned apps. Tap the book to continue in KOReader.

**Find the next book.** Browse [your library](docs/en/library.md) by cover, author or series across multiple folders. Filter by reading status or open a series to see its books in reading order.

**Look back at your reading.** The [activity calendar](docs/en/statistics.md) shows when you read. Select a day to see which books you read, how long you read and how many pages KOReader recorded.

**Choose what fits your screen.** Grayscale keeps the interface, covers and icons monochrome. Color brings back the original artwork with ink-blue accents. Both modes use static transitions and support English and Vietnamese offline.

## Getting started

You need **Android 8.0 or later**. You can use apps and pinned shortcuts right away. Install KOReader separately to open books and bring in your reading history.

1. Download `InkNest-<version>.apk` from [GitHub Releases](https://github.com/2techy/inknest/releases/latest) and install it.
2. Open InkNest and choose **Grayscale** or **Color**. Choose **Skip setup** to explore first.
3. Open a book in KOReader once. In InkNest, go to **Settings → Reading & data**, select KOReader and choose its data folder and your book folders.
4. Refresh your library. To make InkNest your default Home app, go to **Settings → Launcher**.

[Setup and permissions](docs/en/setup.md) · [Supported book formats](docs/en/library.md) · [Hướng dẫn cài đặt](docs/vi/setup.md)

### Compatibility

InkNest reads KOReader data from primary internal storage through Android’s folder picker. InkNest never writes back to your books or KOReader data. SD cards, cloud providers, network sync and device-specific display refresh controls are currently unsupported.

InkNest is in active development. Upgrades may rebuild the local reading cache, and compatibility across releases is not guaranteed. Development devices include the iReader Tango 2 and Samsung Galaxy S25 Ultra. Contrast and ghosting still need [testing on physical E-Ink displays](docs/en/reliability.md).

## Build and contribute

InkNest uses Kotlin, Jetpack Compose, Room and DataStore. To build the debug APK, install **JDK 21** and **Android SDK Platform 37**, then run the Gradle wrapper from the repository root.

| Windows PowerShell | macOS / Linux |
| --- | --- |
| `.\gradlew.bat :app:assembleDebug` | `bash ./gradlew :app:assembleDebug` |

The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The debug app uses `dev.twotechy.inknest.debug` so you can install it alongside the release app.

[Development guide](docs/en/development.md) · [Architecture](docs/en/architecture.md) · [Contributing](CONTRIBUTING.md) · [All guides](docs/en/README.md)

---

Created by [2Techy](https://2techy.dev) · [MIT license](LICENSE) · [Third-party notices](app/src/main/assets/licenses)
