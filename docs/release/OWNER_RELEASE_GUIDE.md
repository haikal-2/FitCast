# Panduan Rilis Manual Pemilik (Google Play Console & Firebase) — FitCast v1.0

Seluruh pekerjaan kode, keamanan, R8, dan pengujian otomatis telah selesai. Dokumen ini memuat **langkah manual yang hanya bisa dilakukan oleh pemilik akun** (§9) dari awal hingga rilis Produksi Google Play.

---

## Langkah 1 — Akun Play Console & Identitas Aplikasi
1. Masuk ke [Google Play Console](https://play.google.com/console) dan pastikan **verifikasi identitas akun developer** (KTP/Paspor, alamat, nomor telepon, dan profil pembayaran D-U-N-S jika organisasi) sudah berstatus **Verified**.
2. Buka draft aplikasi dengan package name **`app.project.kelompokgaul`** (saat ini bernama `"Kelompok Gaul"`).
3. Masuk ke **Grow users -> Store presence -> Main store listing**, ubah **App name** menjadi `FitCast - Outfit Sesuai Cuaca` (atau `FitCast`), lalu salin teks dan unggah aset dari [PLAY_STORE_LISTING.md](PLAY_STORE_LISTING.md).

---

## Langkah 2 — Perbarui Email Kontak & Deploy Halaman Web Privasi + Hapus Akun
1. Buka kedua file berikut dan pastikan alamat email kontak pengembang sudah benar milikmu:
   - `docs/web/privacy-policy.html`
   - `docs/web/delete-account.html`
2. Deploy folder `docs/web` ke **Firebase Hosting** pada proyek `fitcast-46faf` (sehingga URL cocok persis dengan yang sudah tertanam di `strings.xml`):
   ```powershell
   npm install -g firebase-tools
   firebase login
   firebase init hosting
   # Pilih existing project: fitcast-46faf
   # Public directory: docs/web
   # Single-page app: No
   firebase deploy --only hosting
   ```
3. Verifikasi kedua URL berikut terbuka lancar di browser (HTTP 200):
   - `https://fitcast-46faf.web.app/privacy-policy.html`
   - `https://fitcast-46faf.web.app/delete-account.html`
   *(Jika kamu meng-host di domain lain, perbarui nilai `profile_privacy_url` dan `profile_delete_account_url` di `app/src/main/res/values/strings.xml`, lalu build ulang AAB).*

---

## Langkah 3 — Buat Upload Keystore & Build AAB Release Bertanda Tangan
> **PENTING:** Jangan pernah meng-commit file `.jks` atau `keystore.properties` ke Git (keduanya sudah masuk `.gitignore`). Simpan cadangan keystore & password-nya di tempat aman (password manager / cloud terenkripsi).

1. Buat **Upload Keystore** (jalankan sekali saja di luar folder repo atau di folder pribadi aman):
   ```powershell
   keytool -genkeypair -v `
     -keystore "$env:USERPROFILE\fitcast-upload-key.jks" `
     -keyalg RSA -keysize 2048 -validity 10000 `
     -alias fitcast-upload
   ```
2. Buat file `keystore.properties` di root proyek (`c:\Users\m haikal\AndroidStudioProjects\FitCast\keystore.properties`):
   ```properties
   RELEASE_STORE_FILE=C:/Users/<NAMA_USER>/fitcast-upload-key.jks
   RELEASE_STORE_PASSWORD=ISI_PASSWORD_KEYSTORE
   RELEASE_KEY_ALIAS=fitcast-upload
   RELEASE_KEY_PASSWORD=ISI_PASSWORD_KEY
   ```
3. Pastikan `local.properties` memuat `WEATHER_API_KEY=<API_KEY_OPENWEATHERMAP_MU>`.
4. Bangun Android App Bundle (`.aab`) release:
   ```powershell
   .\gradlew.bat clean bundleRelease --console=plain
   ```
   File siap unggah berada di:
   `app\build\outputs\bundle\release\app-release.aab`
   *(Setiap unggahan baru ke Play Console, naikkan `versionCode` di `app/build.gradle.kts`, mis. `1 -> 2 -> 3`).*

---

## Langkah 4 — Daftarkan SHA-1 Upload Key & Play App Signing Key di Firebase (WAJIB untuk Google Sign-In)
Agar **Masuk dengan Google** berjalan baik di perangkat uji lokal maupun versi yang diunduh dari Play Store, **kedua** SHA-1 berikut wajib terdaftar di Firebase Console:

1. **Ambil SHA-1 Upload Key lokal:**
   ```powershell
   keytool -list -v -keystore "$env:USERPROFILE\fitcast-upload-key.jks" -alias fitcast-upload
   ```
   Salin nilai `SHA1` (dan `SHA256`).
2. **Aktifkan Play App Signing & ambil SHA-1 App Signing Key:**
   - Di Google Play Console -> aplikasi `app.project.kelompokgaul` -> **Test and release -> Setup -> App signing**.
   - Salin **SHA-1 certificate fingerprint** dari **App signing key certificate** (serta **Upload key certificate** jika sudah terunggah).
3. **Tambahkan ke Firebase Console:**
   - Buka [Firebase Console](https://console.firebase.google.com) -> proyek **`fitcast-46faf`** -> **Project Settings -> Your apps -> Android (`app.project.kelompokgaul`)**.
   - Klik **Add fingerprint** lalu tambahkan:
     1. SHA-1 Debug (untuk pengujian lokal)
     2. SHA-1 Upload Key
     3. SHA-1 Play App Signing Key
   - Pastikan **Authentication -> Sign-in method -> Google** berstatus **Enabled**.
   - Unduh ulang `google-services.json` jika ada perubahan, lalu tempatkan kembali di `app/google-services.json` sebelum rebuild final.

---

## Langkah 5 — Lengkapi Deklarasi App Content di Play Console
Buka menu **Monitor and improve -> Policy and programmes -> App content** dan isi seluruh bagian berikut:

1. **Privacy Policy:** Tempel `https://fitcast-46faf.web.app/privacy-policy.html`.
2. **App Access:** Pilih *All functionality is available without special access* (karena pengguna dapat langsung masuk lewat **Lanjut tanpa akun** tanpa kredensial demo).
3. **Ads:** Pilih *No, my app does not contain ads*.
4. **Content Rating (IARC):**
   - Kategori: *Utility, Productivity, Communication, or Other*.
   - Jawab **No** untuk kekerasan, konten seksual, perjudian, bahasa kasar, dan interaksi antar-pengguna (tidak ada fitur sosial/chat).
5. **Target Audience and Content:**
   - Pilih kelompok usia **13-15, 16-17, dan 18+** (JANGAN pilih di bawah 13 tahun agar tidak masuk kebijakan Families yang tidak sesuai target mahasiswa & pekerja muda).
   - Pilih *No* untuk pertanyaan "Could your store listing unintentionally appeal to children?".
6. **Data Safety:** Ikuti panduan lengkap di [DATA_SAFETY_ANSWERS.md](DATA_SAFETY_ANSWERS.md).
7. **Government Apps / Financial Features / Health:** Pilih *No / None* (bukan aplikasi pemerintah, keuangan, atau kesehatan).

---

## Langkah 6 — Closed Testing (Minimal 12 Tester x 14 Hari Berturut-Turut)
Untuk akun Google Play Console personal baru, Google mewajibkan Closed Testing sebelum Production terbuka:

1. Masuk ke **Test and release -> Testing -> Closed testing -> Create track** (atau pakai track `Alpha` / `Closed testing`).
2. Unggah `app-release.aab`, isi catatan rilis (*Release notes*) dalam Bahasa Indonesia, lalu kirim untuk ditinjau (*Send changes for review*).
3. Tambahkan minimal **12 orang tester** (disarankan 15-20 orang sebagai cadangan) melalui daftar email Google atau Google Group.
4. Bagikan tautan opt-in kepada semua tester dan pastikan **minimal 12 tester telah opt-in serta memasang aplikasi selama 14 hari kalender berturut-turut** (minta mereka membuka aplikasi, mencoba foto pakaian, cuaca, studio, dan cucian).
5. Pantau **Firebase Crashlytics** dan **Play Console -> Android vitals** selama 14 hari; pastikan tidak ada crash atau ANR pada alur utama. Jika ada perbaikan, naikkan `versionCode` dan unggah AAB pembaruan.

---

## Langkah 7 — Pengajuan Akses Produksi & Rilis v1.0
1. Setelah 14 hari Closed Testing terpenuhi, klik **Apply for production** di Dashboard Play Console.
2. Jawab kuesioner produksi dengan jujur berdasarkan pengalaman uji coba 12 tester (bagaimana tester direkrut, feedback apa yang diterima, dan perbaikan apa yang sudah dilakukan).
3. Setelah akses produksi disetujui Google, buat rilis baru di **Test and release -> Production**, unggah (atau promosikan) AAB final yang teruji, lalu kirim untuk peninjauan rilis publik!
