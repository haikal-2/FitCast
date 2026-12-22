# FitCast (CuacaGaya)

Aplikasi Android untuk manajemen lemari pakaian digital, rekomendasi outfit harian berbasis cuaca lokal, simulasi padu padan di Mix & Match Studio, serta pelacakan siklus pakai dan cucian pakaian.

Proyek ini dikembangkan oleh **Kelompok Gaul (Kelas C)** sebagai tugas akhir mata kuliah pengembangan aplikasi mobile (Target pengumpulan: 8 Januari 2027).

---

## Tim Pengembang

- **Nama Kelompok:** Kelompok Gaul (Kelas C)
- **Anggota:**
  1. Muhammad Haikal Fadhil Imani
  2. Muhammad Rafi Ramadhan
  3. Nazwa Kholifah
  4. Raditya Dwi Septiyan
- **Email PIC:** `adehaikal3@gmail.com`
- **Package ID:** `app.project.kelompokgaul` (`namespace: com.fitcast.cuacagaya`)

---

## Ringkasan Masalah & Solusi

Kondisi cuaca tropis yang berubah cepat antara pagi yang cerah dan sore yang hujan sering menyulitkan pengguna saat memilih pakaian. Selain itu, isi lemari fisik yang tidak terdata membuat kombinasi pakaian cenderung monoton, sementara batas pakai pakaian yang berbeda-beda menyebabkan cucian menumpuk atau lupa dicuci.

**FitCast** menyatukan empat kebutuhan tersebut dalam satu aplikasi Android berarsitektur *offline-first*:
1. Membaca suhu dan peluang hujan di lokasi pengguna secara real-time (dengan cache offline).
2. Mengatalogkan pakaian dari kamera atau galeri menggunakan pemrosesan foto AI dan ekstraksi warna otomatis.
3. Menyediakan ruang padu padan visual (Mix & Match Studio) dengan fitur kunci slot (*Lock*), acak (*Shuffle*), dan render *AI Lookbook*.
4. Mencatat pemakaian pakaian secara otomatis (maksimal 1x per item per hari dengan *Undo*) dan memindahkan pakaian ke antrean cucian ketika mencapai batas pakai.

---

## Fitur Utama (Implementasi Aktual)

### 1. Seamless Splash Screen, Autentikasi & Panduan Interaktif
- **Seamless Android 12+ Splash Screen:** Animasi logo twin-swirl FitCast (`Theme.FitCast.Starting`, `avd_fitcast_splash.xml`, `FitCastSeamlessSplash`) yang langsung mengalir ke aplikasi tanpa layar hitam.
- **Autentikasi Wajib:** Mendukung **Masuk dengan Google** (Google Credential Manager + Firebase Auth) serta **Daftar & Masuk Akun FitCast** (Firebase Auth Email/Password dengan cache offline terenkripsi *salted SHA-256* di Room `user_accounts`).
- **Panduan Interaktif Spotlight:** Panduan 6 langkah bergaya *coachmark* setelah login yang langsung menyorot tombol dan tab nyata di layar, dilengkapi checklist awal 3 item di Beranda.

### 2. Beranda & Rekomendasi Outfit Berbasis Cuaca
- **Cuaca Lokal & Fallback Offline:** Mengambil suhu, kelembapan, dan peluang hujan dari OpenWeatherMap API menggunakan lokasi kasar (`ACCESS_COARSE_LOCATION` dengan fallback 3 lapis GPS), pencarian kota manual, dan penyimpanan lokal `weather_cache`.
- **Statistik Lemari (Bento Cards):** Menampilkan jumlah *Total Baju*, *Siap Pakai*, dan *Cucian* secara reaktif.
- **Mesin Rekomendasi (`OutfitRecommendationEngine`):** Fungsi murni yang memadukan kategori pakaian berdasarkan suhu, peluang hujan (`>= 50%` otomatis menyarankan outer tahan air + banner peringatan payung), filter gaya (*Semua Gaya, Casual, Formal, Sport*), harmoni warna, dan riwayat pakai (`wear_logs`).

### 3. Mix & Match Studio
- **Kanvas Flat-Lay Berlapis:** Menampilkan susunan *Outer*, *Atasan*, *Bawahan*, dan *Sepatu* secara vertikal berlapis. Saat lemari masih kosong, ditampilkan bayangan komposisi beserta panduan tambah pakaian.
- **Hotspot Pin Interaktif:** Ketuk pin pada pakaian untuk mengunci (*Lock*) atau melepas slot saat menekan *Acak*, ganti cepat lewat carousel bawah, simpan ke *Favorit* (tersimpan di Room), atau buat pratinjau **AI Lookbook** menggunakan Gemini API.

### 4. Lemari Digital & Pemrosesan Foto AI
- **Input Foto Fleksibel:** Mendukung pengambilan foto langsung dari Kamera maupun Android Photo Picker.
- **AI Studio & Fallback On-Device:** Menggunakan **Gemini Nano Banana (`gemini-2.5-flash-image`)** untuk menghasilkan foto katalog studio yang rapi, dengan fallback otomatis ke **ML Kit Subject Segmentation** (*on-device*) bila perangkat offline atau API key tidak disetel.
- **Validasi Pakaian Tertumpuk:** Mendeteksi foto yang berisi lebih dari satu pakaian bertumpuk dan mencegah penyimpanan agar katalog tetap akurat.
- **Ekstraksi Warna & Pengelolaan Lengkap:** Ekstraksi warna dominan melalui Android Palette API (hanya pada piksel non-transparan) dengan opsi koreksi warna manual, pencarian, filter kategori/status, pengurutan, edit, dan hapus permanen.

### 5. Pelacak Pemakaian, Cucian & Notifikasi Harian
- **Antrean Cucian Otomatis:** Menekan *Pakai Outfit Ini* menambah hitungan pakai 1x per item per hari (mendukung *Undo*). Saat `wearCount >= maxWearBeforeWash`, status item otomatis berubah menjadi perlu dicuci.
- **Manajemen Cucian:** Filter antrean (*Semua Perlu Dicuci, Prioritas Tinggi, Bahan Halus*), estimasi air dan waktu putar dinamis, tombol *Selesai Cuci* satuan maupun *Cuci Semua*, serta daftar *Baru Saja Dicuci*.
- **Pengingat Pagi Opsional:** Penjadwalan notifikasi harian lewat WorkManager (`MorningBriefingWorker`) pada jam pilihan pengguna (default `06.00`) dengan penanganan izin `POST_NOTIFICATIONS` Android 13+.

### 6. Privasi, Tema Adaptif & Manajemen Akun
- **Tema Adaptif:** Mendukung Light Mode dan Dark Mode mengikuti pengaturan tema sistem perangkat pengguna.
- **Privasi Data Lokal:** Foto pakaian dan thumbnail (maks. 360px) disimpan di internal storage (`filesDir/wardrobe/`). Auto Backup dan D2D Transfer dinonaktifkan (`backup_rules.xml`, `data_extraction_rules.xml`).
- **Kontrol Akun In-App:** Dilengkapi layar *Kebijakan Privasi* dan *Permintaan Hapus Akun* di dalam aplikasi, fitur *Hapus Data Lokal*, serta *Hapus Akun* permanen dengan re-autentikasi.

---

## Arsitektur Sistem & Struktur Proyek

FitCast menerapkan pola **MVVM + Repository Pattern** dengan aliran data satu arah (*Unidirectional Data Flow*) menggunakan `StateFlow` dan `collectAsStateWithLifecycle()`. Dependency wiring dikelola secara eksplisit melalui `AppContainer`.

```text
FitCast/
├── app/
│   ├── schemas/                             # Ekspor skema JSON Room (3.json, 4.json)
│   └── src/
│       ├── main/java/com/fitcast/cuacagaya/
│       │   ├── data/
│       │   │   ├── local/                   # FitCastDatabase (v4), DAOs, 5 Entities, Migrations
│       │   │   ├── preferences/             # UserPreferencesRepository (DataStore)
│       │   │   ├── remote/                  # OpenWeatherMapApi, GeminiStudioImageClient
│       │   │   └── repository/              # Wardrobe, Weather, & Auth Repositories
│       │   ├── domain/                      # OutfitRecommendationEngine, ImageProcessor
│       │   ├── ui/                          # Compose Screens, ViewModels, Theme, Navigation
│       │   ├── worker/                      # MorningBriefingWorker (WorkManager)
│       │   ├── AppContainer.kt
│       │   └── MainActivity.kt
│       ├── test/                            # 21 JVM Unit Tests
│       └── androidTest/                     # 6 Compose UI Tests + 1 Room Migration Test
├── docs/
│   ├── presentation/                        # Pitch Deck (.pptx), dokumentasi A-E, & generator
│   ├── release/                             # Store Listing, Data Safety, panduan rilis, aset grafis
│   ├── ui-reference/                        # Referensi antarmuka layar aplikasi
│   └── web/                                 # Halaman web privacy-policy.html & delete-account.html
└── gradle/libs.versions.toml                # Katalog versi dependensi terpusat
```

### Skema Database Lokal (Room v4 / SQLite)

| Tabel | Kunci & Indeks Utama | Fungsi |
|---|---|---|
| `wardrobe_items` | `id` (PK), index `(ownerId)`, `(ownerId, isClean)` | Menyimpan metadata pakaian, lokasi foto lokal, warna, batas pakai, dan status bersih/kotor. |
| `saved_outfits` | `id` (PK), index `(ownerId)` | Menyimpan kombinasi outfit favorit beserta referensi slot `topId`, `bottomId`, `outerId`, `shoesId`. |
| `wear_logs` | `id` (PK), unique `(ownerId, itemId, dateKey)` | Mencatat riwayat pemakaian harian agar 1 item hanya tercatat 1x per hari dan mendukung Undo. |
| `weather_cache` | `id = 1` (PK) | Menyimpan snapshot cuaca terakhir untuk dukungan mode offline. |
| `user_accounts` | `uid` (PK), unique `email` | Cache akun lokal (*salted SHA-256*) yang tersinkron dengan sesi Firebase Authentication. |

Seluruh perubahan skema ditangani melalui migrasi eksplisit `MIGRATION_1_2`, `MIGRATION_2_3`, dan `MIGRATION_3_4` tanpa kehilangan data pengguna.

---

## Technology Stack

Seluruh versi berikut sesuai dengan konfigurasi pada `gradle/libs.versions.toml` dan `app/build.gradle.kts`:

- **Bahasa & Build:** Kotlin `2.4.21`, Android Gradle Plugin `9.5.3`, Gradle `9.6.0`, KSP `2.3.6` (`minSdk 26`, `targetSdk 37`, `compileSdk 37`).
- **UI & Navigasi:** Jetpack Compose (`BOM 2026.02.01`), Material 3, Navigation Compose `2.8.3`, Coil `2.7.0`, Core SplashScreen `1.2.0`.
- **Data Lokal & Background:** Room `2.8.5` (SQLite), DataStore Preferences `1.3.0`, WorkManager `2.10.0`.
- **Autentikasi & Cloud:** Firebase BoM `35.3.0` (`firebase-auth`, `firebase-crashlytics`), Credential Manager `1.5.0`, GoogleID `1.2.1`.
- **AI & Pemrosesan Gambar:** Gemini API (`gemini-2.5-flash-image`), ML Kit Subject Segmentation `16.0.0-beta1`, Android Palette `1.0.0`, ExifInterface `1.4.1`.
- **Jaringan & Lokasi:** Retrofit `2.11.0` + Gson, OkHttp, Google Play Services Location `21.3.0`, OpenWeatherMap REST API.

---

## Cara Menjalankan Proyek

### Prasyarat
- Android Studio terbaru (JDK 17/21 terpasang).
- Perangkat Android fisik atau emulator dengan Android 8.0 (API 26) atau lebih tinggi.
- Kunci API OpenWeatherMap (wajib untuk cuaca real-time) dan konfigurasi Firebase (`google-services.json`).

### Langkah Instalasi
1. **Clone repositori:**
   ```bash
   git clone https://github.com/haikal-2/FitCast.git
   cd FitCast
   ```
2. **Konfigurasi `local.properties` di root proyek:**
   Tambahkan baris berikut (file `local.properties` tidak ikut di-commit ke Git):
   ```properties
   WEATHER_API_KEY=ISI_API_KEY_OPENWEATHERMAP_ANDA
   GEMINI_API_KEY=ISI_API_KEY_GEMINI_ANDA_OPSIONAL
   ```
   *(Jika `GEMINI_API_KEY` dikosongkan, fitur pemrosesan foto otomatis menggunakan fallback on-device ML Kit Subject Segmentation.)*
3. **Pasang konfigurasi Firebase:**
   Letakkan file `google-services.json` proyek Firebase Anda ke folder `app/google-services.json`.
4. **Jalankan pengujian & build aplikasi:**
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```
5. Buka proyek di **Android Studio**, pilih perangkat/emulator, lalu klik **Run**.

---

## Pengujian & Status Publikasi

- **Unit Test (`./gradlew testDebugUnitTest`):** 21/21 lulus (mesin rekomendasi cuaca, catat pakai/Undo, cucian, isolasi sesi akun, migrasi Room v4, dan ekstraksi warna).
- **Static Analysis (`lintDebug` & `lintVitalRelease`):** 0 error.
- **Release Bundle (`./gradlew bundleRelease`):** Menghasilkan `app-release.aab` berukuran 8,26 MB dengan R8 aktif dan seluruh pustaka native 64-bit memenuhi 16 KB ELF page size alignment.
- **Uji Perangkat Fisik:** Seluruh alur utama telah diuji langsung di perangkat Android fisik, termasuk perbaikan fallback lokasi GPS pasca Google Sign-In, sinkronisasi akun FitCast ke Firebase Auth, pemrosesan foto AI + deteksi 2 baju tertumpuk, perbaikan penyimpanan `ownerId`, layout Studio flat-lay, tema adaptif, dan Seamless Splash Screen.
- **Status Google Play Console:** Berada pada tahap pengujian (**Internal Testing / persiapan Open & Closed Testing**) untuk package `app.project.kelompokgaul`.

---

## Keamanan Repositori

Kredensial dan file rahasia berikut dikecualikan melalui `.gitignore` agar tidak pernah bocor ke repositori publik:
- `local.properties`
- `app/google-services.json`
- `keystore.properties`, `*.jks`, `*.keystore`

---

## Dokumen Pendukung

- **Kebijakan Privasi & Hapus Akun (Web):** `docs/web/privacy-policy.html`, `docs/web/delete-account.html`
- **Panduan & Aset Rilis Google Play:** `docs/release/`
