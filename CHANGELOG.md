# Changelog

Semua perubahan penting MB Account dicatat di sini.
Format mengikuti [Keep a Changelog](https://keepachangelog.com/id/1.1.0/),
versi mengikuti [Semantic Versioning](https://semver.org/lang/id/).

## [Unreleased]

- Uji A/B memakai dua dari enam preset perangkat. Verifikasi profil dan injeksi saat dokumen mulai dimuat wajib berhasil sebelum uji IP. Lihat [rencana](docs/IMPLEMENTATION-PLAN.md).

- Target API 36 dan Build Tools 36.0.0. CI dua akun menguji compileSdk 36 dan memeriksa APK universal serta arm64.

## [1.5.4] - 2026-12-26

### Diperbaiki

- **Pull-to-refresh tidak lagi mencegat scroll halaman**: sebelumnya
  tarikan ke bawah di posisi mana pun dianggap pull-to-refresh, halaman
  reload dan kembali ke atas. Sekarang refresh hanya aktif bila halaman
  benar-benar di paling atas dan tidak ada area scroll di dalam halaman
  yang masih bisa digeser; scroll normal ke bawah halaman tidak
  terganggu.

## [1.5.3] - 2026-12-26

### Diperbaiki

- **Isolasi sesi tidak lagi bocor diam-diam**: bila System WebView tidak
  mendukung multi-profile, app menampilkan peringatan bahwa semua akun
  berbagi cookie & storage, dan "hapus data" satu akun tidak lagi
  menghapus cookie semua akun. Hapus data semua akun tetap bekerja.
- **Multi-select tidak lagi basi lintas filter**: akun yang tersembunyi
  pencarian/filter tag otomatis keluar dari seleksi, jadi hapus/clear
  batch tidak menyentuh akun yang tidak terlihat. "Pilih semua"
  membandingkan set akun, bukan jumlah.
- **Adblock**: unduhan daftar filter bersifat all-or-nothing dan status
  HTTP dicek, jadi unduhan parsial tidak lagi menimpa cache lengkap dan
  mengunci retry 7 hari dengan pemblokiran yang melemah diam-diam.
- Impor ekstensi `.xpi` langsung terpasang dengan normalisasi path
  (sudah ikut di APK 1.5.2, baru tercatat di changelog ini).

## [1.5.2] - 2026-12-26

### Diperbaiki

- Crash `NoSuchElementException: List is empty` saat daftar tab kosong
  sesaat: tab baru dibuat otomatis, tidak lagi force close.

## [1.5.1] - 2026-12-26

### Diperbaiki

- Profil developer GitHub sinkron realtime: avatar selalu termuat
  (jalur tanpa kuota API), profil di-refresh berkala saat Pengaturan
  terbuka dan retry otomatis bila API GitHub rate-limit.

## [1.5.0] - 2026-12-26

### Ditambahkan

- **Unduhan update bisa dijeda & dilanjutkan** (HTTP Range), tidak
  corrupt saat dilanjutkan.
- Update yang sudah terunduh tapi belum dipasang: tombol langsung
  **Pasang update**, tidak unduh ulang.
- File update corrupt terdeteksi (ukuran + package + versi), otomatis
  dihapus dan diunduh ulang sampai 2x retry.
- Setelah update berhasil terpasang, package APK lama otomatis dihapus.

## [1.4.0] - 2026-12-26

### Ditambahkan

- **Ekstensi Firefox (.xpi)**: impor file `.xpi`, content script JS/CSS
  dijalankan sebagai userscript di host yang cocok.

### Diperbaiki

- Video fullscreen landscape: custom view dipasang ke decor window
  (pola resmi WebView) + immersive mode, tidak lagi ikon play raksasa.
- Adblock: pola URL iklan tambahan.

## [1.3.0] - 2026-12-26

### Diperbaiki

- **Halaman modern tidak lagi kosong** (muse.ai, chat.z.ai, dan situs
  `100vh` lain): WebView sekarang memakai layout `MATCH_PARENT` eksplisit,
  terverifikasi di emulator KVM GitHub Actions.
- Console DevTools: hasil perintah terformat benar, ada perintah
  `help`, `clear`, `ua`, `url`, `title`, `reload`.

## [1.2.0] - 2026-12-26

### Ditambahkan

- **Ekstensi sendiri** (userscript): tambah JavaScript/CSS sendiri atau
  impor file `.js`, atur host yang cocok, aktif/nonaktif per ekstensi.
- Halaman otomatis menyesuaikan WebView: gambar/video/tabel tidak
  meluber, teks tidak membesar sendiri.

### Diperbaiki

- Iklan yang diproksi lewat domain situs sendiri (mis. web proxy)
  sekarang ikut terblokir, dan slot iklan sisa disembunyikan.
- Video fullscreen YouTube tampil benar dan berputar landscape.

## [1.1.0] - 2026-12-26

### Ditambahkan

- **Auto update agresif & proper**: cek tiap 1 menit saat app terbuka,
  jalur cadangan tanpa rate-limit API GitHub, dan error dibedakan dari
  "sudah versi terbaru".
- **Changelog Markdown** di dialog update: heading, **bold**, list,
  `code`, dan link ter-render rapi dan bisa di-scroll.

## [1.0.9] - 2026-12-26

### Diperbaiki

- Pull-to-refresh ditulis ulang dengan gesture sentuh langsung di WebView
  (tarik ke bawah di posisi atas halaman), indikator melingkar seperti Chrome.
- Halaman seperti muse.ai tampil kosong/hitam: mode gelapkan situs
  sekarang nonaktif secara default dan layout WebView kembali NORMAL.

## [1.0.8] - 2026-12-26

### Diperbaiki

- Force close saat membuka akun: pemulihan crash render process WebView,
  filter service worker dipasang setelah WebView pertama dan dijaga penuh,
  callback console tidak lagi memicu recomposition saat DevTools tertutup.
- Log crash terakhir tersimpan dan bisa disalin dari Pengaturan > Tentang.

## [1.0.7] - 2026-12-26

### Diperbaiki

- Adblock tidak lagi memblokir domain secara keseluruhan untuk aturan
  filter yang spesifik path/opsi (mis. googlevideo), dan domain CDN
  video dilindungi — video YouTube dan sejenisnya bisa diputar lagi.

## [1.0.6] - 2026-12-26

### Ditambahkan

- Update otomatis realtime di dalam app: cek rilis GitHub terbaru saat
  app dibuka dan tiap 15 menit, unduh APK sesuai ABI dengan progress,
  lalu pasang — tanpa keluar app. Bisa dimatikan di Pengaturan.
- Profil developer di Tentang, diambil langsung dari GitHub
  (avatar, bio, repo, followers).
- DevTools bawaan: Console, Cookies otomatis dari profil akun
  (termasuk HttpOnly, parsing proper, salin JSON, set/hapus cookie), Info.
- WebView modern: viewport responsif, pull-to-refresh, User Agent
  5 preset + custom, toggle Adblock di menu browser.

## [1.0.5] - 2026-12-26

### Ditambahkan

- DevTools bawaan di menu browser: Console (log + eksekusi JavaScript),
  Cookies (diambil otomatis dari profil akun termasuk HttpOnly, parsing
  proper, salin header/JSON, set & hapus cookie), dan Info
  (URL, User Agent, storage, DOM).

## [1.0.4] - 2026-12-26

### Ditambahkan

- WebView modern: viewport responsif + text autosizing (halaman menyesuaikan
  layar), pre-raster, pemulihan crash render process, header
  X-Requested-With disembunyikan, adblock juga memfilter service worker.
- Toggle Adblock cepat di menu browser (selain di Pengaturan).

### Diperbaiki

- Adblock tidak lagi menyuntikkan CSS kosmetik yang bisa merusak layout
  halaman; pemblokiran jaringan uBlock Origin tetap penuh.

## [1.0.3] - 2026-12-26

### Ditambahkan

- User Agent bisa diganti di Pengaturan: 5 preset siap pakai
  (iPhone iOS 18, Android, Mozilla Firefox, Brave, Microsoft Edge)
  plus kolom Custom.

### Diperbaiki

- Adblock tidak lagi memblokir aset first-party situs yang sedang dibuka,
  yang sebelumnya bisa membuat halaman tidak ter-render dengan benar.

## [1.0.2] - 2026-12-26

### Ditambahkan

- Pull-to-refresh di browser: tarik halaman ke bawah untuk memuat ulang,
  seperti Chrome/Brave.

## [1.0.1] - 2026-12-26

### Diperbaiki

- Bottom sheet (tambah/edit akun, tab, menu browser, bookmark/riwayat,
  ganti akun) tidak muncul: state sheet sekarang memakai `enabledValues`
  Hidden+Expanded sesuai API Material 3 terbaru.
- Tombol back di Pengaturan sekarang kembali ke layar sebelumnya,
  bukan keluar aplikasi. Back saat mode seleksi akun membatalkan seleksi.
- Header Pengaturan tidak lagi tertutup status bar.

## [1.0.0] - 2026-12-26

### Ditambahkan

- Akun tanpa limit: tambah satu / banyak sekaligus, edit, duplikat, pin, tag,
  cari, urut, tampilan list/grid.
- Isolasi sesi per akun (cookie, storage, cache, service worker terpisah)
  memakai AndroidX WebKit multi-profile.
- Browser per akun: omnibox yang me-resolve alamat vs pencarian seperti
  Chrome/Brave, default Google, tab, bookmark, riwayat, unduhan,
  cari di halaman, mode desktop, menu konteks tautan/gambar.
- Multi-select dengan pilih semua: hapus akun, bersihkan cache, dan hapus
  data secara batch.
- Pengaturan lengkap: tema terang/gelap/sistem, warna dinamis, mesin pencari,
  JavaScript, cookie, ukuran teks, kunci aplikasi, proteksi layar,
  ekspor/impor akun.
- Adblock bawaan aktif secara default dengan daftar filter uBlock Origin
  (uAssets) + EasyList/EasyPrivacy terbaru, diperbarui otomatis tiap minggu
  dan bisa diperbarui manual dari Pengaturan.
- Redirect tautan ke aplikasi lain (Telegram, WhatsApp, Instagram, dll)
  seperti browser biasa, dengan pengaturan
  "Nonaktifkan Redirect ke App Secara Otomatis" untuk memblokirnya.
- Splash screen animasi, Material 3 Expressive, transisi spring yang smooth.
- Rilis otomatis via GitHub Actions: APK per-ABI (armeabi-v7a, arm64-v8a,
  x86, x86_64) + universal + AAB, ter-signing V2/V3/V4, R8 full mode,
  build tanpa warning (warning = error).
