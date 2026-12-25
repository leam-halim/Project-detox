# AUDIT.md — Project Detox

**Tanggal audit:** 2026-12-01  
**Terakhir diperbarui:** 2026-12-25 (setelah Batch 0–5 + gamifikasi + UI redesign + survivability + multi-app)  
**Cakupan:** seluruh source `app/src` (main + test), Manifest, accessibility config, Gradle  
**Fokus:** fungsi & fitur (bukan UI/UX)  
**Target app saat ini:** Instagram Reels, YouTube Shorts, Facebook Reels, TikTok  
**Unit test terakhir:** 229 tests, 0 failures (`./gradlew :app:testDebugUnitTest`)  
**Status:** Batch 0–5 + multi-app sudah diimplementasikan — lihat §9.

> **Catatan:** sebagian besar isi §3 dan §4 di bawah sudah diperbaiki setelah laporan awal.  
> §9 berisi status terkini per item.

---

## 0. Peta fitur vs prioritas produk

| # | Prioritas produk | Status ringkas |
|---|------------------|----------------|
| 1 | Core Functionality (deteksi + counter) | Selesai & teruji (unit), with known quirks |
| 2 | Fitur wellbeing (limit, warning, block) | **Belum diimplementasikan** |
| 3 | Statistik & gamifikasi | Statistik selesai; **gamifikasi belum ada** |
| 4 | Stabilitas & keamanan | **Banyak gap** (crash path, bank, log, signing) |
| 5 | Penyempurnaan UI/UX | Di luar scope audit ini |
| 6 | Multi-App Support | **Selesai** (detektor per app + packageNames) |
| 7 | Distribusi APK Release | **Belum ada** signing/ProGuard |

---

## 1. Sudah selesai dan teruji

Fitur yang implementasinya ada **dan** punya unit test yang membuktikan perilakunya.

### 1.1 Deteksi halaman Instagram Reels

| Item | Bukti |
|------|-------|
| Klasifier package + view ID + tab terpilih | `InstagramReelsDetector.kt` (detect → `REELS_DETECTED` / `APP_ACTIVE` / `PAGE_UNKNOWN` / `APP_NOT_ACTIVE`) |
| Unit test 11 kasus | `InstagramReelsDetectorTest.kt` |
| Filter event scroll hanya Instagram | `DetoxAccessibilityService.kt:100-115` |
| Dedupe status publish (transisi saja) | `DetoxAccessibilityService.kt:203-217` (`lastPublishedStatus`) |

**Catatan jujur:** heuristik ID (`clips_tab`, `reels_clips`, `clips_viewer`, `reels_viewer`) — rapuh terhadap update UI Instagram; belum teruji di instrumentation/device dalam suite test (device test manual pernah dilakukan di TECNO CAMON 40, di luar unit test).

### 1.2 Mesin hitung video (VideoDetectionEngine)

| Aturan | Status unit test |
|--------|------------------|
| Swipe maju (index naik) = video baru | ✅ |
| Scroll duplikat / index sama = tidak dihitung | ✅ |
| Rewind kecil (1–3) = rewatch, tidak dihitung | ✅ |
| Rewind besar = reset, tidak dihitung | ✅ |
| Index tidak valid → `DETECTION_UNCERTAIN`, tidak dihitung | ✅ |
| Masuk Reels = `first_video_on_reels_entry` (+1) | ✅ |
| Re-entry ≤ 3 didebounce, tidak dobel | ✅ |
| Re-entry > 3 dkk dihitung ulang sebagai entry | ✅ |
| Pause → resume di Reels tidak menghitung ulang | ✅ |
| Sumber scroll non-VIEWPager diabaikan | ✅ |
| Disabled/PAUSED tidak menghitung | ✅ |

- Implementasi: `VideoDetectionEngine.kt` (state machine murni)
- Test: `VideoDetectionEngineTest.kt` — **22 tests**

### 1.3 CounterEngine (persist gate)

| Aturan | Test |
|--------|------|
| Event pertama menambah count | ✅ |
| Event ID duplikat ditolak | ✅ |
| Monitoring PAUSED / DISABLED tidak menambah | ✅ |
| Tanggal & package terpisah | ✅ |
| Dua event berurutan tidak kehilangan update | ✅ |

- Implementasi: `CounterEngine.kt` (dedupe set in-memory + gate monitoring)
- Test: `CounterEngineTest.kt` — **8 tests**

### 1.4 Room Database & repository

| Item | Bukti |
|------|-------|
| Tabel `daily_usage`, unique `(date, package_name)` | `DailyUsageEntity.kt:8-21` |
| Upsert atomik `@Transaction` insert-IGNORE + `UPDATE ... +delta` | `DailyUsageDao.kt:35-50` |
| Flow per tanggal / rentang / total | `DailyUsageDao.kt`, `DailyUsageRepository.kt` |
| Test persistensi, rentang, total flow | `DailyUsageRepositoryTest.kt` — **9 tests** |
| Tanggal ISO string + zone system | `DailyUsageRepositoryImpl.kt` |

**“Reset harian”** — lihat §4: **bukan scheduler**, tapi query-per-tanggal. Write selalu pakai tanggal event (`CounterEngine.kt:21`) sehingga **data setelah tengah malam masuk hari baru**. UI yang bisa basi (§4.2).

### 1.5 Statistik dashboard

| Fitur | Logic | Test |
|-------|-------|------|
| Breakdown per-app hari ini | `DashboardSummary.appBreakdown` | ✅ 8 tests di `DashboardSummaryTest.kt` |
| Riwayat 7 hari (zero-fill) | `DashboardSummary.dailyTotals` | ✅ |
| Ringkasan week/month (total + rata-rata) | `DashboardSummary.periodSummary` | ✅ |
| Wiring Room → `HomeUiState` | `HomeViewModel` | ✅ 2 tests (`HomeViewModelTest.kt`) |
| UI Statistics menampilkan data real | `StatisticsScreen` + sections | Terbukti terhubung ViewModel (bukan mock) |

### 1.6 Pause / Resume (in-process)

| Item | Bukti |
|------|-------|
| Tombol Home & Settings benar-benar panggil holder | `HomeScreen.kt`, `AccessibilitySection.kt`, `HomeViewModel.kt:84-90` |
| Gate di engine + counter | `VideoDetectionEngine`, `CounterEngine.kt:18` |
| State machine diuji | `MonitoringStateHolderTest.kt` — **8 tests** |
| Consent dialog resume | `AccessibilitySection.kt` |

**Batasan:** state **tidak persist** — lihat §4.1.

### 1.7 Dynamic Island (overlay counter)

| Item | Bukti |
|------|-------|
| Policy show hanya `ACTIVE && REELS_DETECTED` + overlay permission | `IslandPolicy.kt` + **6 tests** |
| Posisi di bawah cutout kamera (1px gap), fallback status bar | `IslandPosition.kt` + **7 tests**; device-verified y=100 (cutout 99) |
| Compact/expand + animasi count | `DynamicIslandOverlay.kt` (teruji manual di device; **tidak ada unit test render**) |
| Data real dari Room + holders | `combine(...)` di `DynamicIslandOverlay.kt:71-80` |

### 1.8 Privasi (klaim yang didukung kode)

- Tidak ada penyimpanan pesan/konten/komentar — hanya `viewIdResourceName` + `className` sementara.
- Tidak ada `SharedPreferences`/`DataStore`/network.
- Non-Instagram → tidak dibaca tree-nya (`DetoxAccessibilityService.kt:159-161`).

---

## 2. Sudah diimplementasikan tetapi belum teruji

Fitur/logic sudah ada di kode, tetapi **tidak dibuktikan unit test** dan/atau **belum diverifikasi menyeluruh di device**.

| # | Area | Yang ada | Gap pengujian |
|---|------|----------|---------------|
| 2.1 | `DetoxAccessibilityService` (routing event, throttle 500ms, BFS node, publish status) | Full implementation | **Nol test** (service tidak diuji; hanya detector + engine terpisah) |
| 2.2 | `DynamicIslandOverlay` render/expand/count-up/cutout correct | Full + device smoke | Tidak ada unit test overlay class (hanya `IslandPolicy`/`IslandPosition`) |
| 2.3 | Pause via tombol UI → ViewModel → holder | Wiring nyata | Tidak ada test ViewModel.pause/resume; hanya holder |
| 2.4 | Statistik di UI (breakdown, chart, summary) | Data real | Compose UI tidak diuji; hanya ViewModel level |
| 2.5 | Counter async di service (`counterScope` + IO) | `DetoxAccessibilityService.kt:48-55` | Race pause-vs-persist, failure path **tidak diuji** |
| 2.6 | Deteksi Reels di **device fisik** | Pernah manual (TECNO) | Tidak ada instrumentation test; regresi IG update tak terdeteksi CI |
| 2.7 | Compat “app perbankan” (perilaku nyata) | Tidak ada kode khusus; non-IG diabaikan untuk baca tree | **Belum pernah diuji** membuka bank saat service aktif (peringatan accessibility bank, dsb.) |
| 2.8 | Room migration path | v1 saja, `exportSchema=false` | Belum ada migration test (wajar di v1; risiko masa depan) |

---

## 3. Belum diimplementasikan

Tidak ada kode, string, test, atau dependency pendukung (grep terverifikasi nihil).

| # | Fitur | Prioritas produk | Catatan |
|---|-------|------------------|---------|
| 3.1 | **Daily Limit** (nilai batas, penyimpanan, UI setelan) | Prioritas 2 | Phase 8 AGENTS.md. Nol match `limit`/`batas`. Tidak ada DataStore/SharedPreferences sama sekali |
| 3.2 | **Sistem peringatan** (notifikasi/overlay saat mendekati/batas) | Prioritas 2 | Nol `NotificationManager` / `POST_NOTIFICATIONS` |
| 3.3 | **Blocking Reels** (cegah akses saat limit tercapai) | Prioritas 2 | Phase 9. Nol mekanisme block |
| 3.4 | **Gamification** (streak, badge, level, skor, goal) | Prioritas 3 | Nol match di main+test+res |
| 3.5 | **Reset harian terjadwal** (evaluasi tengah malam untuk UI) | Prioritas 2/4 | Write per-event sudah benar; UI/overlay perlu re-query tanggal (lihat §4.2) |
| 3.6 | **Foreground service / boot receiver / battery exemption** | Prioritas 4 | Nol di Manifest & source |
| 3.7 | **Filter package accessibility (`packageNames`)** | Prioritas 4 | Service terima event **semua app** |
| 3.8 | **Penanganan secure window / daftar exclude bank** | Prioritas 4 | Nol `FLAG_SECURE`/`isSecure`/list bank |
| 3.9 | **Persistensi pause state** | Prioritas 4 | In-memory saja |
| 3.10 | **Release: signing config, ProGuard/R8 rules, gate log** | Prioritas 7 | Nol `signingConfigs`; nol file proguard; 25 `Log.i` tanpa `BuildConfig.DEBUG` |
| 3.11 | **Request runtime overlay permission** | Prioritas 4/5 | `SYSTEM_ALERT_WINDOW` dideklarasikan, **tidak pernah diminta** — island bisa diam-diam mati |
| 3.12 | Multi-app (YT Shorts, FB Reels, TikTok) | Prioritas 6 | **Sengaja ditunda**; UI sudah menampilkan 4 app (dekoratif — lihat §4.5) |

---

## 4. Bermasalah dan perlu diperbaiki

### 4.1 HIGH — Pause hilang saat service reconnect

- **Masalah:** `MonitoringStateHolder.setServiceConnected(true)` selalu paksa `ACTIVE`, menimpa `PAUSED`.
- **Lokasi:** `MonitoringStateHolder.kt:14-16`, dipanggil `DetoxAccessibilityService.kt:59`.
- **Dampak:** user mempause → OEM/rebind service → monitoring aktif lagi tanpa disadari.
- **Bukti test:** `MonitoringStateHolderTest` reconnect → ACTIVE (mendokumentasikan bug sebagai perilaku saat ini).
- **Perbaikan usulan:** pisahkan `serviceConnected` dari `desiredState`; restore `desiredState` saat connect; persist `desiredState` (DataStore).

### 4.2 HIGH — Tanggal UI/overlay bisa basi lewat tengah malam

- **Masalah:** `HomeViewModel.init` dan `DynamicIslandOverlay.start()` mengambil `LocalDate.now()` **sekali**. Flow Room memakai date parameter tetap.
- **Lokasi:** `HomeViewModel.kt:46-49`, `DynamicIslandOverlay.kt:76`.
- **Dampak:** setelah 00.00, dashboard/island tetap menampilkan total **kemarin** sampai process/VMA baru. Write counter **sudah benar** (per-event date) — jadi data OK, tampilan yang salah.
- **Perbaikan usulan:** recompute tanggal pada setiap emission atau listen `ACTION_DATE_CHANGED`/`ACTION_TIME_TICK`; atau query `WHERE date = :today` dengan today di-resolve tiap event.

### 4.3 HIGH — Crash path: exception DB di counterScope

- **Masalah:** `counterScope.launch { counterEngine.onVideoCounted(...) }` tanpa try/catch; `CounterEngine` **rethrow** saat DB gagal → uncaught → crash.
- **Lokasi:** `DetoxAccessibilityService.kt:48-55`, `CounterEngine.kt:25-27`.
- **Perbaikan usulan:** catch + log di service; jangan rethrow dari callback; opsional retry queue.

### 4.4 HIGH — Kompatibilitas aplikasi perbankan / secure app

**Temuan (jujur):**

| Aspek | Fakta |
|-------|-------|
| Baca konten bank | Tidak — package non-IG → `APP_NOT_ACTIVE`, tree tidak di-walk (`DetoxAccessibilityService.kt:159-161`) |
| `packageNames` di config | **Tidak ada** → event **semua app** masuk proses (`accessibility_service_config.xml`) |
| `canRetrieveWindowContent` + `flagRetrieveInteractiveWindows` + `flagIncludeNotImportantViews` | **Aktif** → banyak app bank mendeteksi accessibility “kuat” dan memperingatkan/memblokir |
| `FLAG_SECURE` / `isSecure` / exclude list | **Tidak ada** |
| Overlay di atas layar bank | Tidak muncul (policy hanya saat Reels) — **asal** overlay permission granted |
| Uji fisik buka bank | **Belum dilakukan** |

- **Risiko utama:** bukan “membaca data bank”, tapi **service terlihat aktif/berbahaya** bagi app bank + privacy prompt system.
- **Perbaikan usulan (bertahap):**
  1. Set `serviceInfo.packageNames = ["com.instagram.android"]` (config atau runtime) — event OS hanya IG (paling penting, hemat baterai juga).
  2. Eksplisit skip window `isSecure` / FLAG_SECURE.
  3. (Opsional) pause otomatis saat app terdaftar foreground — perlu UsageStats atau tetap package-filter.
  4. Uji manual di 1–2 app bank populer; catat perilaku.

### 4.5 MEDIUM — UI menampilkan 4 aplikasi padahal hanya IG yang didukung

- **Masalah:** `HomeUiState.monitoredApps` hardcode 4 app; strings sudah jujur “hanya Instagram”, tapi list visual menyesatkan.
- **Lokasi:** `HomeUiState.kt:9-14`, `HomeScreen.kt`, `SettingsScreen.kt`.
- **Dampak:** pengguna mengira YT/FB/TikTok terpantau.
- **Perbaikan (bukan redesign):** tandai status “segera”/“belum aktif” atau tampilkan hanya Instagram — keputusan produk.

### 4.6 MEDIUM — Overlay collector bisa leak / dobel

- **Masalah:** `islandOverlay.start()` tiap `onServiceConnected`; `stop()` hanya di `onDestroy` dan **tidak membatalkan job collect**.
- **Lokasi:** `DetoxAccessibilityService.kt:60,123-127`; `DynamicIslandOverlay.kt:71-87`.
- **Dampak:** rebind tanpa destroy → N collector; race re-attach setelah stop.
- **Perbaikan:** idempotent start (cancel job lama dulu), cancel collector di `stop()`.

### 4.7 MEDIUM — `first_video_on_reels_entry` bisa over-count

- **Masalah:** setiap masuk Reels (setelah debounce 3s) selalu +1, meski video sama. Status oscillate Reels ↔ non-Reels (tab flap, notification shade, dsb.) dengan jeda >3s menambah hitungan.
- **Lokasi:** `VideoDetectionEngine.kt:116-123`.
- **Status:** perilaku **diuji dan disengaja** — tapi product-wise perlu dikonfirmasi: apakah “1 video saat buka Reels” memang diinginkan?
- **Perbaikan opsional:** hanya count entry jika ada bukti scroll/index; atau persist last index per sesi.

### 4.8 MEDIUM — Hilang count saat race pause / gagal persist

- **Masalah:** emit event → async cek monitoring; jika pause di antaranya, event hilang permanen. Gagal DB → ID dihapus tapi event tidak di-requeue.
- **Lokasi:** `CounterEngine.kt:18,25-27`; service `:48-55`.
- **Perbaikan:** queue retry; atau cek monitoring sebelum emit di engine.

### 4.9 MEDIUM — Stale `REELS_DETECTED` saat app Detox foreground

- **Masalah:** buka app sendiri → status terakhir dipertahankan (bukan di-clear).
- **Lokasi:** `DetoxAccessibilityService.kt:154-157`.
- **Dampak:** island bisa overlay dashboard sendiri; watching engine tetap true.
- **Perbaikan:** publish `APP_NOT_ACTIVE` atau status khusus saat own-app foreground.

### 4.10 MEDIUM — Tidak ada survivability (reboot / OEM kill)

- **Fakta:** tanpa foreground service, boot receiver, battery exemption, atau deteksi service mati.
- **Dampak:** setelah reboot/OEM, monitoring bisa mati permanen sampai user buka ulang accessibility settings.
- **Perbaikan bertahap:** (a) cek status saat app dibuka + prompt; (b) `ACTION_IGNORE_BATTERY_OPTIMIZATION` guidance; (c) pertimbangkan FGS `specialUse` hanya jika product butuh — trade-off baterai & Play policy.

### 4.11 MEDIUM — Log selalu aktif di release

- 25 call site `Log.i` termasuk dump viewId Instagram tiap perubahan struktur.
- **Perbaikan:** gate `if (BuildConfig.DEBUG)` atau turunkan ke `Log.d` + strip di release.

### 4.12 LOW — Room: tanpa migration & `exportSchema=false`

- Aman di v1; perubahan skema ke depan tanpa migration = crash.
- **Perbaikan:** `exportSchema=true` + folder schema + migration saat v2.

### 4.13 LOW — Dedupe set `processedEventIds` unbounded

- Tumbuh selama process hidup. **Perbaikan:** LRU/size cap atau berbasis timestamp.

### 4.14 LOW — Overlay permission tidak diminta runtime

- Island silent-off jika belum grant. **Perbaikan:** intent `ACTION_MANAGE_OVERLAY_PERMISSION` dari settings/home.

### 4.15 LOW — `observeTotalForPackage` dead code; `incrementCount` return value diabaikan

- Bersih-bersih + assert rows affected > 0 (opsional).

---

## 5. Ringkasan pengujian per fitur

| Fitur | Unit test | Device test | Verdict |
|-------|-----------|-------------|---------|
| Deteksi Reels | 11 | Manual (TECNO) | ✅ teruji |
| Engine hitung | 22 | Manual | ✅ teruji |
| Counter + DB | 8 + 9 | Manual | ✅ teruji |
| Stats aggregation | 8 + 2 | Manual | ✅ teruji |
| Pause holder | 8 | Manual | ✅ (persist belum) |
| Island policy/position | 6 + 7 | Manual | ✅ |
| Island render/expand | — | Manual | ⚠️ sebagian |
| AccessibilityService | — | — | ❌ |
| Daily Limit | — | — | ❌ belum ada |
| Warning / notification | — | — | ❌ belum ada |
| Blocking | — | — | ❌ belum ada |
| Gamifikasi | — | — | ❌ belum ada |
| Boot/OEM survival | — | — | ❌ belum ada |
| Bank app | — | — | ❌ belum ada |
| Release build hygiene | — | — | ❌ belum ada |

---

## 6. Rekomendasi urutan pengembangan

Urutan berdasarkan **ketergantungan teknis** + **prioritas produk** (tanpa multi-app, tanpa redesign UI).

### Batch 0 — Fondasi kebenaran data (tanpa fitur baru)
> Ketergantungan: semua fitur limit/statistik/gamifikasi bergantung pada angka hari ini yang benar + pause yang jujur.

1. **Fix tanggal basi (§4.2)** — dashboard & island selalu “hari ini”.  
2. **Fix pause persist + tidak ditimpa reconnect (§4.1)** — `desiredState` + DataStore kecil.  
3. **Fix crash counter (§4.3)** + race lost-count (§4.8) — jangan sampai limit salah karena count hilang/panic.  
4. **Idempotent overlay start/stop (§4.6)** + stale status own-app (§4.9).

**Keluaran:** angka hari ini & pause bisa dipercaya; service tidak crash.  
**Test:** unit untuk date rollover, desiredState, retry counter; regression engine tetap 22+.

### Batch 1 — Stabilitas service & kompatibilitas bank (prioritas 4)
5. **`packageNames=["com.instagram.android"]`** di accessibility config (§4.4) — sekaligus hemat baterai.  
6. **Skip secure window** + daftar exclude opsional.  
7. **Gate log release (§4.11)**.  
8. **Status check saat app dibuka** (service mati? → prompt) + optional battery-optimization guidance (§4.10).  
9. **Uji fisik 1–2 app bank** + catat hasil di laporan.

**Ketergantungan:** sebelum Daily Limit/Blocking, service harus stabil & tidak bikin app bank menolak.

### Batch 2 — Daily Limit + peringatan (prioritas 2)
> Ketergantungan: butuh Batch 0 (count benar) + Batch 1 (service stabil). Storage baru: DataStore (limit value) — pertama kali di proyek.

10. **Penyimpanan limit** (DataStore) + UI setelan sederhana di Settings (bukan redesign — field tambahan).  
11. **Domain check limit** di CounterEngine/observer: total hari ini ≥ limit → state `LIMIT_REACHED`.  
12. **Peringatan** mendekati limit (mis. 80%) + **notifikasi** (perlu `POST_NOTIFICATIONS` + channel) dan/atau badge di island.  
13. Unit test: threshold, persist, flow ke UI.

### Batch 3 — Blocking Reels (prioritas 2)
> Ketergantungan: Batch 2 (state limit harus ada).

14. Saat `LIMIT_REACHED`: accessibility **tolak scroll count** + tampilkan **overlay/dialog block** di atas Reels (bukan redesign screen lain).  
15. Opsi “hari ini saja” / reset manual.  
16. Test: engine tidak count saat blocked; UI block muncul/hilang.

### Batch 4 — Statistik lanjutan + Gamifikasi (prioritas 3)
> Ketergantungan: data harian akurat (Batch 0); tidak butuh limit.

17. **Streak hari di bawah limit / konsistensi** (deret dari `dailyTotals`).  
18. **Achievement sederhana** (mis. “7 hari berturut”), badge di Stats.  
19. Bandingkan minggu ini vs minggu lalu (query range sudah ada).  
20. Test murni di `DashboardSummary`/domain baru.

### Batch 5 — Distribusi APK Release (prioritas 7)
> Ketergantungan: setelah fitur inti stabil; boleh paralel teknis di akhir.

21. `signingConfigs` (keystore, jangan commit secret).  
22. ProGuard/R8 rules + verify `assembleRelease`.  
23. Naikkan `versionCode`/`versionName`; bersihkan log; review permissions.  
24. Smoke test release di device fisik.

### Sengaja ditunda (sesuai instruksi)
- **Multi-app support** — jangan disentuh di batch di atas.  
- **Redesign UI/UX** — di luar scope; Batch 2 hanya menambah field/section fungsional.

### Ketergantungan (ringkas)

```
Batch 0 (data jujur: date, pause, crash)
    ├──→ Batch 1 (stabilitas + bank + log)
    │        └──→ Batch 2 (Daily Limit + warning)
    │                 └──→ Batch 3 (Blocking)
    ├──→ Batch 4 (statistik + gamifikasi)  [bisa paralel setelah 0]
    └──→ Batch 5 (release hygiene)         [bisa paralel; ideal setelah 1–3]
```

---

## 7. Pertanyaan yang perlu keputusan Anda sebelum kode

1. **`first_video_on_reels_entry`**: apakah +1 saat membuka Reels (tanpa swipe) memang kebijakan produk? (Jika tidak, ubah di Batch 0.)  
2. **Daftar 4 aplikasi di UI**: sembunyikan yang belum aktif, atau beri label “segera”?  
3. **Daily Limit**: notifikasi saja, overlay island, atau keduanya? Batas default berapa?  
4. **Blocking**: overlay penuh di Reels, atau cukup tolak hitung + peringatan?  
5. **Bank**: cukup `packageNames=Instagram` saja, atau juga minta user pause manual saat buka bank?

---

## 8. Lampiran — file yang diperiksa (utama)

**Domain:** `CounterEngine`, `DashboardSummary`, `AppDisplayNames`, `model/*`  
**Data:** `DailyUsageEntity/Dao/DetoxDatabase`, `DailyUsageRepository(Impl)`, `DataContainer`  
**Service:** `DetoxAccessibilityService`, `VideoDetectionEngine`, `MultiAppSurfaceDetector` + per-app detectors, holders  
**Overlay:** `DynamicIslandOverlay`, `IslandPolicy`, `IslandPosition`  
**UI:** `AppRoot`, `HomeViewModel/UiState`, sections, `SettingsScreen`, `StatisticsScreen`  
**Config:** `AndroidManifest.xml`, `accessibility_service_config.xml`, `app/build.gradle.kts`  
**Tests:** 10 file unit test (82 assertions total)

---

## 9. Status terkini (2026-12-25)

| Batch / Item | Status | Bukti |
|--------------|--------|-------|
| Batch 0 — date basi, pause persist, crash counter, overlay leak, own-app status | ✅ | `TodayFlow`, `MonitoringStateHolder`, service try/catch, idempotent start/stop, `MainActivity.onResume` |
| Batch 1 — `packageNames=IG`, exclude bank, gate log, status check saat app dibuka | ✅ | `accessibility_service_config.xml`, `EXCLUDED_PACKAGES`, `AppLog`, `AppRoot` |
| Batch 2 — Daily Limit + notifikasi 80%/100% | ✅ | `DailyLimitStore`, `LimitNotifier`, `DailyLimitPolicy` |
| Batch 3 — Blocking Reels + challenge | ✅ | `ReelsBlockOverlay`, `LimitBlockHolder`, `BlockPolicy` |
| Batch 4 — Streak + achievement | ✅ | `StreakPolicy`, `AchievementPolicy`, Stats UI |
| Batch 5 — Signing + R8 | ✅ | `keystore.properties`, `rules.keep`, `assembleRelease` |
| §4.10 Survivability boot | ✅ | `BootReceiver` + notifikasi saat service mati pasca-boot/update |
| Overlay permission request | ✅ | Settings card + Home `OverlayOffCard` |
| UI redesign | ✅ | warm graphite + teal (`ded2ca1`) |
| Multi-app (YT/FB/TikTok) | ✅ | `MultiAppSurfaceDetector`, per-app detectors, `packageNames` 5 package (IG/YT/FB/musically/trill), engine per-package + scrollY fallback, device smoke IG+YT+FB+TikTok (Redmi 9 + Tecno CM5) |
| Merge `dev/next-update` → `main` | ✅ | fast-forward `5139f42..3eca58f`, ter-push ke origin |
| Room migration foundation | ✅ | `exportSchema=true`, KSP `room.schemaLocation` → `app/schemas/.../1.json`, assets utk androidTest, `DetoxDatabaseMigrationTest` scaffolding (`room-testing`) |
| Unit test pause/resume via ViewModel | ✅ | `HomeViewModelTest` +3 test (pause, resume, reconnect-persist) — total **229 tests, 0 failures** |
| Uji fisik app bank | ✅ | TECNO CM5, 2026-12-25: DANA (`id.dana`), Jago, BNI Wondr, GoPay — tanpa warning a11y, tanpa overlay Detox, service `Crashed services: {}`. Jago screencap hitam = FLAG_SECURE app. Catatan: `EXCLUDED_PACKAGES` memuat `com.dana`/`com.gojek.app` (nama package basi) — tidak berpengaruh karena `packageNames` filter sudah batasi ke 5 package target |
| Keputusan produk §7 | ✅ | lihat §10 |

**Unit test:** 229 tests, 0 failures.

---

## 10. Keputusan produk (2026-12-25)

Dijawab pemilik produk menutup §7 audit:

1. **`first_video_on_reels_entry`** — **Pertahankan +1 saat membuka Reels** (tanpa swipe). Kebijakan produk disengaja; test di `VideoDetectionEngineTest` dipertahankan.
2. **Daftar 4 aplikasi di UI** — Tidak relevan lagi: multi-app sudah aktif (IG/YT/FB/TikTok semuanya dipantau).
3. **Daily Limit** — Sudah terimplementasi: notifikasi 80%/100% + status di Home (Batch 2).
4. **Blocking** — Sudah terimplementasi: overlay penuh + challenge (Batch 3).
5. **Bank** — **Cukup package filter + exclude list** yang sudah ada; tanpa pause otomatis foreground. Uji fisik manual untuk verifikasi.

---

*Laporan audit awal (§0–§8) dipertahankan sebagai rekam jejak; status terkini di §9–§10.*
