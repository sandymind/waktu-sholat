# CLAUDE.md — Konteks project

Aplikasi Android **Waktu Sholat: Azan & Zikir** (Sandy Mind, Palu): jadwal sholat offline, azan tepat waktu, zikir & tasbih, kiblat. Native Kotlin, paket `com.sandymind.waktusholat`, minimal Android 8.0 (API 26), target API 36.

Komunikasi dengan pemilik project dalam **Bahasa Indonesia**.

## Tautan utama

- **PRD:** https://claude.ai/artifact/UWAE6hobwkKaLDmCXt2ony
- **Mockup UI (versi 1.4.8 + usulan 1.4.9/1.5):** https://claude.ai/artifact/EpgMkkpWxQCNAt5THiteja
- **Progres & langkah berikutnya:** [docs/progress.md](docs/progress.md)
- **Daftar usulan fitur dari penguji:** [future-update.txt](future-update.txt)
- **Panduan rilis Play Store:** [play-store/PANDUAN-PLAY-STORE.md](play-store/PANDUAN-PLAY-STORE.md) (teks toko ID; English di `play-store/LISTING-EN.md`)

## Keputusan produk

- **Azan tepat waktu adalah fitur nomor satu.** Perubahan yang berisiko membuat azan terlambat/tidak berbunyi tidak dirilis.
- **Offline, ringan, privat:** jadwal dihitung di HP, tanpa akun, tanpa pengumpulan data. Lokasi hanya diproses di HP. Data safety di Play Console = "tidak mengumpulkan data"; fitur yang mengubah ini (iklan, Firebase di rilis) wajib memperbarui Data safety + kebijakan privasi.
- **Gratis, tanpa iklan** (model bisnis belum diputuskan: tetap gratis / iklan / Pro via Play Billing).
- **Metode Kemenag RI:** Subuh 20°, Isya 18°, Ashar Syafi'i, ihtiyat 2 menit, Imsak = Subuh − 10 menit. Pengguna bisa koreksi menit per waktu dan koreksi tanggal Hijriah ±hari.
- **Konten keagamaan:** dalil zikir dan faedah harus bersumber jelas dan ditinjau sebelum rilis. Rekaman azan wajib punya izin pakai (sumber dicatat di `audio-sumber/SUMBER.txt`; muazin `azan.mp3` belum tercatat).
- **Bahasa:** Indonesia (`values/`), English (`values-en/`), Basa Kaili (`values-b+lew/`, baru sebagian). Bahasa dipilih di dalam aplikasi (`Lang.kt`), jadi split bahasa AAB dimatikan.

## Keputusan desain

- Warna terang / gelap (`res/values/values.xml`, `res/values-night/values.xml`):
  - header `green_dark` `#0B5D3B` / `#0A3A26` · tombol `green` `#138A57` / `#23A36B` · baris aktif `green_light` `#E3F4EC` / `#1D3A2D`
  - bg `#F6F8F7` / `#0E1411` · card `#FFFFFF` / `#18211C` · text `#1C2B24` / `#E4EDE8` · muted `#5E6E66` / `#9DAEA5` · teks aksen `#0B5D3B` / `#6BD4A0`
  - peringatan: bg `#FFF6E0` / `#35290D`, border `#F0C36D` / `#8C6A1C`, teks `#6B4A00` / `#F3D38A`
- Pola layar: header hijau tua + isi di lembar `bg` dengan sudut atas membulat; daftar jadwal di satu kartu, waktu berikutnya disorot.
- Tema: Default (terang siang, gelap setelah Maghrib), System, Light, Dark (`ThemeMode.kt`).
- Catatan kontras: teks putih di atas `#138A57` sekitar 4.4:1 (sedikit di bawah 4.5:1); mockup memakai `#0F7A4C` untuk tombol terang.

## Keputusan teknis

- **Tanpa library pihak ketiga di versi rilis**, Android View biasa (tanpa Compose). Satu Activity per layar: `MainActivity`, `ZikirActivity`, `QiblaActivity`, `SettingsActivity`, `CityPickerActivity`, `AzanGuideActivity`, `AboutActivity`.
- **Jadwal:** rumus sendiri di `PrayerTimes.kt`. Koreksi pengguna di `Corrections.kt`.
- **Wilayah:** 514 kabupaten/kota dari Wikidata (`data/kabkota.rq` → `data/generate-cities.js` → `CitiesData.kt`). Diurutkan per zona (WITA dulu), lalu A–Z.
- **Azan:** `AzanScheduler` memasang alarm tepat waktu (`SCHEDULE_EXACT_ALARM`) → `AzanReceiver` → `AzanService` (foreground service `mediaPlayback`). Alarm dipasang ulang saat boot, ganti jam/zona, update aplikasi, izin alarm berubah, dan berkala lewat `RescheduleJobService`. Pengingat sebelum azan: `Reminders.kt` / `ReminderNotifier.kt`. Hitung mundur di notifikasi: `CountdownNotifier.kt`.
- **Suara azan:** `res/raw/azan.mp3` dan `res/raw/azan_subuh.mp3` (dikecilkan dengan ffmpeg 96 kbps mono; perintah di `audio-sumber/SUMBER.txt`). Android mengunci suara channel notifikasi: mengganti suara butuh channel baru atau uninstall dulu.
- **HP yang membatasi latar belakang** (Xiaomi, Oppo, Vivo, Samsung, Infinix/Tecno): panduan per merek di `AzanGuideActivity` + tes alarm 1 menit + diagnosis di Pengaturan. Widget (`PrayerWidget.kt`) juga membantu azan tetap jalan.
- **Push FCM = prototipe, hanya build debug** (`app/src/debug/`, `push/send-test.js`). Rilis tetap tanpa Firebase. `push/service-account.json` dan `google-services.json` produksi **jangan pernah di-commit atau dibagikan**.
- **Kiblat:** `Qibla.kt` (perhitungan) + `QiblaCompassView.kt`, layar dikunci tegak. Kompas/GPS tidak wajib (`uses-feature required=false`).
- **Unit test JVM** di `app/src/test/` (jadwal, koreksi, rencana alarm, kiblat, catatan zikir): `gradlew.bat test` harus lulus sebelum rilis.

## Build & rilis

- Debug: `gradlew.bat assembleDebug` → paket `com.sandymind.waktusholat.debug`, versi `-test`, bisa dipasang berdampingan dengan versi Play Store.
- Rilis: naikkan `versionCode` **dan** `versionName` di `app/build.gradle.kts`, lalu `gradlew.bat bundleRelease`. Salin hasilnya ke `D:\WORK\startup\WaktuSholat-<versi>.aab` (APK uji: `WaktuSholat-<versi>-test.apk`).
- Kunci upload: `D:\WORK\startup\sandymind-upload.jks` + `keystore.properties` (keduanya di luar git, jangan dibagikan).
- Kebijakan privasi: https://sandymind.github.io/waktusholat/privacy/ (sumber di `D:\WORK\startup\waktusholat-privacy`, salinan di `play-store/privacy-policy.html`; ubah keduanya).
- **Selama uji tertutup 14 hari, jangan upload versi baru** (aturan jasa penguji). Status uji dan tanggalnya dicatat di `docs/progress.md`.
- Video promo: template Remotion di `D:\WORK\startup\waktusholat-promo`.

## Pertanyaan terbuka

- Model bisnis: tetap gratis, iklan, atau Pro?
- Peninjau dalil dan faedah zikir sebelum 1.5.
- Sumber dan izin rekaman `azan.mp3`.
- Apakah push FCM dipakai di rilis (berdampak ke Data safety)?

## Aturan kerja

- Repo git **publik**: https://github.com/sandymind/waktu-sholat (lisensi MIT). Sebelum commit, pastikan tidak ada file rahasia/pribadi yang ikut: kunci, `google-services.json`, rekaman azan, `future-update.txt`, `docs/progress.md` sudah di `.gitignore`.
- Di akhir sesi kerja, perbarui [docs/progress.md](docs/progress.md). Keputusan baru yang berlaku jangka panjang ditambahkan ke file ini; perubahan produk besar juga ke PRD.
