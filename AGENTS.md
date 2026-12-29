# Panduan pengembangan Kadan

Panduan ini berlaku untuk seluruh repo. Baca [README](README.md) dan implementasi saat ini sebelum mengubah perilaku aplikasi. Ikuti instruksi pemilik repo untuk pekerjaan yang sedang dikerjakan.

## Feature freeze v3.2.3

[Snapshot 10](docs/SNAPSHOT-10.md) adalah Snapshot terakhir. Batasi perubahan lanjutan pada perbaikan bug, stabilitas, keamanan, dan performa. Jangan buat Snapshot 11. Tunggu persetujuan eksplisit pemilik sebelum memulai RC atau mempromosikan Stable.

## Sistem desain Kadan Ember

- [DESIGN.md](DESIGN.md) adalah sumber acuan utama untuk semua keputusan UI/UX. Gunakan Kadan Ember sebagai satu bahasa desain untuk Android, iOS, dan desktop, dengan pola interaksi yang sesuai tiap platform.
- Sebelum membuat atau mengubah komponen visual, layar, animasi, atau token desain, agen wajib membaca **seluruh** DESIGN.md dan mengikuti spesifikasinya. Jika panduan visual lama di AGENTS.md, README, atau kode bertentangan, ikuti DESIGN.md. Arahan royal blue di bawah mendeskripsikan tampilan lama yang masih ada saat integrasi dokumen ini.
- Integrasi dokumen ini menetapkan arah desain. Tunggu persetujuan pemilik repo sebelum mengimplementasikan perubahan UI atau memulai migrasi arsitektur. Opsi framework dan dependensi dalam DESIGN.md tidak memberi persetujuan untuk memasang atau mengadopsinya.

## Prioritas produk

- Kadan adalah pengingat pribadi yang bisa dipakai offline. Utamakan alur **buat pengingat → tahu kapan pengingat muncul → terima pengingat → selesai atau tunda**.
- Saat mendesain layar, tentukan dulu informasi yang paling dibutuhkan pengguna dan aksi utama yang harus terlihat. Tempatkan streak, statistik, template, dan dekorasi setelah informasi dan aksi itu.
- Pertahankan pendekatan lokal dengan Room dan pengalaman tanpa akun. Perubahan yang memerlukan backend, sinkronisasi, atau pengiriman data perlu arahan pemilik repo.

## Onboarding dan pengingat

- Buat jalur **Lanjut** terlihat pada tampilan awal. Jelaskan manfaat izin notifikasi dan alarm tepat waktu dengan bahasa singkat. Minta aksesibilitas dan izin tampil di atas aplikasi lain ketika pengguna memilih fitur blokir aplikasi di Fokus. Letakkan panduan HyperOS dekat langkah yang membutuhkannya.
- Setelah menyimpan tugas, tampilkan tanggal, jam, dan mode pengingat yang efektif. Jika notifikasi mati atau sistem hanya mengizinkan alarm tidak tepat, jelaskan dampaknya dan beri satu jalan ke pengaturan yang relevan. Sesuaikan konfirmasi dengan hasil penjadwalan yang diketahui aplikasi.
- Gunakan alur penyimpanan dan penjadwalan yang sama untuk form, Chat, dan jalan masuk cepat. Tampilkan hasil pembacaan bahasa natural sebelum menyimpan dan tanyakan detail waktu jika ambigu. Pertahankan label WIB selama jadwal memakai zona Asia/Jakarta.
- Bedakan label untuk input tugas dengan kalimat dan mode pengingat layar penuh. Gunakan bahasa Indonesia yang konsisten dan jelaskan pilihan berdasarkan efeknya.

## UI dan aksesibilitas

- Pakai Kotlin, Jetpack Compose, dan Material 3 Expressive dari `androidx.compose.material3`. Gunakan komponen dan token warna, tipe, jarak, serta animasi yang sudah ada sebelum menambah varian.
- Pertahankan identitas royal blue dan maskot Kadan. Di Home, buat pengingat berikutnya dan aksi tambah tugas mudah ditemukan. Saat belum ada tugas, satu ajakan utama sudah cukup. Di Knote, utamakan menulis catatan pertama dan ringkas statistik atau filter yang belum berguna.
- Periksa layar kosong, layar terisi, dan layar dengan izin ditolak. Pastikan FAB, navigasi, keyboard, dan area gestur sistem memberi ruang untuk konten dan tombol penting.
- Gunakan target sentuh minimal 48 dp, label yang jelas untuk kontrol berikon, serta penanda teks atau ikon untuk status penting seperti **Telat**. Cek kontras, font besar, tema gelap, TalkBack, dan pengaturan **Kurangi animasi** pada layar yang diubah.

## Implementasi dan verifikasi

- Buat perubahan kecil sesuai tugas. Pakai jalur data dan penjadwalan yang sudah ada. Saat mengubah skema Room, sertakan migrasi yang menjaga tugas dan catatan lama.
- Untuk perubahan pengingat, cek buat, ubah, tunda, selesai, dan hapus sesuai alur yang terdampak. Pastikan jadwal lama dibatalkan saat perlu dan pengingat berulang tetap satu per kemunculan. Cek juga pemulihan setelah reboot jika penjadwalan berubah.
- Untuk perubahan UI, lihat hasil render di emulator atau perangkat. Sertakan screenshot sebelum dan sesudah jika tata letak berubah. Untuk perubahan parser, uji contoh bahasa santai, hasil yang ambigu, dan koreksi waktu atau mode melalui pengujian yang ada.
- Untuk perubahan alarm atau izin, uji di perangkat Android yang relevan, terutama Redmi/HyperOS. Catat perangkat, versi Android, status izin, dan hasil aktual. Laporkan dengan jelas apa yang sudah dicek di kode, CI, emulator, atau HP fisik.
