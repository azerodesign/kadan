# Kadan 3.2.3 Snapshot 10 · User Experience Completion

Snapshot 10 menutup pengembangan fitur siklus 3.2.3. Setelah publikasi, hanya perbaikan bug, stabilitas, keamanan, dan performa yang masuk dalam lingkup ini. Tidak ada Snapshot 11. RC dan promosi Stable memerlukan persetujuan baru dari pemilik.

## Kandidat dan bukti

- [Kode aplikasi d38cecf](https://github.com/azerodesign/kadan/commit/d38cecf8fdeaf06c71a7232947205e4b48258b92), build 84, com.azerostudio.kadan. [Pre-release dan changelog](https://github.com/azerodesign/kadan/releases/tag/v3.2.3-snapshot.10). Stable tetap v3.2.3.
- [Build produksi](https://github.com/azerodesign/kadan/actions/runs/52610899543/job/162800583237) menghasilkan 3.712.899 byte. SHA-256 APK `4a092ca2945ac5a1332b539b00b842fe6bcd3b1fe34d2f07b5a5535298e86a3a`. Sertifikat SHA-256 `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`. Seluruh 14 font TTF dan 5 animasi JSON cocok byte demi byte dengan sumber. Pemeriksaan resource juga mencakup pose maskot, ikon, dan tujuh widget.
- [Unit, Robolectric dan emulator](https://github.com/azerodesign/kadan/actions/runs/52610898869) melaporkan 84 tes lulus, tanpa kegagalan atau tes yang dilewati. [25 screenshot Robolectric](https://github.com/azerodesign/kadan/actions/runs/52610898869/artifacts/18182891343).
- [Validasi ulang APK identik](https://github.com/azerodesign/kadan/actions/runs/52613166670) mencakup 11 upgrade dan dua jalur instalasi baru. Commit 1aaa1a9 hanya memperbaiki urutan tes Home dan pengguliran toolbar setelah panduan lampiran. Job v3.1.0 diulang setelah koneksi ADB gagal sebelum instalasi.
- [Bukti Snapshot 9](https://github.com/azerodesign/kadan/actions/runs/52613166670/artifacts/18182324826) mencakup dua langkah untuk masing-masing dari sepuluh tur, swipe dua arah, editor dengan dan tanpa IME, halaman demo, dan kanal pembaruan. Tes membandingkan baris Room, preferensi onboarding dan checksum berkas lampiran pada emulator.
- [Selesai](https://github.com/azerodesign/kadan/actions/runs/52613166670/artifacts/18183924008) dan [Lewati](https://github.com/azerodesign/kadan/actions/runs/52613166670/artifacts/18182204506) memeriksa restart, replay, dan tidak adanya tugas atau Knote baru. Dua sampel emulator API 34 menunjukkan cold start 1.940 dan 1.445 ms, serta PSS Home setelah restart 35.770 dan 35.006 KiB. Variasi mesin CI membatasi perbandingan. FPS dan pemakaian baterai di perangkat fisik belum diukur.

## Batasan dan pemeriksaan perangkat

- Riwayat aktivitas yang sudah dihapus tanpa jejak lokal tidak bisa direkonstruksi. Checklist mengingat langkah yang pernah terdeteksi. Reset tutorial tidak menghapusnya.
- Tutorial widget dan Dynamic Island menyorot bagian Pusat uji fitur. Launcher dan izin overlay tetap dikendalikan Android. Bila target belum tersedia, tur dapat ditutup tanpa ditandai selesai. Buka kembali melalui Pengaturan → Panduan Kadan.
- Pengujian fisik Snapshot 10 masih tertunda. Uji pemasangan bersih, lewati dan selesaikan onboarding, ubah tema pada replay, lalu pastikan preferensi awal tidak berubah. Periksa reset panduan, layar kecil, font besar, TalkBack, dan Kurangi animasi.
- Di Redmi/HyperOS, uji alarm dengan layar terkunci, notifikasi, izin overlay, App Blocking, timer, widget dan refresh setelah restart. Tes CI menelusuri layar terkait dan tidak membuktikan perilaku layanan latar belakang OEM.
- Gunakan salinan data uji lokal untuk memeriksa upgrade, ekspor dan pemulihan Knote beserta gambar. Periksa Statistik Komunitas saat offline dan pastikan berbagi aktivitas tetap mengikuti pilihan pengguna. Validasi ulang jaringan produksi dan telemetri langsung tidak termasuk dalam tes ini.

## Distribusi

[Publikasi](https://github.com/azerodesign/kadan/actions/runs/52616420149) dan [regresi setelah rilis](https://github.com/azerodesign/kadan/actions/runs/52616494119) lulus. Unduhan publik identik dengan kandidat bertanda tangan. [Updater Snapshot 9](https://github.com/azerodesign/kadan/actions/runs/52616552530) mendeteksi, mengunduh, memverifikasi, dan memasang build 84 setelah konfirmasi installer Android pada emulator. [Screenshot updater](https://github.com/azerodesign/kadan/actions/runs/52616552530/artifacts/18186195651) juga menunjukkan bahwa updater lama menampilkan Markdown mentah di catatan rilis.

![Panduan Home](https://github.com/azerodesign/kadan/releases/download/v3.2.3-snapshot.10/tour-home.png)
![Langkah awal](https://github.com/azerodesign/kadan/releases/download/v3.2.3-snapshot.10/checklist.png)
![Panduan Kadan](https://github.com/azerodesign/kadan/releases/download/v3.2.3-snapshot.10/guide-center.png)
