# Roadmap WakeRep

Status per 2 Desember 2026. Pengembangan dihentikan sementara setelah M3.

## Selesai

| Tahap | Isi | Branch / PR |
| --- | --- | --- |
| M0 | Fork Upupup sebagai WakeRep, self-updater dihapus | `main` |
| M1 | Spike kamera + ML Kit pose + skeleton overlay (launcher debug "WakeRep pose test") | PR #1 `m1-pose-spike` |
| M2 | `SquatClassifier` + `RepCounter` murni dengan unit test, perekaman CSV landmark | PR #2 `m2-rep-counter` |
| M3 | Misi squat di layar dering, fallback ke Math (izin ditolak, kamera gagal, 60 detik tanpa tubuh, 2 menit tanpa repetisi) | `m3-squat-mission` (belum ada PR) |

## Belum dikerjakan

### M4 — fitur v1 lengkap

| ID | Kebutuhan | Prioritas |
| --- | --- | --- |
| F1 | Misi **Jumping jack** (tangan di atas bahu dan jarak kaki > 1,5× lebar bahu = OPEN), repetisi 5–50 | High |
| F6 | Tombol "Uji misi" di editor untuk latihan posisi ponsel | Medium |
| F7 | Petunjuk posisi: "Mundur, seluruh tubuh harus terlihat" / "Nyalakan lampu" | Medium |
| F8 | Kecerahan layar maksimal selama misi kamera | Medium |
| — | Terjemahan Bahasa Indonesia (`values-in/`); saat ini EN + FR | Medium |

### M5 — rilis v1.0

- Uji satu minggu dipakai sendiri di ponsel Android.
- Siapkan keystore rilis, naikkan versi, publikasikan APK di GitHub Releases.

### Setelah v1

- F9: riwayat sederhana (tanggal, misi, jumlah repetisi, durasi). Prioritas Low.
- Mode "kaki saja" bila ponsel di lantai dan tubuh atas tidak terlihat.
- Classifier k-NN bila aturan sudut terlalu sering salah hitung.

## Perlu diuji di perangkat Android

Belum ada perangkat Android; semua di bawah ini baru terverifikasi lewat build, unit test, dan lint.

| Cek | Prioritas |
| --- | --- |
| Kriteria penerimaan PRD §7 dengan APK **release** (R8 dan kode `MlKitAnalyzer`) | High |
| Kamera depan berjalan di atas layar kunci | High |
| Squat terhitung dari tampak depan, bukan hanya samping (foreshortening paha) | High |
| Rekam CSV di launcher debug (10 squat penuh, 10 setengah, 30 detik diam; depan dan samping), taruh di `app/src/test/resources/pose/squat_<N>reps_<label>.csv` untuk kalibrasi ambang | High |
| Rotasi ponsel tidak me-reset hitungan | Medium |
| Telemetri ML Kit tidak crash tanpa izin INTERNET | Medium |

## Masalah kecil yang ditunda

- Mode senyap misi hanya mendapat sinyal saat repetisi terhitung, sehingga lease 30 detik pertama bisa habis sebelum squat pertama.
- Berbaring dengan ponsel dimiringkan mungkin masih bisa meniru posisi berdiri; solusi yang mungkin: cek arah gravitasi dari sensor.
- Frame pertama setelah reset EMA memakai sudut mentah; header CSV tidak divalidasi; penyimpanan MediaStore tanpa `IS_PENDING`; rekaman hilang saat rotasi (debug saja).

## Keputusan terbuka

- Gradle wrapper lokal 9.7.1 (belum di-commit) vs 8.13 di repo.
- Merge PR #1 dan #2 ke `main`, lalu buat PR untuk M3.

## iPhone

Dipertimbangkan lalu ditunda. PWA di iPhone tidak bisa membunyikan alarm saat aplikasi tertutup atau ponsel dalam mode senyap, jadi tidak memenuhi syarat "alarm harus selalu berbunyi". Jalur yang layak adalah aplikasi Swift native (AlarmKit iOS 26 + Vision body pose, logika `RepCounter` diporting dari Kotlin). Namun pemasangan tanpa App Store dengan Apple ID gratis kedaluwarsa setiap 7 hari, sehingga butuh Apple Developer Program ($99/tahun) atau AltStore/SideStore untuk dipakai harian.
