# Project Detox

Aplikasi Android **digital wellbeing** untuk menghitung dan mengendalikan kebiasaan menonton video pendek (doom scrolling).

## Tujuan

- Menghitung jumlah video pendek yang dikonsumsi (khususnya Instagram Reels).
- Membantu pengguna mengontrol kebiasaan scrolling.
- Memberikan statistik penggunaan harian.
- Membatasi konsumsi video pendek harian (peringatan + pemblokiran).

## Fitur

| Fitur | Status |
|-------|--------|
| Deteksi halaman Instagram Reels (Accessibility Service) | ✅ |
| Mesin hitung video (swipe ke video baru, anti double-count) | ✅ |
| Room Database — riwayat harian per aplikasi | ✅ |
| Statistik dashboard (hari ini, 7 hari, minggu/bulan) | ✅ |
| Pause / Resume monitoring (persist) | ✅ |
| Dynamic Island overlay (counter mengambang) | ✅ |
| Daily Limit + notifikasi (mendekati 80% / tercapai) | ✅ |
| Blocking overlay di Reels saat limit tercapai (+ challenge) | ✅ |
| Kompatibilitas app perbankan (package filter + exclude list) | ✅ |
| Gamifikasi (streak, achievement) | ✅ |
| Multi-app (YouTube Shorts, Facebook Reels, TikTok) | ⏳ ditunda |
| Distribusi APK release (signing, ProGuard/R8) | ✅ |
| Survivability (boot check + notifikasi service mati) | ✅ |
| Redesign UI (warm graphite + teal) | ✅ |

## Target Aplikasi

Saat ini **hanya Instagram Reels** yang dipantau. YouTube Shorts, Facebook Reels, dan TikTok direncanakan menyusul (label "segera" di UI).

Feed biasa tidak dihitung. Hanya perpindahan ke video baru yang menambah count.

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
    → InstagramReelsDetector (halaman Reels?)
    → VideoDetectionEngine (video baru? state machine)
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
- Accessibility Service (deteksi UI Instagram)

## Privasi

- Tidak ada backend, tidak ada jaringan.
- Tidak menyimpan pesan, komentar, caption, atau data pribadi.
- Hanya metadata struktur UI (view ID, class name) untuk mendeteksi halaman Reels.
- Event hanya diproses untuk package Instagram (`packageNames` di accessibility config).

## Build & Test

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Unit test: **179 tests, 0 failures** (detector, engine, counter, DB, limit, block, policy, survival).

## Lisensi

Private — semua hak dilindungi.
