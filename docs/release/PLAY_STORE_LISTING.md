# Materi Listing Google Play Store — FitCast (v1.0)

Dokumen ini siap disalin langsung ke **Google Play Console -> Grow users -> Store presence -> Main store listing** untuk aplikasi `app.project.kelompokgaul` (ubah nama tampilan Store Listing dari draft `"Kelompok Gaul"` menjadi **FitCast**).

---

## 1. Teks Store Listing (Bahasa Indonesia)

### Judul Aplikasi (Maks. 30 karakter)
```text
FitCast - Outfit Sesuai Cuaca
```
- **Panjang:** 29 / 30 karakter.

### Deskripsi Singkat (Maks. 80 karakter)
```text
Kelola lemari digital, padukan outfit sesuai cuaca, dan pantau cucian harian.
```
- **Panjang:** 77 / 80 karakter.

### Deskripsi Lengkap (Maks. 4.000 karakter)
```text
Bingung pilih baju tiap pagi karena cuaca berubah-ubah? FitCast membantu kamu mengelola lemari digital pribadi, mendapatkan rekomendasi outfit harian sesuai suhu dan peluang hujan, serta memantau pakaian yang sudah waktunya dicuci.

Dirancang untuk mahasiswa dan pekerja muda di Indonesia yang ingin berpakaian rapi, nyaman, dan praktis tanpa ribet.

FITUR UTAMA

• Lemari Digital & Potong Latar Otomatis
Ambil foto pakaian langsung dari kamera atau pilih dari galeri. FitCast menggunakan ML Kit langsung di perangkat untuk memotong latar belakang secara rapi dan mendeteksi warna dominan pakaian (yang tetap bisa kamu koreksi manual).

• Rekomendasi Outfit Berbasis Cuaca
Cek suhu dan peluang hujan di kotamu menggunakan lokasi perkiraan atau pencarian kota manual. FitCast menyusun padanan Atasan, Bawahan, Sepatu, serta Outer saat cuaca sejuk atau berpotensi hujan, lengkap dengan alasan singkat yang sesuai kondisi cuaca.

• Mix & Match Studio
Ganti pakaian per slot secara cepat, kunci item favorit agar tidak ikut teracak, acak kombinasi baru, lihat palet warna padananmu, dan simpan kombinasi terbaik ke Favorit.

• Pelacak Pakai & Antrean Cucian
Catat outfit yang kamu pakai hari ini (maksimal 1x per item per hari, dilengkapi tombol Batalkan). Saat jumlah pemakaian mencapai batas yang kamu tentukan, pakaian otomatis masuk ke antrean cucian. Tandai selesai cuci satu per satu atau sekaligus agar siap dipakai kembali.

• Pengingat Ringkasan Pagi (Opsional)
Aktifkan notifikasi harian dan atur jam pengingat (default 06.00) agar kamu mendapat ringkasan cuaca sebelum beraktivitas.

• Mode Tamu & Akun Google
Mulai langsung tanpa membuat akun, atau masuk dengan Google kapan saja. Data lemari dari mode tamu otomatis berpindah ke akun Google milikmu tanpa hilang.

PRIVASI TERJAGA
• Seluruh foto pakaian dan daftar lemari tersimpan 100% di perangkatmu dan tidak pernah diunggah ke server.
• Tanpa iklan, tanpa media sosial, dan tanpa fitur berbayar.
• Hapus data lokal atau hapus akun secara permanen kapan saja langsung dari menu Profil maupun halaman web resmi.
```
- **Panjang:** ~2.090 / 4.000 karakter.

### Kategori & Tag
- **App category:** Lifestyle (Gaya Hidup)
- **Tags:** Fashion, Wardrobe, Weather, Lifestyle, Productivity

---

## 2. Daftar Aset Grafis Wajib (Checklist Pemilik)

Siapkan aset berikut dari perangkat/aplikasi asli sebelum mengirim ke Closed Testing / Production:

| Aset | Ukuran & Format | Catatan Pembuatan |
|---|---|---|
| **App Icon (Hi-res)** | `512 × 512 px`, PNG 32-bit (tanpa transparansi alfa, maks. 1 MB) | Gunakan latar `#141817` dengan simbol hanger/baju aksen `#BDFF5E` agar konsisten dengan ikon adaptif `ic_launcher`. |
| **Feature Graphic** | `1024 × 500 px`, PNG atau JPEG 24-bit (tanpa alfa, maks. 15 MB) | Latar `#141817`, wordmark **FITCAST**, tagline *"Outfit harian sesuai cuaca"*, dan mockup 1-2 layar asli aplikasi. |
| **Phone Screenshots** | Minimal **2 screenshot** (disarankan **4-6 screenshot**), rasio 9:16 (mis. `1080 × 1920 px` atau `1080 × 2400 px`), PNG/JPEG | Ambil langsung dari aplikasi FitCast asli (bukan dummy):<br>1. **Beranda** (dengan cuaca kota nyata & rekomendasi outfit dari foto pakaian asli)<br>2. **Mix & Match Studio** (padanan 2x2 + palet warna)<br>3. **Tambah Pakaian** (pratinjau hasil Auto-Cut ML Kit)<br>4. **Lemari Digital** (katalog 2 kolom)<br>5. **Cucian** (antrean cucian & tombol Selesai Cuci)<br>6. **Profil** (opsi Google Sign-In / Tamu & privasi lokal) |
| **Tablet Screenshots (Opsional)** | 7-inch / 10-inch jika ingin menarget tablet | Opsional untuk rilis awal khusus ponsel. |
