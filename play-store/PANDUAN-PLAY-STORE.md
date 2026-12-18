# Panduan Rilis Play Store – Waktu Sholat (Sandy Mind)

Nama paket: `com.sandymind.waktusholat` (permanen, tidak bisa diganti setelah upload pertama)

---

## 1. Buat kunci upload (sekali saja)

Jalankan di terminal, lalu jawab pertanyaannya (password, nama, organisasi "Sandy Mind", kota "Palu", kode negara "ID"):

```
"C:\Program Files\Java\jdk-21.0.2\bin\keytool.exe" -genkeypair -v -keystore D:\WORK\startup\sandymind-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Lalu salin `keystore.properties.example` menjadi `keystore.properties` (di folder `WaktuSholatPalu`) dan isi password yang tadi dibuat.

**Penting:**
- Cadangkan `sandymind-upload.jks` dan password-nya (misalnya di Google Drive pribadi + password manager).
- Jangan pernah membagikan atau meng-upload file tersebut ke GitHub.
- Aktifkan **Play App Signing** (default di Play Console). Dengan ini Google menyimpan kunci utama; jika kunci upload hilang, Anda bisa meminta reset ke Google.

## 2. Build file AAB

```
gradlew.bat bundleRelease
```

Hasil: `app\build\outputs\bundle\release\app-release.aab` → file ini yang di-upload ke Play Console.
Setiap update berikutnya: naikkan `versionCode` (1 → 2 → 3 …) dan `versionName` di `app/build.gradle.kts`.

## 3. Kebijakan privasi ✅ online

**URL:** https://sandymind.github.io/waktusholat/privacy/

Masukkan URL ini di Play Console → *Konten aplikasi → Kebijakan privasi* dan di *Detail toko → Situs web* (opsional: https://sandymind.github.io/).

Sumbernya ada di repo GitHub `sandymind/sandymind.github.io` (folder lokal `D:\WORK\startup\waktusholat-privacy`).
Untuk mengubah: edit `waktusholat/privacy/index.html`, lalu `git commit` dan `git push`.

## 4. Grafis toko

| Item | File | Status |
|---|---|---|
| Ikon 512×512 | `play-store/icon-512.png` | ✅ siap |
| Feature graphic 1024×500 | `play-store/feature-graphic-1024x500.png` | ✅ siap |
| Screenshot HP (min. 2, disarankan 4–8) | — | ⏳ ambil dari HP Anda |

Saran screenshot: layar jadwal, notifikasi azan, halaman Zikir & Tasbih, halaman Pengaturan (lokasi & suara).

## 5. Teks halaman toko

**Nama aplikasi** (maks. 30 karakter)
```
Waktu Sholat: Azan & Zikir
```

**Deskripsi singkat** (maks. 80 karakter)
```
Jadwal sholat & azan tepat waktu, zikir dan tasbih digital. Tanpa internet.
```

**Deskripsi lengkap**
```
Waktu Sholat adalah aplikasi jadwal sholat yang ringan, sederhana, dan bekerja tanpa internet.

🕌 JADWAL SHOLAT
• Imsak, Subuh, Terbit, Dzuhur, Ashar, Maghrib, dan Isya
• Hitung mundur menuju waktu sholat berikutnya
• Perhitungan dengan kriteria yang digunakan Kemenag RI (Subuh 20°, Isya 18°, ihtiyat 2 menit)
• Lokasi otomatis: jadwal menyesuaikan tempat Anda, juga saat bepergian
• Atau pilih dari 514 kabupaten/kota di seluruh Indonesia (WIB, WITA, WIT)
• Arah kiblat dengan kompas
• Widget layar utama: sholat berikutnya, hitung mundur, dan jadwal 5 waktu
• Hitung mundur waktu sholat di notifikasi (opsional)
• Pengingat per waktu sholat: tepat waktu, 5, 10, atau 15 menit sebelum azan
• Cari masjid terdekat lewat aplikasi peta

🔔 AZAN TEPAT WAKTU
• Notifikasi dengan suara azan di setiap waktu sholat
• Pilih suara azan atau suara alarm bawaan HP
• Atur volume sesuai keinginan
• Hentikan azan langsung dari notifikasi
• Tetap aktif setelah HP dinyalakan ulang

📿 ZIKIR & TASBIH
• Zikir setelah sholat lengkap dengan tulisan Arab, latin, dan artinya
• Ketuk kartu untuk menghitung bacaan
• Tasbih digital dengan area ketuk besar & mode layar penuh, target getar bisa diatur (33, 99, 100, atau angka sendiri)
• Catatan waktu sholat yang sudah dizikiri hari ini
• Keterangan dalil hadis pada zikir (ketuk ikon ⓘ)

🌐 BAHASA
• Bahasa Indonesia dan English

⚡ RINGAN & PRIVAT
• Ukuran kecil, bekerja tanpa internet
• Tanpa akun, langsung pakai

Dikembangkan oleh Sandy Mind, Palu.
```
> Tambahkan "Basa Kaili" ke bagian Bahasa setelah terjemahannya lengkap.

**Kategori:** Gaya Hidup (Lifestyle) · **Tag:** Agama / Islam

## 6. Isian "Konten aplikasi" di Play Console

| Bagian | Jawaban |
|---|---|
| Keamanan data (Data safety) | Aplikasi **tidak mengumpulkan** dan **tidak membagikan** data pengguna. Data tidak dienkripsi saat transit (tidak ada transmisi). Pengguna tidak bisa meminta penghapusan (tidak ada data yang disimpan di server). **Sejak 1.4 (lokasi):** lokasi hanya diproses di HP dan tidak dikirim ke luar, sehingga menurut definisi Google tidak termasuk "dikumpulkan"; jawaban tetap "tidak mengumpulkan data". Jika ditanya soal izin lokasi: "Lokasi opsional, hanya saat aplikasi dibuka, diproses di perangkat untuk jadwal sholat dan arah kiblat, tidak dikirim ke server." |
| Iklan | Tidak berisi iklan (versi 1.0). **Saat iklan ditambahkan:** ubah ke "Berisi iklan", ubah **ID Iklan** ke "Ya", perbarui Data safety (ID perangkat oleh SDK iklan) dan kebijakan privasi. |
| Akses aplikasi | Semua fitur tersedia tanpa login |
| Rating konten | Isi kuesioner IARC; aplikasi referensi/agama tanpa konten sensitif → biasanya "Semua umur / 3+" |
| Target audiens | 13 tahun ke atas (hindari memilih kategori anak agar tidak terkena kebijakan Families) |
| Aplikasi berita / pemerintah | Bukan |
| Fitur keuangan | "Aplikasi saya tidak menyediakan fitur keuangan apa pun" (pembelian Pro via Google Play Billing tidak termasuk) |
| Kesehatan | Tidak memiliki fitur kesehatan |
| ID Iklan | Tidak (tidak ada izin AD_ID / SDK pihak ketiga) |
| **Layanan latar depan (Foreground service)** | Jenis: *Media playback*. Penjelasan: "Memutar suara azan saat masuk waktu sholat. Pengguna dapat menghentikannya lewat tombol 'Hentikan azan' di notifikasi." Google biasanya meminta **link video** singkat (YouTube unlisted) yang menunjukkan notifikasi azan berbunyi dan dihentikan. |
| Alarm tepat waktu | Memakai `SCHEDULE_EXACT_ALARM` (izin diberikan pengguna) – tidak perlu formulir deklarasi. |

## 7. Uji tertutup (wajib untuk akun Personal baru)

Akun developer Personal yang dibuat setelah November 2023 wajib menjalankan **uji tertutup dengan minimal 12 penguji yang ikut selama 14 hari berturut-turut** sebelum bisa mengajukan akses Produksi.

1. Play Console → *Pengujian → Pengujian tertutup* → buat jalur baru → upload AAB.
2. Tambahkan email Google penguji (keluarga, teman, komunitas).
3. Bagikan link opt-in; pastikan mereka menginstal & membuka aplikasi selama 14 hari.
4. Setelah 14 hari → *Ajukan akses produksi*.

## 8. Checklist sebelum upload

- [ ] `keystore.properties` sudah diisi dan `bundleRelease` berhasil
- [ ] Uninstall versi lama (`id.waktusholat.palu`) di HP, pasang versi baru, cek semua fitur
- [ ] Azan berbunyi tepat waktu & bisa dihentikan (tes juga saat layar mati)
- [ ] Kebijakan privasi sudah online
- [ ] Screenshot sudah diambil
- [ ] Video demo foreground service sudah di-upload (unlisted)

## 9. Catatan rilis (release notes)

Tag bahasa harus sama dengan bahasa halaman toko: bahasa default = `id` (bukan `id-ID`), English = `en-US`.

```
<id>
Rilis pertama Waktu Sholat: jadwal sholat, azan, zikir & tasbih.
</id>
```
