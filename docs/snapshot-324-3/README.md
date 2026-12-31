# Kadan 3.2.4 Snapshot 3 — Core Evolution & Ecosystem Foundation

Build 89 · com.azerostudio.kadan · [Android source](https://github.com/azerodesign/kadan/commit/2584b339c038d5e96aa066bce9e5d108e4035d82)

## Perubahan

- Pengaturan memisahkan Tampilan, Widget, Personalisasi, Sesi Fokus, Suara & Notifikasi, Privasi & Keamanan, Data & Penyimpanan, Panduan Kadan, serta Tentang Kadan. Pratinjau tema tetap tersedia. Pilih Personalisasi untuk membuka Pusat uji fitur dan Tentang Kadan untuk memperbarui aplikasi.
- Knote menampilkan gaya teks langsung saat mengetik. Gunakan toolbar untuk teks tebal, miring, coret, daftar, kotak centang, kutipan, tautan dan kode. Pilih Sisipkan untuk garis bawah, tiga tingkat judul, pemisah, blok kode, tabel, gambar, impor, ekspor atau Markdown lanjutan. Letakkan kursor di tabel yang dibuat editor lalu pilih Tabel untuk membukanya lagi. Impor menambahkan teks UTF-8 ke akhir catatan. Template muncul sebagai lembar pratinjau.
- Dokumen tetap berupa Markdown asli. Tidak ada konversi massal, migrasi Room, atau perubahan format cadangan dan tautan berbagi. Riwayat undo/redo terbatas pada sesi aktif. Autosave menunggu jeda pengetikan 1,2 detik dan judul yang valid. Lampiran tetap dikelola secara lokal. Ekspor Markdown saja tidak menyertakan berkas foto.
- Tugas selesai tetap terlipat saat dibuka. Jarak filter, tombol tambah dan ilustrasi disesuaikan. Widget hari ini menyesuaikan jumlah baris, ringkasan mengutamakan agenda dan progres, sedangkan widget streak menampilkan api, hitungan, target dan petak aktivitas. Atur tema dan gaya per ID widget dari Pengaturan.
- Dynamic Island menyesuaikan lebar dengan area aman, memakai transisi ukuran dan opacity, serta menghormati pengurangan gerak. Suara alarm dan notifikasi dapat mengikuti sistem, memakai pilihan perangkat atau berkas audio. Pengaturan volume dan durasi berlaku untuk alarm aplikasi. Android tetap mengendalikan izin dan channel notifikasi.
- Tampilan pemuatan mengikuti tema dan preferensi gerakan. Statistik komunitas mengambil sumber independen secara paralel. Pembacaan preferensi startup digabung. Tidak ada dependensi Android baru.
- Akun, sinkronisasi, profil publik, League dan hadiah tetap nonaktif. [Kontrak, privasi, batas keamanan dan kebutuhan aset](FOUNDATIONS.md).

## Bukti

[Unit dan screenshot](https://github.com/azerodesign/kadan/actions/runs/52829527076) · [Debug](https://github.com/azerodesign/kadan/actions/runs/52829526979) · [Signing dan emulator](https://github.com/azerodesign/kadan/actions/runs/52829529342)

Robolectric memakai data uji. Pengaturan, template dan tabel direkam oleh tes lokal tambahan pada kode aplikasi yang sama.

[Pengaturan](settings.png) · [Tasks emulator debug](tasks-light.png) · [Editor](visual-note.png) · [Template](templates.png) · [Tabel](table-editor.png) · [Berbagi](knote-sharing.png) · [Suara](sound-profiles.png)

[Streak Glow](streak-glow.png) · [Streak Pixel](streak-pixel.png) · [Hari ini Glow](today-glow.png) · [Hari ini Pixel](today-pixel.png) · [Pill ringkas](island-DARK.png) · [Pill terbuka](island-toggle-DARK.png)

## Batasan dan pemeriksaan perangkat

1. Cadangkan data, perbarui dari Snapshot 2 melalui channel Snapshot dan pastikan tema, alarm, tugas, catatan, pin, label serta lampiran lama tetap tersedia.
2. Coba IME, seleksi, undo, rotasi, tautan dan tabel di layar kecil. Editor visual mendukung subset Markdown. Gaya bertumpuk, HTML seperti garis bawah, tabel eksternal serta pemisah sel dapat tampil berbeda di pembaca lama atau web. Untuk sintaks lanjutan, periksa sumber sebelum mengedit. Dialog tabel menangani hingga 8 kolom dan 40 baris termasuk header.
3. Uji suara bawaan dan impor, izin notifikasi, mode senyap, alarm saat layar terkunci dan setelah reboot. Berkas yang dipindahkan atau dicabut izinnya mungkin perlu dipilih kembali.
4. Bandingkan dua widget dengan override berbeda. Resize dan restart launcher HyperOS. Periksa akses tombol, target streak, ukuran font besar dan posisi pill di sekitar kamera. Uji pengingat, fokus dan pembaruan dengan izin overlay aktif serta mati.
5. Ulangi startup setelah onboarding selesai dan dilewati, serta penggunaan offline. Pengujian perangkat fisik menunggu owner.

## Audit kandidat

- APK universal 3.784.141 byte (3,609 MiB). Build 88 berukuran 3.746.245 byte. Selisih 37.896 byte (+1,01%). DEX terkompresi bertambah 27.030 byte. Semua 14 font TTF dan 5 JSON animasi ditemukan melalui perbandingan hash sumber dengan isi APK.
- SHA-256 APK `cb19538c51fbd1f932ae58d7f5aecfc6d2d9a704f5909b4c5b5cde89e5171338`
- SHA-256 sertifikat produksi `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`. apksigner memvalidasi skema v2. aapt mengonfirmasi ID paket, versi dan status non-debug.
- CI kandidat lulus 104/104 tes. Suite lokal lengkap lulus 109/109 dengan dua tes tambahan untuk registry aset dan pengurangan gerakan, serta tiga tes interaksi untuk navigasi pengaturan, template serta undo/redo, autosave, pelestarian label, pin, waktu pembuatan, lampiran dan pembatalan tabel. Lint rilis 0 error, 246 peringatan (sebelumnya 281). Peringatan tersisa termasuk resource yang dilaporkan tidak terpakai, migrasi KTX dan atribut yang tidak berlaku di semua versi Android.
- OSV tidak mengembalikan advisori untuk 134 koordinat Maven yang diperiksa. Tidak ada komponen League, profil atau sinkronisasi baru di manifest. Pemeriksaan marker kredensial server terpilih di DEX bersih. Pemeriksaan ini terbatas pada cakupan aturan yang dijalankan.
- Uji produksi lewat skrip verify-knote.mjs berhasil dan catatan sintetis dicabut. Situs, DNS dan skema produksi tidak diubah. Tombol hapus data dan persetujuan statistik tetap tersedia. Uji lokal memakai layanan simulasi untuk kondisi offline, pembatasan harian dan penghapusan.

## Waktu mulai dan memori

Satu cold start setelah force-stop per jalur instalasi baru di emulator API 34. Runner tiap build berbeda sehingga hasil ini tidak bisa membuktikan sebab regresi.

| Jalur | Build 88 TotalTime | Build 89 TotalTime | Build 88 PSS | Build 89 PSS |
|---|---:|---:|---:|---:|
| Onboarding selesai | 1.978 ms | 1.115 ms | 34.912 KiB | 34.181 KiB |
| Onboarding dilewati | 1.119 ms | 1.307 ms | 35.030 KiB | 34.161 KiB |

Pada build 88, pembacaan tema dan preferensi gerakan terjadi berurutan sebelum komposisi pertama. Build 89 membaca keduanya dari satu emisi DataStore. Jalur selesai turun 863 ms pada pengamatan ini. Jalur lewati naik 188 ms. Variasi runner dan keadaan cache perlu dikendalikan sebelum menyimpulkan dampak pada pengguna.

[Tasks setelah upgrade Stable](swipe-tasks.png) · [Pemilihan tema](silver-picker.png) · [Halaman updater](updates-dark.png)

### Pengukuran berpasangan

Di satu emulator API 34 dengan data pengujian sama sebelum dan sesudah instalasi in-place, CI mengabaikan satu peluncuran pemanasan per build lalu mengukur tiga cold start setelah force-stop. PSS diambil lima detik setelah peluncuran. Median TotalTime berubah dari 1.875 ke 1.854 ms (−21 ms), median PSS dari 35.013 ke 35.073 KiB (+60 KiB). Sampel terlalu kecil untuk membuktikan peningkatan. Data mentah tersedia untuk [Snapshot 2](benchmark-88.json) dan [Snapshot 3](benchmark-89.json).

Pengujian overlay mengukur perubahan tinggi jendela ketika membuka dan menutup pill. [gfxinfo](island-measurement.txt) mencatat 10 dari 11 frame terlambat selama interaksi, median 150 ms pada emulator dengan GPU perangkat lunak lavapipe. Angka mencakup proses aplikasi, sehingga tidak mengisolasi animasi saja. Ini risiko performa yang perlu diperiksa pada perangkat fisik. Kelancaran animasi belum terbukti.

[Dynamic Island ringkas](island-closed.png) · [Diperluas](island-open.png) · [Editor dengan keyboard](knote-editor-ime.png) · [Tanpa keyboard](knote-editor-no-ime.png) · [Suara dan notifikasi](sounds.png)

## Hasil akhir publikasi

[Pre-release](https://github.com/azerodesign/kadan/releases/tag/v3.2.4-snapshot.3) · [APK](https://github.com/azerodesign/kadan/releases/download/v3.2.4-snapshot.3/Kadan-v3.2.4-snapshot.3.apk) · [Publikasi](https://github.com/azerodesign/kadan/actions/runs/52886266056) · [109 tes dan emulator](https://github.com/azerodesign/kadan/actions/runs/52885684179)

Seluruh 14 upgrade bertanda tangan dan kedua jalur instalasi baru lulus. Jalur 3.2.1 diulang karena Pixel Launcher emulator berhenti merespons sebelum instalasi kandidat. Berkas publik identik byte demi byte dengan artefak signing. Tag mengarah ke 2584b33. Latest Stable tetap v3.2.3.

[Uji updater API 34](https://github.com/azerodesign/kadan/actions/runs/52887942969) lulus setelah gangguan resolusi alamat GitHub, dialog launcher dan batas waktu scroll pada percobaan sebelumnya. Uji akhir memakai APK publik build 88 dan metadata GitHub sesungguhnya. Updater mendeteksi dan mengunduh build 89. Setelah konfirmasi installer Android, package manager melaporkan versionCode 89. Pada build 88, pemilih versi hanya menawarkan pembaruan ini ke channel Snapshot.

[Deteksi](updater/snapshot-2-detected-3.png) · [Konfirmasi](updater/android-confirmation.png) · [Proses instalasi](updater/snapshot-2-installed-3.png)
