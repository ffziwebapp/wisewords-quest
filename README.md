# WiseWords Quest 🦉📖

Aplikasi Android untuk siswa SMP yang ingin menguasai dua buku dalam **8 bulan (240 hari)**:

1. **IELTS, TOEFL & TOEIC Vocabulary (2020)**: 307 kosakata akademik. Tiap kata dilengkapi arti bahasa Indonesia, definisi sederhana, cara baca, contoh kalimat beserta terjemahannya, dan suara (Text-to-Speech).
2. **TOEFL Grammar Guide (T. Dickeson)**: 23 aturan grammar. Tiap aturan punya ringkasan berbahasa Indonesia, rumus, contoh, tips, dan 15 soal berpenjelasan (total 345 soal).

Soal kosakata dibuat otomatis dalam 3 tipe (arti kata, definisi, dan isian kalimat). Totalnya lebih dari 900 variasi soal.

> Semua definisi, contoh kalimat, dan soal ditulis ulang dengan bahasa sendiri. Teks buku tidak disalin.

---

## Fitur

| # | Kebutuhan | Implementasi |
|---|---|---|
| 1 | Tampilan menyenangkan | Gradasi warna cerah, maskot **Prof. Owly**, level dan gelar, lencana, *streak* 🔥, konfeti saat misi tuntas, dan tombol suara 🔊 |
| 2 | Target harian dan timer | Misi harian: **hafal 5 kata + 5 soal**. Stopwatch mulai berjalan saat "Mulai Misi" ditekan dan berhenti otomatis setelah kedua bagian selesai. Timer tetap berjalan walaupun aplikasi ditutup. |
| 3 | Dashboard dan pengingat | Tab **Progres** berisi % pemahaman dibanding target 8 bulan, grafik waktu belajar 7 hari, kalender 4 minggu, peta 8 bulan, pemahaman per aturan grammar, dan statistik kosakata. **Pengingat jam 14.00 dan 19.00** muncul setiap hari dan dijadwalkan ulang setelah HP dinyalakan ulang. |
| 4 | Target 8 bulan | Kurikulum 240 hari: Fase 1 (hari 1–138) membahas 6 hari per aturan grammar dan memperkenalkan 5 kata baru per hari. Fase 2 (hari 139–210) mengulang aturan dan kata yang paling lemah. Fase 3 (hari 211–240) berisi tryout campuran. |
| 5 | Penjelasan dan ulang yang salah | Siswa menjawab kelima soal dulu, lalu muncul pembahasan untuk setiap soal. Soal yang salah wajib dikerjakan lagi (pilihan jawabannya diacak) sampai semuanya benar. |
| 6 | Poin bulanan (maks Rp100.000) | Lihat rumus di bawah. Penukaran disetujui orang tua di Mode Orang Tua. |
| 7 | Laporan kegiatan harian | Tab **Kegiatan** berisi pilihan cuci piring, buang sampah, sapu rumah/kamar, menjemur pakaian, main musik, dan lainnya. Ada kolom **jam mulai dan jam selesai** serta catatan. |
| 8 | Nama aplikasi | **WiseWords Quest** |
| 9 | Teori grammar | Kartu **"Teori Grammar Hari Ini"** di Beranda membuka teori lengkap tiap aturan: pengantar, teori langkah demi langkah, tabel rumus, kapan dipakai, kata penanda, perbandingan dengan bahasa Indonesia, kesalahan umum (✗ → ✓), 8 contoh bersuara beserta terjemahan, dan 3 soal cek pemahaman. Teori terbuka sesuai jadwal (1 aturan setiap 6 hari). |

### Rumus konversi poin
- **1 poin = Rp100**. Maksimal **1.000 poin per bulan, setara Rp100.000**. Poin yang melewati batas tidak dihitung.
- Soal benar di percobaan pertama: **+3**. Soal benar setelah diulang: **+1**.
- Kata lulus tes hafalan: **+2 per kata**.
- Misi harian tuntas: **+5**. *Streak* setiap kelipatan 7 hari: **+20**.
- Kegiatan rumah yang disetujui orang tua: **+2**, maksimal 5 kegiatan per hari.
- Lulus cek pemahaman teori grammar (3 soal benar semua): **+2**, sekali per aturan.
- Belajar penuh dalam sehari memberi 30 poin. Selama 30 hari terkumpul sekitar 900 poin. Bonus *streak* dan kegiatan rumah bisa melengkapinya sampai 1.000 poin.

### Mode Orang Tua (PIN 4 angka)
Mode ini berisi ringkasan progres anak, verifikasi kegiatan (setujui atau tolak), penukaran poin bulanan (tandai setelah uang diberikan), dan menu ganti PIN.

---

## Arsitektur
- **Kotlin + Jetpack Compose (Material 3)**, satu modul, minSdk 26 (Android 8.0), targetSdk 35.
- Data disimpan offline di **SQLite** (`SQLiteOpenHelper`, tanpa library tambahan) dan SharedPreferences.
- Konten disimpan di `app/src/main/assets/vocab.json`, `grammar.json`, dan `theory.json` (teori lengkap + 69 soal cek pemahaman).
- Pengingat memakai `AlarmManager.setWindow`, sehingga tidak butuh izin alarm tepat. `BootReceiver` menjadwalkan ulang setelah HP dinyalakan ulang.

```
app/src/main/java/com/wisewords/quest/
├── MainActivity.kt          # TTS dan entry point
├── data/Content.kt          # Memuat konten dan membuat soal
├── data/Db.kt               # SQLite: sesi, jawaban, poin, kegiatan, penukaran
├── logic/Curriculum.kt      # Rencana 240 hari, pemilihan soal, level
├── notify/Reminders.kt      # Pengingat 14.00 dan 19.00
└── ui/                      # Semua layar Compose
```

## Cara build APK

**Android Studio:** buka folder proyek, tunggu Gradle sync, lalu pilih **Build → Build App Bundle(s)/APK(s) → Build APK(s)**.
Untuk APK release yang langsung bisa dipasang, jalankan perintah ini:
```
./gradlew assembleRelease
```
Hasilnya ada di `app/build/outputs/apk/release/app-release.apk`. Build release ditandatangani dengan kunci debug supaya bisa langsung dipasang. Sebelum rilis ke Play Store, ganti dengan keystore Anda sendiri.

**GitHub Actions:** push proyek ke repo GitHub. Workflow `.github/workflows/build-apk.yml` akan membangun APK, dan file-nya bisa diunduh dari tab **Actions → Artifacts**.
Catatan: setiap runner CI membuat kunci debug baru. Jika versi lama sudah terpasang di HP, hapus dulu sebelum memasang APK baru, atau pakai keystore tetap.
