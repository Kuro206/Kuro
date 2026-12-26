# QA — Kuro Study V3.7 Zeta

| Check | Status |
|---|---|
| ZIP audio sumber integritas | PASS |
| Backup privat sebelum overwrite: 8 audio + 3 PNG, byte-identical (tidak dipush) | PASS |
| Aset M4A target 283/283, SHA-256 manifest | PASS |
| ffprobe actual AAC, 44.100 Hz, mono, positive duration | PASS 283/283 |
| ffmpeg independent full decode, no errors | PASS 283/283 |
| Mapping manifest versus 250 entri words.txt, bab 1–50 | PASS 250/250 |
| Homofon terpisah via kanji+reading+meaning | PASS |
| PNG lama dan source manual V3.6 byte-identical | PASS |
| Manual V2.0 JS regression simulation | PASS |
| Koreksi route prefiks + lookup, no TTS, token/mic lifecycle | PASS review statis |
| Source Android/Gradle build, APK installation and actual playback | BELUM |
| Pengucapan seluruh kosakata dan kualitas suara | BELUM diaudit ulang menyeluruh |

Audio didapat dari paket pengguna. Identitas Zeta didukung manifest/QA sumber, bukan verifikasi independen langsung ke akun ElevenLabs. Tidak ada generasi ulang. Metadata teknis telah diperiksa independen.

## Uji APK di POCO F7 yang wajib dilanjutkan

- [ ] Build v3.7 berhasil, signing dan 283 M4A ada dalam APK.
- [ ] Menu manual tetap senyap; seluruh perilaku V3.6 benar.
- [ ] Mode voice mulai; delapan tutorial terdengar Zeta dan tidak terpotong (kecuali pengguna skip).
- [ ] Reveal 先生 memainkan 正解は…… lalu せんせい.
- [ ] Error 3 kali: koreksi membaca kata yang benar menggunakan Zeta.
- [ ] Reveal dan koreksi pada kata di bab lain dan urutan acak tidak salah mengambil audio.
- [ ] Uji homofon 来ます vs 着ます, masing-masing memuat aset tersendiri.
- [ ] Reveal -0,5 nyawa, tiga kesalahan -1 nyawa, skip/repeat/kelulusan tidak berubah.
- [ ] Mikrofon tidak aktif selama koreksi; hasil callback lama dibatalkan saat Back.
- [ ] Nyawa terakhir habis: jawaban diputar sampai selesai, baru tampil hasil.
- [ ] Background/resume tidak menggandakan soal, tidak membiarkan audio terus diputar.
- [ ] Hasil lulus/gagal dan semangat memakai Zeta.
- [ ] Offline playback lokal tanpa pemanggilan API; recognition In airplane mode bergantung layanan Android.
- [ ] Tidak ada Android TTS pembacaan.
- [ ] Backup privat, master, manifest audit, preview, generator tidak ada di APK.

**Keterangan:** seluruh 283 aset dipasang. Aset reaksi tambahan yang belum dihubungkan sengaja tersedia untuk tahap berikutnya; tidak menambah event audio baru pada timing latihan tanpa persetujuan. Build SDK/Gradle belum tersedia, jadi belum ada APK V3.7.
