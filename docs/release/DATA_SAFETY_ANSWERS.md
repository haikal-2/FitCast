# Draf Jawaban Formulir Google Play Data Safety — FitCast (v1.0)

Jawaban di bawah ini disusun **100% sesuai SDK dan aliran data aktual** di kode sumber FitCast (`app.project.kelompokgaul`) per rilis v1.0.

## Ringkasan Aliran Data Aktual di Kode Sumber
| Komponen / SDK | Data yang Diproses | Keluar dari Perangkat? | Tujuan |
|---|---|---|---|
| **Room Database + Internal Storage (`filesDir/wardrobe/`)** | Foto pakaian, daftar lemari, outfit favorit, riwayat pakai | **TIDAK** (100% lokal; Auto Backup & D2D Transfer dinonaktifkan di `backup_rules.xml` & `data_extraction_rules.xml`) | Fungsi inti aplikasi offline-first |
| **ML Kit Subject Segmentation** | Bitmap foto pakaian saat potong latar | **TIDAK** (diproses on-device; hanya unduh model ML Kit lewat Google Play Services) | Pemotongan latar belakang |
| **Firebase Authentication + Credential Manager (Google Sign-In)** | Nama tampilan, alamat email, Firebase UID | **YA** (opsional — hanya jika pengguna memilih Masuk dengan Google; mode tamu tersedia) | Autentikasi & manajemen akun |
| **OpenWeatherMap API (`https://api.openweathermap.org/`)** | Koordinat lokasi perkiraan (`ACCESS_COARSE_LOCATION`) atau teks nama kota | **YA** (opsional untuk lokasi — diproses sesaat untuk mengambil data cuaca, tidak disimpan di server pengembang) | Fungsi aplikasi (cuaca harian) |
| **Firebase Crashlytics** | Log crash, stack trace, info perangkat/OS (aktif hanya pada build release) | **YA** (otomatis pada versi rilis) | Stabilitas & diagnostik error |

---

## Panduan Pengisian Formulir Data Safety di Play Console

### Bagian 1: Gambaran Umum (Overview)
1. **Does your app collect or share any of the required user data types?**
   - Pilih: **Yes** (karena memakai Firebase Auth opsional, OpenWeatherMap untuk lokasi perkiraan, dan Firebase Crashlytics untuk log crash).
2. **Is all of the user data collected by your app encrypted in transit?**
   - Pilih: **Yes** (`network_security_config.xml` memblokir seluruh trafik cleartext HTTP; Firebase & OpenWeatherMap berjalan lewat HTTPS/TLS).
3. **Which of the following methods of account creation does your app support?**
   - Centang: **OAuth** (Google Sign-In).
4. **Do you provide a way for users to request that their data is deleted?**
   - Pilih: **Yes**
   - Masukkan **Delete account URL**: `https://fitcast-46faf.web.app/delete-account.html` (pastikan sudah aktif di-deploy sebelum submit!).
   - Di dalam aplikasi, penghapusan akun tersedia di **Profil -> Hapus Akun**.

---

### Bagian 2: Tipe Data yang Dipilih (Data Types)

Centang **hanya** 3 kategori berikut (JANGAN mencentang *Photos and videos* karena foto tidak pernah keluar dari perangkat!):

#### A. Location -> **Approximate location**
- **Collected or shared?** Centang **Collected** saja (tidak *Shared* untuk iklan/pihak ketiga non-penyedia layanan).
- **Is this data processed ephemerally?** Pilih **Yes** (koordinat hanya dipakai sekali saat panggilan API cuaca).
- **Is this data required for your app, or can users choose whether it's collected?** Pilih **Users can choose whether this data is collected** (pengguna bisa memilih kota manual tanpa memberi izin lokasi).
- **Why is this user data collected?** Centang **App functionality**.

#### B. Personal info -> **Name**, **Email address**, **User IDs**
*(Untuk masing-masing dari ketiga item ini)*:
- **Collected or shared?** Centang **Collected** saja.
- **Is this data processed ephemerally?** Pilih **No** (disimpan di Firebase Authentication selama akun aktif).
- **Is this data required for your app, or can users choose whether it's collected?** Pilih **Users can choose whether this data is collected** (pengguna bisa memakai aplikasi sepenuhnya dalam mode tamu).
- **Why is this user data collected?** Centang **App functionality** dan **Account management**.

#### C. App info and performance -> **Crash logs**, **Diagnostics**
*(Dari Firebase Crashlytics)*:
- **Collected or shared?** Centang **Collected** saja.
- **Is this data processed ephemerally?** Pilih **No**.
- **Is this data required for your app, or can users choose whether it's collected?** Pilih **Data collection is required** (aktif otomatis pada build rilis).
- **Why is this user data collected?** Centang **Analytics** (atau **App functionality** / diagnostics stabilitas).

#### D. Data yang TIDAK Dicentang
- **Photos and videos**: **TIDAK dicentang** (foto pakaian 100% disimpan lokal di perangkat, tidak pernah dikirim ke server mana pun).
- **Precise location**: **TIDAK dicentang** (`ACCESS_FINE_LOCATION` tidak diminta di `AndroidManifest.xml`).
- **Financial info, Contacts, Messages, Device or other IDs for advertising**: **TIDAK dicentang** (tidak ada iklan, pembayaran, atau tracking lintas aplikasi).

---

## Verifikasi Sebelum Klik Submit
- Pastikan URL Kebijakan Privasi (`https://fitcast-46faf.web.app/privacy-policy.html`) dapat dibuka secara publik tanpa login dan mengembalikan HTTP 200.
- Pastikan URL Hapus Akun (`https://fitcast-46faf.web.app/delete-account.html`) dapat dibuka secara publik tanpa login dan menjelaskan langkah hapus akun baik di dalam aplikasi maupun lewat permintaan web/email pengembang.
- Pastikan kontak email pengembang di kedua file HTML (`docs/web/privacy-policy.html` & `docs/web/delete-account.html`) sudah diisi dengan alamat email aktif milikmu sebelum di-deploy!
