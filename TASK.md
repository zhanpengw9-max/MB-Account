# MB Account — Task

> App: **MB Account** · Package: `app.mb.account` · About: **Xbibz Official Technology ID**

## Prototipe lingkungan Android

- [x] Model lingkungan, enam preset, generator skrip, kode unit test dan integrasi halaman uji A/B.
- [ ] Jalankan CI dan [uji Xiaomi](docs/FEASIBILITY-TEST.md), lalu lanjutkan [tahap 2–4](docs/IMPLEMENTATION-PLAN.md).

## Verifikasi Xiaomi

- [ ] Cocokkan SHA-256 di perangkat, uji APK universal lalu arm64 dari build yang sama, catat hasil instalasi via ADB dan penginstal sistem.

## Selesai

- [x] Riset versi terbaru (26 Des 2026): Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0,
      Compose BOM 2026.12.00 (Material 3 1.5.0 Expressive), AndroidX WebKit 1.18.0
- [x] Riset isolasi sesi: AndroidX WebKit multi-profile (`ProfileStore` +
      `WebViewCompat.setProfile`) — cookie, storage, cache, service worker
      terpisah per akun

## Berjalan

- [x] Desain fitur + tema (hitam–merah dari ikon, tidak norak, teks seperlunya)
- [x] Splash screen dinamis: logo spring-in, orbit ring berputar, glow
      bernafas, garis loading menyapu, tap untuk skip
- [ ] Kode Kotlin native + Jetpack Compose + Material 3 Expressive
  - [ ] Akun tanpa limit: tambah, edit, duplikat, pin, tag, cari, urut, grid/list
  - [ ] Tambah banyak akun sekaligus
  - [ ] Multi-select: select all, invert, batch delete, batch clear cache, batch clear data
  - [ ] Browser per akun: omnibox resolve URL/search ala Chrome/Brave
  - [ ] Tab per akun, bookmark, riwayat, unduhan, cari di halaman
  - [ ] Upload file, izin web, fullscreen video, popup jadi tab, menu konteks
  - [x] Pengaturan: tema, mesin pencari, JavaScript, cookie, desktop, dark web,
        adblock uBlock Origin (default aktif, filter terbaru), zoom,
        kunci aplikasi, proteksi layar
  - [x] Redirect tautan ke app (Telegram, WhatsApp, dll) +
        pengaturan "Nonaktifkan Redirect ke App Secara Otomatis" 
  - [ ] Hapus cache / hapus data per akun + semua akun
  - [ ] Ekspor / impor daftar akun (JSON, tanpa cookie)
  - [ ] Animasi + transisi smooth (MotionScheme Expressive, predictive back)
- [ ] Ikon MB (adaptive + monochrome + splash)
- [ ] Signing release (keystore di GitHub Secrets, bukan di repo)
- [ ] Repo GitHub publik: deskripsi + topics biar gampang ditemukan developer
- [ ] README 3 bahasa: Indonesia, English, 中文
- [ ] GitHub Actions: build release (minify + shrink + R8 full) →
      otomatis upload APK/AAB + changelog + versi ke GitHub Releases
- [ ] Build hijau di Actions, verifikasi APK release ter-signing
- [ ] Rilis v1.0.0

## Catatan

- Default halaman akun baru: Google (`https://www.google.com`)
- Isolasi penuh butuh System WebView yang mendukung `MULTI_PROFILE`;
  app menampilkan statusnya di Pengaturan → Tentang.
- Jangan commit keystore / password / token. Lihat `AGENTS.md`.
