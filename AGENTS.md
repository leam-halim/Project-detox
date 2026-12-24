
# Project Detox - AI Development Guidelines

## 1. Informasi Proyek

Project Detox adalah aplikasi Android Native untuk digital wellbeing yang terinspirasi dari BrainPal.

Tujuan aplikasi:
- Menghitung jumlah video pendek yang dikonsumsi.
- Membantu pengguna mengontrol kebiasaan scrolling.
- Memberikan statistik penggunaan harian.
- Memberikan batas konsumsi video pendek.

Platform: Android.

## 2. Teknologi

Gunakan teknologi berikut:

- Kotlin sebagai bahasa pemrograman.
- Jetpack Compose untuk UI.
- Material 3 untuk komponen desain.
- MVVM sebagai pola presentation.
- Clean Architecture sebagai pedoman pemisahan kode.
- Room Database untuk penyimpanan lokal.
- Kotlin Coroutines dan StateFlow untuk pengelolaan data asinkron.

Tidak menggunakan backend untuk MVP.

## 3. Aplikasi Target

Aplikasi yang akan dipantau:

1. Instagram (khusus Reels).
2. YouTube (khusus Shorts).
3. Facebook (khusus Reels).
4. TikTok (halaman For You/video pendek).

Feed biasa tidak boleh dihitung.

## 4. Arsitektur Proyek

Pisahkan kode berdasarkan tanggung jawab:

- data: database dan repository.
- domain: business logic.
- service: Android system services.
- ui: seluruh antarmuka aplikasi.
- overlay: floating counter.

Hindari menempatkan seluruh kode dalam satu file.

## 5. Aturan Video Detection

Ini merupakan fitur inti aplikasi.

Ketentuan:

- Jangan menghitung setiap gerakan swipe sebagai video baru.
- Jangan menghitung event scroll secara langsung tanpa validasi.
- Hitung hanya perpindahan menuju video baru.
- Hindari double counting.
- Jangan menghitung video pada feed biasa.
- Jangan menambah hitungan ketika pengguna membuka aplikasi.
- Jangan menambah hitungan ketika pengguna kembali ke aplikasi.
- Buat mekanisme deteksi terpisah untuk setiap aplikasi target.
- Jika deteksi tidak dapat dipastikan, jangan menambah hitungan.

Gunakan Accessibility Service sesuai API Android dan kebijakan privasi.

## 6. Aturan Database

Gunakan Room Database.

Simpan data yang diperlukan:
- Tanggal penggunaan.
- Nama aplikasi sumber.
- Jumlah video.
- Riwayat penggunaan.

Data harus tersimpan secara lokal.

Jangan mengumpulkan pesan, konten pribadi, atau informasi yang tidak diperlukan.

## 7. Aturan Pengembangan

1. Periksa struktur proyek sebelum mengubah kode.
2. Jangan mengubah konfigurasi yang sudah berfungsi tanpa alasan.
3. Jangan membuat fitur yang belum diminta.
4. Jangan menambahkan dependency yang tidak diperlukan.
5. Pisahkan UI dan business logic.
6. Gunakan penamaan class dan function yang jelas.
7. Hindari duplikasi kode.
8. Gunakan komentar hanya jika memang diperlukan.
9. Pastikan aplikasi dapat di-build setelah perubahan.
10. Laporkan setiap perubahan yang dilakukan.

## 8. Alur Kerja AI Agent

Sebelum mengerjakan fitur:

1. Pahami kebutuhan fitur.
2. Periksa kode yang sudah ada.
3. Jelaskan rencana implementasi.
4. Identifikasi risiko dan perubahan yang diperlukan.
5. Implementasikan fitur.
6. Jalankan build dan pengujian.
7. Laporkan hasil pekerjaan.

Jangan melanjutkan ke fitur berikutnya sebelum fitur saat ini berhasil diuji.

## 9. Prioritas Pengembangan

Urutan pengembangan:

Phase 1: Project Foundation. ✅
Phase 2: Accessibility Monitoring. ✅
Phase 3: Video Detection Engine. ✅
Phase 4: Counter Engine. ✅
Phase 5: Room Database. ✅
Phase 6: Floating Counter. ✅
Phase 7: Dashboard dan Statistics. ✅
Phase 8: Daily Limit. ✅
Phase 9: Blocking System. ✅

Catatan:
- Gamifikasi (streak + achievement) sudah diimplementasikan.
- Release signing + R8 sudah diimplementasikan.
- UI redesign (warm graphite + teal) sudah diimplementasikan.
- Survivability (boot receiver + notifikasi) sudah diimplementasikan.
- Multi-app support (YT Shorts, FB Reels, TikTok) sudah diimplementasikan (detektor terpisah per app).

## 10. Prinsip Utama

Prioritaskan:
- Akurasi.
- Stabilitas.
- Privasi.
- Efisiensi baterai.
- Kemudahan pemeliharaan kode.

Jangan mengorbankan kualitas arsitektur hanya demi menyelesaikan fitur dengan cepat.

