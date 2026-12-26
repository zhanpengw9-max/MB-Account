<div align="center">

<img src="docs/icon.png" width="128" alt="MB Account" />

# MB Account

**Browser multi-akun untuk Android — akun tanpa limit, sesi terpisah total.**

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

## Tentang

**MB Account** adalah aplikasi Android native untuk mengelola banyak akun web
dalam satu tempat. Setiap akun punya sesi browser sendiri yang **terisolasi
penuh** — cookie, local/session storage, IndexedDB, cache, dan service worker
tidak pernah tercampur antar akun. Login akun A tidak akan mengganggu akun B,
sebanyak apa pun akunmu.

Dibangun dengan **Kotlin + Jetpack Compose + Material 3 Expressive**, tema
hitam–merah dari ikonnya, animasi spring yang smooth, dan splash screen
dinamis. Ringan: dependensi sengaja sedikit, release di-shrink R8 full mode.

> Package: `app.mb.account` · Developer: **Xbibz Official Technology ID**

## Fitur

### Akun
- ♾️ **Tanpa limit** — tambah satu, atau **banyak sekaligus** (mis. `Akun 1` s.d. `Akun 100`)
- Edit, duplikat, pin, tag, warna, cari, urut (terakhir dibuka / nama / terbaru)
- Tampilan list / grid, akun sementara (data dihapus saat browser ditutup)
- **Multi-select + Pilih semua**: hapus akun, bersihkan cache, hapus data — **batch**
- Ekspor / impor daftar akun (JSON, tanpa cookie)

### Browser per akun
- 🔍 **Omnibox pintar** ala Chrome/Brave: ketik domain langsung dibuka,
  ketik kata jadi pencarian. Default halaman awal **Google**
- Saran alamat dari bookmark & riwayat akun itu sendiri
- Tab per akun, bookmark, riwayat, unduhan, cari di halaman
- Upload file, izin kamera/mikrofon/lokasi, video fullscreen,
  popup jadi tab baru, menu konteks tautan & gambar
- Mode desktop, gelapkan situs, ukuran teks
- 🛡️ **Adblock bawaan, aktif secara default** — daftar filter
  [uBlock Origin](https://github.com/gorhill/uBlock) (uAssets) +
  EasyList/EasyPrivacy versi terbaru, diperbarui otomatis
- 🔗 Redirect tautan ke app lain (Telegram, WhatsApp, Instagram, dll),
  bisa dimatikan lewat **Pengaturan → Nonaktifkan Redirect ke App Secara Otomatis**
- Ganti akun cepat tanpa keluar dari browser
- Buka tautan dari aplikasi lain → pilih akun tujuan

### Keamanan & privasi
- 🔐 Isolasi profil WebView per akun (AndroidX WebKit multi-profile)
- Kunci aplikasi (sidik jari / PIN), proteksi screenshot
- Backup cloud dimatikan — sesi tidak keluar dari perangkat
- Hapus cache / hapus data per akun atau semua akun

### Pengaturan
Tema sistem/terang/gelap · warna dinamis · mesin pencari
(Google/Bing/DuckDuckGo/Brave) · halaman awal · JavaScript · cookie ·
cookie pihak ketiga · dan lainnya.

## Download

APK release ter-signing ada di
[**GitHub Releases**](https://github.com/XbibzOfficial777/MB-Account/releases/latest).
Butuh Android 8.0 (API 26) ke atas. Isolasi sesi penuh membutuhkan System
WebView modern yang mendukung multi-profile (umum di perangkat saat ini);
statusnya bisa dicek di **Pengaturan → Tentang → Isolasi sesi**.

## Tech Stack

| Komponen | Versi |
|---|---|
| Kotlin | 2.5.0 |
| Jetpack Compose | BOM 2026.12.00 (UI 1.13.1) |
| Material 3 Expressive | 1.5.0 |
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| Gradle | 9.9.4 |
| AndroidX WebKit | 1.18.0 |
| compileSdk / targetSdk / minSdk | 37.1 / 36 / 26 |
| JDK | 21 |

## Arsitektur

Satu modul, tanpa library berat. State tunggal di `Store` (DataStore + JSON),
WebView per tab dikelola `BrowserSession` dengan LRU, isolasi di `Profiles`.

```
app/src/main/java/app/mb/account/
├── MainActivity.kt          # navigasi, splash, kunci app, intent tautan
├── data/
│   ├── Models.kt            # Account, Tab, Bookmark, History, Settings
│   ├── Store.kt             # state + persistensi DataStore
│   └── UrlResolver.kt       # omnibox: alamat vs pencarian
├── browser/
│   ├── Profiles.kt          # profil WebView per akun + clear cache/data
│   ├── BrowserSession.kt    # WebView, callback, unduhan, popup
│   ├── BrowserScreen.kt     # omnibox, toolbar, tab, find-in-page
│   ├── BrowserSheets.kt     # tab, menu, bookmark/riwayat, ganti akun
│   └── BrowserDialogs.kt    # dialog JS, auth, SSL, lokasi
└── ui/
    ├── Theme.kt             # Material 3 Expressive, hitam–merah
    ├── SplashScreen.kt      # splash animasi
    ├── AccountsScreen.kt    # daftar akun + multi-select batch
    ├── AccountEditor.kt     # tambah/edit/tambah banyak
    ├── SettingsScreen.kt    # pengaturan + tentang
    └── AppLock.kt           # biometrik / PIN
```

## Build

Butuh JDK 21 dan Android SDK Platform 37.1 + Build-Tools 36.0.0.

```bash
git clone https://github.com/XbibzOfficial777/MB-Account.git
cd MB-Account
./gradlew :app:testDebugUnitTest   # unit test
./gradlew :app:assembleDebug       # APK debug
```

Build resmi berjalan di **GitHub Actions** — lihat
[`.github/workflows/release.yml`](.github/workflows/release.yml).

## Signing & Rilis Otomatis

Release di-build dan diterbitkan otomatis oleh GitHub Actions setiap push ke
`main` atau tag `vX.Y.Z`: unit test → build release (minify + shrink
resources + **R8 full mode**, ter-signing) → verifikasi tanda tangan →
upload **APK per-ABI (armeabi-v7a, arm64-v8a, x86, x86_64) + universal + AAB + SHA-256 + changelog** ke GitHub Releases. Signing memakai skema **V2 + V3 + V4** (tanpa V1), dan build dijaga **tanpa warning** (`allWarningsAsErrors`).

Signing key disimpan sebagai **GitHub Secrets**, tidak pernah di repo.
Empat secret yang dibutuhkan:

| Secret | Isi |
|---|---|
| `KEYSTORE_BASE64` | file keystore (`.jks`) dalam base64 satu baris |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | alias key, mis. `mbaccount` |
| `KEY_PASSWORD` | password key |

Buat keystore sendiri (Linux/macOS/Termux):

```bash
keytool -genkeypair -v -keystore mb-account.jks -alias mbaccount \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Xbibz Official Technology ID, O=Xbibz Official Technology ID, C=ID"

base64 -w0 mb-account.jks > keystore.b64   # isi KEYSTORE_BASE64 dari file ini
```

Lalu isi keempatnya di **Settings → Secrets and variables → Actions** repo
ini. Simpan `mb-account.jks` dan password-nya baik-baik — key yang sama
wajib dipakai untuk update berikutnya.

Versi diatur di `gradle.properties` (`appVersion`, `appVersionCode`) atau
lewat tag `vX.Y.Z`. Changelog rilis diambil dari [`CHANGELOG.md`](CHANGELOG.md).

## Privasi

MB Account tidak punya server, tidak ada akun MB, tidak ada analitik.
Semua data (daftar akun, bookmark, riwayat, sesi) hanya ada di perangkatmu.
Ekspor akun hanya berisi metadata — tidak pernah cookie atau kata sandi.

## Kontribusi

Baca [`CONTRIBUTING.md`](CONTRIBUTING.md) dan [`AGENTS.md`](AGENTS.md).
Bug dan usulan fitur lewat [Issues](https://github.com/XbibzOfficial777/MB-Account/issues).
Celah keamanan: lihat [`SECURITY.md`](SECURITY.md).

## Lisensi

[MIT](LICENSE) © 2026 **Xbibz Official Technology ID**

<div align="center">

**MB Account** · `app.mb.account` · Xbibz Official Technology ID

</div>
