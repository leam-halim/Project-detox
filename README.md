# Project Detox

Aplikasi Android **digital wellbeing** untuk menghitung dan mengendalikan kebiasaan menonton video pendek (doom scrolling).

## Tujuan

- Menghitung jumlah video pendek yang dikonsumsi (Instagram Reels, YouTube Shorts, Facebook Reels, TikTok).
- Membantu pengguna mengontrol kebiasaan scrolling.
- Memberikan statistik penggunaan harian.
- Membatasi konsumsi video pendek harian (peringatan + pemblokiran).

## Fitur

| Fitur | Status |
|-------|--------|
| Deteksi halaman video pendek multi-app (Accessibility Service) | ✅ |
| Mesin hitung video (swipe ke video baru, anti double-count) | ✅ |
| Room Database — riwayat harian per aplikasi | ✅ |
| Statistik dashboard (hari ini, 7 hari, minggu/bulan) | ✅ |
| Pause / Resume monitoring (persist) | ✅ |
| Dynamic Island overlay (counter mengambang) | ✅ |
| Daily Limit + notifikasi (mendekati 80% / tercapai) | ✅ |
| Blocking overlay saat limit tercapai (+ challenge) | ✅ |
| Kompatibilitas app perbankan (package filter + exclude list) | ✅ |
| Gamifikasi (streak, achievement) | ✅ |
| Multi-app (YouTube Shorts, Facebook Reels, TikTok) | ✅ |
| Distribusi APK release (signing, ProGuard/R8) | ✅ |
| Survivability (boot check + notifikasi service mati) | ✅ |
| Redesign UI (warm graphite + teal) | ✅ |

## Target Aplikasi

Empat aplikasi dipantau dengan detektor terpisah:

1. Instagram — Reels
2. YouTube — Shorts
3. Facebook — Reels
4. TikTok — For You / video pendek (`musically` + global `trill`)

Feed biasa tidak dihitung. Hanya perpindahan ke video baru yang menambah count. Jika deteksi tidak pasti, hitungan tidak ditambah.

## Arsitektur

Pola: **MVVM + Clean Architecture** (tanpa backend untuk MVP).

```
app/src/main/java/com/projectdetox/app/
├── data/        Room database, DataStore, repository
├── domain/      Business logic murni (CounterEngine, policies, models)
├── service/     Accessibility Service, video detection, holders
├── overlay/     Dynamic Island, block overlay
└── ui/          Jetpack Compose + Material 3 (Home, Statistics, Settings)
```

### Alur data

```
Accessibility Event
    → MultiAppSurfaceDetector (halaman video pendek per app?)
    → VideoDetectionEngine (video baru? state machine per package)
    → CounterEngine (gate monitoring + limit + dedupe)
    → Room (daily_usage)
    → UI / Island / LimitNotifier / BlockOverlay (Flow)
```

## Teknologi

- Kotlin
- Jetpack Compose + Material 3
- Room Database
- DataStore Preferences
- Kotlin Coroutines + StateFlow
- Accessibility Service (deteksi struktur UI aplikasi target)

## Privasi

- Tidak ada backend, tidak ada jaringan.
- Tidak menyimpan pesan, komentar, caption, atau data pribadi.
- Hanya metadata struktur UI (view ID, class name) untuk mendeteksi halaman video pendek.
- Event hanya diproses untuk package target (`packageNames` di accessibility config): Instagram, YouTube, Facebook, TikTok (musically + trill).

## Build & Test

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Unit test: **229 tests, 0 failures** (detectors, engine, counter, DB, limit, block, policy, survival, ViewModel pause/resume).

## Lisensi

Private — semua hak dilindungi.
