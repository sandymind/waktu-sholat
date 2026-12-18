# Waktu Sholat (Sandy Mind)

Aplikasi Android sederhana untuk jadwal sholat (bawaan: Kota Palu, WITA), dengan notifikasi dan suara azan.
Nama paket: `com.sandymind.waktusholat`. Panduan rilis: [play-store/PANDUAN-PLAY-STORE.md](play-store/PANDUAN-PLAY-STORE.md).

- Dihitung offline di HP (tidak perlu internet), metode Kemenag RI: Subuh 20°, Isya 18°, Ashar Syafi'i, ihtiyat 2 menit
- Menampilkan Imsak, Subuh, Terbit, Dzuhur, Ashar, Maghrib, Isya + hitung mundur ke sholat berikutnya
- Notifikasi azan untuk 5 waktu sholat; tetap jalan setelah HP restart
- Halaman Zikir & Tasbih: zikir setelah sholat (ketuk kartu untuk menghitung) dan tasbih digital
- Tanpa library tambahan, minimal Android 8.0

## Menambahkan suara azan (wajib sebelum build)

Rekaman azan tidak disertakan di repo ini karena hak pakainya milik pemilik rekaman. Siapkan sendiri dua file:

1. `app/src/main/res/raw/azan.mp3`: azan untuk Dzuhur, Ashar, Maghrib, dan Isya
2. `app/src/main/res/raw/azan_subuh.mp3`: azan Subuh

Format `.mp3` (atau `.ogg` dengan nama yang sama). Tanpa kedua file ini, build gagal karena kode memanggil `R.raw.azan` dan `R.raw.azan_subuh`.
Setelah mengganti suara, **uninstall versi lama dulu** sebelum memasang yang baru (Android mengunci suara notifikasi setelah pertama kali dibuat).

## Firebase (opsional)

Push azan memakai Firebase Cloud Messaging. Taruh `google-services.json` milik proyek Firebase Anda di `app/src/debug/` (dan `app/src/release/` bila perlu). File ini dan kunci server (`push/service-account.json`) tidak ikut repo.

## Build

Buka folder ini di Android Studio lalu Run, atau lewat terminal:

```
gradlew.bat assembleDebug
```

APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Ganti lokasi

Ubah `CITY`, `LAT`, `LNG`, `TZ_OFFSET`, dan `ZONE` di `app/src/main/java/id/waktusholat/palu/PrayerTimes.kt`.

## Catatan

Beberapa merek HP (Xiaomi, Oppo, Vivo, Realme) suka mematikan alarm aplikasi di background.
Kalau notifikasi azan tidak muncul, buka Pengaturan > Aplikasi > Waktu Sholat Palu > Baterai,
lalu pilih "Tanpa pembatasan" / izinkan autostart.

## Lisensi

Kode: [MIT](LICENSE). Rekaman azan tidak termasuk dan tidak disertakan di repo ini.
