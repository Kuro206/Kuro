# Kuro Study V3.7 — Zeta offline voice pack integration

Source Android lanjutan Kuro Study V3.6. Application ID tetap `id.kanjimaster`, versionCode 19, versionName 3.7. Mode manual V2.0 yang disetujui tetap sama.

## Aset dan backup

Sumber: ZIP audio yang diberikan pengguna, Kuro_Study_Full_VoicePack_Zeta_V2.1.zip. Manifest menyatakan ElevenLabs voice Zeta. Seluruh 283 M4A diverifikasi SHA-256 sesuai manifest, AAC 44.100 Hz mono, dan berhasil didekode secara independen.

- Backup lengkap 11 file Hime lama (8 audio dan 3 ilustrasi) ada di paket privat Kuro_Study_v37_Zeta_Project.zip pada backup_assets/hime_legacy/. Tidak ditambahkan ke repo publik atau APK; tiga PNG tidak diduplikasi.
- `app/src/main/assets/hime/`: 8 klip utama Zeta beserta 3 ilustrasi lama yang dipertahankan tanpa perubahan.
- `hime/tutorial/`: 8 narasi.
- `hime/reactions/`: 12 klip.
- `hime/results/`: 5 klip.
- `hime/vocabulary/`: 250 klip, setiap entri words.txt cocok secara eksak.
- `voicepack_audit/manifest.json`: manifest runtime ringkas untuk memeriksa hash dan pemetaan, tanpa ID internal request atau informasi akun. Manifest lengkap, QA sumber, master WAV/MP3 dan generator tetap di paket privat asli; tidak masuk APK atau repo publik.

Total audio M4A aplikasi: 283 file, 4.238.599 byte sebelum packaging. Data words.txt, PNG hasil dan seluruh source manual tidak diubah.

## Integrasi playback yang aktif

1. Tutorial voice menggunakan 8 klip guide_01–08 Zeta, sesuai langkah UI. Slot guide_06 menjadi 4 detik karena durasi klip 3,64 detik, langkah lain tetap 3,5 detik. Skip dialog tetap berfungsi. Pause/resume mengulang langkah aktif agar narasi tidak terpotong.
2. Reveal dan koreksi setelah tiga jawaban salah menggunakan prefiks `hime/reactions/reveal_01.m4a`, lalu klip kosakata yang benar. Teks hiragana, romaji, arti, dan indikator nyawa tetap ditampilkan.
3. ZetaVocabulary.java dipetakan berdasarkan kanji, hiragana dan arti dari manifest, bukan indeks hasil acak atau hiragana saja. Homofon dibedakan.
4. MediaPlayer lokal memutar klip berurutan. SpeechRecognizer dilepas sebelum correction dan tidak menerima suara Zeta. Callback completion/timeout/cancellation dijaga dengan token agar tidak menggandakan advance. Layar koreksi mempertahankan jeda sebelumnya (minimal 4,5 detik dari tampilan koreksi dan 0,7 detik setelah pemutaran selesai). Jika audio hilang/gagal, UI menunjukkan kegagalan audio tanpa TTS pengganti.
5. Pada nyawa nol akibat Reveal atau salah, jawaban tetap dibacakan sebelum sesi berakhir. Skor, jumlah nyawa, aturan repeat, target dan ambang lulus mengikuti kode voice V3.6.
6. Hasil lulus: result_jajan → results/result_proud. Gagal: result_etto; saat pengguna mengetuk untuk disemangati, result_daijoubu → results/result_fail.
7. Aset reaksi benar/salah/skip, last_life, game_over, dan beberapa hasil tambahan tersedia tetapi tidak otomatis diputar pada event baru di versi ini, agar mekanisme timing latihan lama tidak berubah tanpa persetujuan. Tone benar/salah lama tetap dipertahankan.
8. Android TTS untuk pembacaan jawaban sudah dihapus; mode manual tetap silent. Tidak ada ElevenLabs API saat playback. Speech recognition Android sendiri masih bergantung pada layanan/perangkat dan belum dijamin offline.

## Build APK

1. Ekstrak ZIP; buka folder Kuro_Study_v37_Zeta_Project yang memuat settings.gradle.
2. Gunakan JDK 17, Android SDK Platform 35, AGP 8.7.3, Gradle 8.10.2.
3. Jalankan `gradle --no-daemon --stacktrace assembleDebug`, atau Build > Build APK(s) di Android Studio.
4. Hasil: `app/build/outputs/apk/debug/app-debug.apk`. Salinan boleh dinamai `Kuro_Study_v3.7_Zeta_debug.apk`.
5. Cek manifest APK (versionName 3.7/versionCode 19), signing, serta daftar assets. M4A disetel noCompress untuk pemutaran AssetFileDescriptor. Pastikan 283 audio ada dan tidak ada backup/master/preview/generator di APK.
6. Uji di POCO F7 sebelum rilis. Jangan uninstall APK lama tanpa backup data. Signing key lama tidak tersedia dalam ZIP, sehingga update in-place belum dijamin.

## Pengujian lokal

```sh
node tests/manual_logic.cjs
python3 tests/verify_zeta.py
```

Pengujian kedua memverifikasi mapping, backup, hash serta batas packaging; tambahkan `--decode` bila FFmpeg/FFprobe terpasang untuk pemeriksaan audio seluruh klip. Tidak menggantikan compile Java/Gradle atau pengujian di perangkat.

Status: integrasi source dan validasi aset selesai. Build APK dan tes Android aktual belum dilakukan karena SDK, Gradle dan javac tidak tersedia di lingkungan saat ini. Build dan push dilakukan oleh agent melalui SSH; status aktual ditentukan oleh log dan commit hasil eksekusi.
