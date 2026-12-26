<div align="center">

<img src="docs/icon.png" width="128" alt="MB Account" />

# MB Account

**A multi-account Android browser with no account limit.**

[![Release](https://github.com/XbibzOfficial777/MB-Account/actions/workflows/release.yml/badge.svg)](https://github.com/XbibzOfficial777/MB-Account/actions/workflows/release.yml)
[![Latest Release](https://img.shields.io/github/v/release/XbibzOfficial777/MB-Account?style=flat-square&color=E1061B&label=release)](https://github.com/XbibzOfficial777/MB-Account/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/XbibzOfficial777/MB-Account/total?style=flat-square&color=17171A&label=downloads)](https://github.com/XbibzOfficial777/MB-Account/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](LICENSE)
[![Stars](https://img.shields.io/github/stars/XbibzOfficial777/MB-Account?style=flat-square&color=E1061B)](https://github.com/XbibzOfficial777/MB-Account/stargazers)
[![Forks](https://img.shields.io/github/forks/XbibzOfficial777/MB-Account?style=flat-square)](https://github.com/XbibzOfficial777/MB-Account/network/members)
[![Issues](https://img.shields.io/github/issues/XbibzOfficial777/MB-Account?style=flat-square)](https://github.com/XbibzOfficial777/MB-Account/issues)
[![Last Commit](https://img.shields.io/github/last-commit/XbibzOfficial777/MB-Account?style=flat-square)](https://github.com/XbibzOfficial777/MB-Account/commits/main)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.13-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Material 3 Expressive](https://img.shields.io/badge/Material%203-Expressive-E1061B?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com)
[![Gradle](https://img.shields.io/badge/Gradle-9.9.4-02303A?style=for-the-badge&logo=gradle&logoColor=white)](https://gradle.org)
[![GitHub Actions](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](https://github.com/XbibzOfficial777/MB-Account/actions)

[🇬🇧 English](README.md) · [🇮🇩 Bahasa Indonesia](README.id.md) · [🇨🇳 中文](README.zh-CN.md)

[**⬇️ Download APK**](https://github.com/XbibzOfficial777/MB-Account/releases/latest)

<img src="docs/social-preview.png" width="820" alt="MB Account" />

</div>

---

## About

**MB Account** uses named WebView profiles for web accounts. The legacy browser can fall back to shared storage if binding fails. See the [audit](docs/AUDIT.md). Use test accounts only.

On `feasibility/dual-account`, the [A/B probe](docs/FEASIBILITY-TEST.md) uses two fixed configurations from six device presets. It requires separate data directories, verified profiles and document-start injection. Proxy checks cover only the IP test page. JavaScript cannot change TLS or sensors. WebRTC may expose your IP. There is no VPN/TUN protection. See the [implementation plan](docs/IMPLEMENTATION-PLAN.md).

Built with **Kotlin + Jetpack Compose + Material 3 Expressive**, a black-and-red
theme taken from its icon, smooth spring animations and an animated splash
screen. Lightweight by design: few dependencies, R8 full-mode shrinking.

> Package: `app.mb.account` · Developer: **Xbibz Official Technology ID**

## Features

### Accounts
- ♾️ **No limit** — add one, or **many at once** (e.g. `Account 1` … `Account 100`)
- Edit, duplicate, pin, tag, color, search, sort (recent / name / newest)
- List / grid layouts, temporary accounts (data wiped when the browser closes)
- **Multi-select + Select all**: batch delete, batch clear cache, batch clear data
- Export / import account lists (JSON, never cookies)

### Per-account browser
- 🔍 **Smart omnibox** like Chrome/Brave: type a domain to open it,
  type words to search. Default start page is **Google**
- Address suggestions from that account's own bookmarks and history
- Tabs per account, bookmarks, history, downloads, find in page
- File uploads, camera/mic/location permissions, fullscreen video,
  popups open as tabs, link & image context menus
- Desktop mode, darken websites, text size
- 🛡️ **Built-in adblock, on by default** — latest
  [uBlock Origin](https://github.com/gorhill/uBlock) filter lists (uAssets) +
  EasyList/EasyPrivacy, auto-updated
- 🔗 Link redirects to other apps (Telegram, WhatsApp, Instagram, …),
  can be blocked via **Settings → Disable Automatic App Redirects**
- Quick account switching without leaving the browser
- Open links from other apps → pick the target account

### Security & privacy
- 🔐 Per-account WebView profile isolation (AndroidX WebKit multi-profile)
- App lock (fingerprint / PIN), screenshot protection
- Cloud backup disabled — sessions never leave the device
- Clear cache / clear data per account or for all accounts

### Settings
System/light/dark theme · dynamic color · search engine
(Google/Bing/DuckDuckGo/Brave) · start page · JavaScript · cookies ·
third-party cookies · and more.

## Download

Signed release APKs live on
[**GitHub Releases**](https://github.com/XbibzOfficial777/MB-Account/releases/latest).
Requires Android 8.0 (API 26) or newer. Full session isolation needs a modern
System WebView with multi-profile support (standard on current devices);
check **Settings → About → Session isolation**.

## Tech Stack

| Component | Version |
|---|---|
| Kotlin | 2.5.0 |
| Jetpack Compose | BOM 2026.12.00 (UI 1.13.1) |
| Material 3 Expressive | 1.5.0 |
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| Gradle | 9.9.4 |
| AndroidX WebKit | 1.18.0 |
| compileSdk / targetSdk / minSdk | 37.1 / 36 / 26 |
| JDK | 21 |

## Architecture

One module, no heavy libraries. A single `Store` holds state (DataStore +
JSON), `BrowserSession` manages per-tab WebViews with an LRU cap, and
`Profiles` owns isolation.

```
app/src/main/java/app/mb/account/
├── MainActivity.kt          # navigation, splash, app lock, link intents
├── data/
│   ├── Models.kt            # Account, Tab, Bookmark, History, Settings
│   ├── Store.kt             # state + DataStore persistence
│   └── UrlResolver.kt       # omnibox: address vs search
├── browser/
│   ├── Profiles.kt          # per-account WebView profiles, clear cache/data
│   ├── BrowserSession.kt    # WebViews, callbacks, downloads, popups
│   ├── BrowserScreen.kt     # omnibox, toolbar, tabs, find-in-page
│   ├── BrowserSheets.kt     # tabs, menu, bookmarks/history, switcher
│   └── BrowserDialogs.kt    # JS, auth, SSL, geolocation dialogs
└── ui/
    ├── Theme.kt             # Material 3 Expressive, black & red
    ├── SplashScreen.kt      # animated splash
    ├── AccountsScreen.kt    # account list + batch multi-select
    ├── AccountEditor.kt     # add / edit / add many
    ├── SettingsScreen.kt    # settings + about
    └── AppLock.kt           # biometric / PIN
```

## Build

Requires JDK 21 and Android SDK Platform 37.1 + Build-Tools 36.0.0.

Run from the root of this branch.

```bash
./gradlew :app:testDebugUnitTest   # unit tests
./gradlew :app:assembleDebug       # debug APK
```

Official builds run on **GitHub Actions** — see
[`.github/workflows/release.yml`](.github/workflows/release.yml).

## Signing & Automated Releases

Releases are built and published automatically by GitHub Actions on every
push to `main` or a `vX.Y.Z` tag: unit tests → release build (minify +
shrink resources + **R8 full mode**, signed) → signature verification →
**per-ABI APKs (armeabi-v7a, arm64-v8a, x86, x86_64) + universal APK + AAB + SHA-256 + changelog** uploaded to GitHub Releases. Signing uses **V2 + V3 + V4** schemes (no V1), and the build is kept **warning-free** (`allWarningsAsErrors`).

The signing key lives in **GitHub Secrets**, never in the repo.
Four secrets are required:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | keystore file (`.jks`) as single-line base64 |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias, e.g. `mbaccount` |
| `KEY_PASSWORD` | key password |

Create your own keystore (Linux/macOS/Termux):

```bash
keytool -genkeypair -v -keystore mb-account.jks -alias mbaccount \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Xbibz Official Technology ID, O=Xbibz Official Technology ID, C=ID"

base64 -w0 mb-account.jks > keystore.b64   # KEYSTORE_BASE64 comes from this file
```

Then fill all four under **Settings → Secrets and variables → Actions** in
this repo. Keep `mb-account.jks` and its passwords safe — the same key is
required for future updates.

Version comes from `gradle.properties` (`appVersion`, `appVersionCode`) or a
`vX.Y.Z` tag. Release notes are taken from [`CHANGELOG.md`](CHANGELOG.md).

## Privacy

MB Account has no server, no MB account, no analytics. Everything (account
list, bookmarks, history, sessions) stays on your device. Account export
contains metadata only — never cookies or passwords.

## Contributing

See [`CONTRIBUTING.md`](CONTRIBUTING.md) and [`AGENTS.md`](AGENTS.md).
Bugs and feature requests go to [Issues](https://github.com/XbibzOfficial777/MB-Account/issues).
Security reports: see [`SECURITY.md`](SECURITY.md).

## License

[MIT](LICENSE) © 2026 **Xbibz Official Technology ID**

<div align="center">

**MB Account** · `app.mb.account` · Xbibz Official Technology ID

</div>
