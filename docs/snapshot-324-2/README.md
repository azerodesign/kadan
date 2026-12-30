# Kadan 3.2.4 Snapshot 2 — Personalization & Experience

Kode versi 88 · Paket `com.azerostudio.kadan` · [Sumber Android](https://github.com/azerodesign/kadan/commit/e8650a7e0de7125bcf268629b058091694134978)

## Perubahan

1. Silver Edition memakai permukaan hitam, aksen perak, palet abu-abu untuk streak, tutorial, dan ilustrasi. Filter hanya menyasar ilustrasi aplikasi. Gambar yang dilampirkan pengguna mempertahankan warna asli.
2. Preferensi Sistem, Terang, Gelap, dan Monokrom disimpan melalui DataStore. Urutan tiga opsi lama dipertahankan. Widget dan overlay membaca salinan pilihan lokal. Aktivitas menunggu pembacaan tema sebelum menggambar konten.
3. Pengaturan → Tampilan menampilkan contoh kartu, tipografi, progres, dan navigasi menggunakan komponen Compose. Pilihan tema berlaku langsung.
4. Widget Glow dan Pixel dapat mengikuti aplikasi atau memakai tema sendiri. Preferensi widget berlaku untuk seluruh widget. Pembaruan memakai mekanisme AppWidget dan BootReceiver yang ada.
5. Dynamic Island dan layar pemblokiran mengikuti tema. Pilihan Kurangi Animasi juga berlaku pada pembukaan dan ekspansi overlay.
6. Knote menampilkan pratinjau dan masa berlaku terakhir yang dikonfirmasi di perangkat. Pilihan masa berlaku mencakup 24 jam, 7 hari, atau tanpa batas. Perubahan berlaku saat diterbitkan. Tautan dapat disalin atau dibagikan melalui Android. Penggantian dan pencabutan meminta konfirmasi. Foto tetap memerlukan persetujuan eksplisit. Tautan dapat dibaca siapa pun yang memilikinya.
7. Editor Markdown tetap imersif. Tinggi toolbar 46 dp, jarak baris 27 sp dan gambar di area tulis ditampilkan utuh.
8. Navigasi tanpa animasi gulir saat gerakan dikurangi, transisi halaman lebih pendek dan animasi pilihan tampilan mengikuti preferensi.
9. Cache bitmap Knote dibatasi 16 MiB berdasarkan estimasi empat byte per piksel. Pengukuran teks widget diperbaiki, termasuk tiga baris berbobot yang tidak memerlukan baseline alignment. Tidak ada migrasi Room atau dependensi Android baru.
10. [Kadan Web 1.2.1](https://github.com/azerodesign/kadan-web/commit/af0fdc9095396bcf3e5ac3503329e7adbc3158e7) menambahkan Monochrome ke pemilih tema umum dan pemulihan tema sebelum hidrasi. Pembaca Knote tanpa skrip mempertahankan tema baca independen agar foto publik tidak kehilangan warna.

## Bukti visual

| Android · Robolectric | Gelap | Terang | Monokrom |
| --- | --- | --- | --- |
| Home dengan tutorial | [Home](home-dark.png) | [Home](home-light.png) | [Home](home-silver.png) |
| Widget Glow | [Glow](actions-DARK-glow.png) | [Glow](actions-LIGHT-glow.png) | [Glow](actions-MONOCHROME-glow.png) |
| Widget Pixel | [Pixel](actions-DARK-pixel.png) | [Pixel](actions-LIGHT-pixel.png) | [Pixel](actions-MONOCHROME-pixel.png) |
| Dynamic Island | [Ringkas](island-DARK.png) · [Luas](island-toggle-DARK.png) | [Ringkas](island-LIGHT.png) · [Luas](island-toggle-LIGHT.png) | [Ringkas](island-MONOCHROME.png) · [Luas](island-toggle-MONOCHROME.png) |

[Dialog berbagi Knote](knote-sharing.png) · [Produksi di domain utama](web/kadan.my.id) · [Produksi di www](web/www.kadan.my.id) · [Pembaca gelap](web/reader-Dark.png) · [Terang](web/reader-Light.png) · [Monokrom](web/reader-Monochrome.png)

## Pemeriksaan

- [Test Harness](https://github.com/azerodesign/kadan/actions/runs/52822249240) menghasilkan 96 hasil XML tanpa kegagalan atau pengujian dilewati. Pemeriksaan visual dilakukan pada hasil render, tanpa klaim kesetaraan piksel lintas perangkat.
- Lint lokal pada tahap penyempurnaan menghasilkan 0 error dan 281 peringatan dibanding 284 sebelumnya. Seluruh peringatan SmallSp dan DisableBaselineAlignment telah ditangani. FocusSessions hanya menyimpan applicationContext. Sebagian besar sisa peringatan terkait teks langsung, aset tidak terpakai, konversi KTX dan atribut. Audit OSV untuk 134 koordinat Maven runtime tidak menemukan advisori yang cocok.
- [Build debug](https://github.com/azerodesign/kadan/actions/runs/52822249254) · [Signing dan emulator](https://github.com/azerodesign/kadan/actions/runs/52822249419)
- Web lulus build produksi, TypeScript, lint, tujuh tes Node, pengujian interaksi dan pengujian integrasi berbagi lokal. Browser Chromium pada 390 dan 1440 px menguji empat pilihan tema setelah reload di dua domain, total 16 kombinasi.
- Produksi lulus pembuatan, pembaruan, baca lewat /s/ dan /note/, unggahan dan penghapusan gambar, penolakan kredensial salah, kedaluwarsa dan pencabutan. Data uji dicabut, kemudian pembacaan mengembalikan HTTP 404. Tidak ada perubahan DNS atau skema produksi.

## Pemeriksaan perangkat yang masih diperlukan

- Uji tampilan saat cold start, pergantian tema perangkat, font besar dan pengaturan Kurangi Animasi.
- Periksa widget Glow dan Pixel setelah resize dan reboot launcher HyperOS. Bandingkan tema tetap dengan Ikuti aplikasi.
- Coba overlay focus, alarm dan pembaruan pada layar berkamera depan. Periksa izin overlay, hitung mundur, serta perluasan dan penutupan.
- Periksa warna lampiran, toolbar di atas keyboard, pembaruan tautan serta pencabutan dari perangkat. Status tautan di dialog adalah catatan lokal. Perubahan di luar perangkat tidak dipantau terus-menerus.

## Kandidat resmi

- APK `Kadan-v3.2.4-snapshot.2.apk`, 3.746.245 byte. SHA-256 `19480850aea64af3cf0da7ac8e4c726935e25383368e6cf949850ef4326b9038`.
- Sertifikat produksi SHA-256 `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`. Verifikasi apksigner v2 dan aapt lulus. Seluruh 14 font TTF dan 5 animasi JSON cocok dengan byte sumber.
- Instalasi baru melalui penyelesaian dan lewati onboarding lulus pada emulator API 34. [Pemilih tema](silver-picker.png) · [Home setelah restart](silver-restart.png).
- Pengujian warna membandingkan kanal RGB pada piksel dengan alpha minimal 128. Selisih maksimum 0 di Home Silver, dua gaya widget Aksi Cepat, dan dua keadaan Dynamic Island. Pola titik Pixel telah dikoreksi sebelum signing akhir.

## Perbandingan emulator

| Metrik | [Snapshot 1](https://github.com/azerodesign/kadan/actions/runs/52722423998) | [Snapshot 2](https://github.com/azerodesign/kadan/actions/runs/52822249419) |
| --- | ---: | ---: |
| Ukuran APK (byte) | 3.718.255 | 3.746.245 |
| Unit dan Robolectric | 92/92 | 96/96 |
| Lint (peringatan) | 284 | 281 |
| Mulai ulang setelah onboarding selesai (ms) | 1.532 | 1.978 |
| PSS setelah onboarding selesai (KiB) | 36.778 | 34.912 |
| Mulai ulang setelah onboarding dilewati (ms) | 1.749 | 1.119 |
| PSS setelah onboarding dilewati (KiB) | 31.608 | 35.030 |

Satu sampel per skenario pada runner berbeda. Waktu diambil dari TotalTime setelah force-stop dan PSS dari dumpsys meminfo. Hasil belum dapat menunjukkan tren yang andal. Kenaikan 446 ms pada jalur onboarding lengkap perlu diukur ulang pada perangkat yang sama. FPS dan jank perangkat fisik belum diukur.

## Upgrade bertanda tangan

13/13 upgrade lulus dibanding 12/12 pada Snapshot 1. Meliputi [Stable 3.2.3 ke build 88](upgrade/stable-result.json) dan [Snapshot 1 ke build 88](upgrade/result.json). Pada fixture pengujian, data tugas, kategori kustom, catatan dan status onboarding tetap tersimpan. Pengujian mencakup verifikasi lampiran untuk versi yang mendukungnya, navigasi dua arah, layar pengaturan update dan tiga pilihan channel.

[Bukti emulator dari upgrade Snapshot 1](upgrade) · [Editor dengan keyboard](upgrade/knote-editor-ime.png) · [Editor tanpa keyboard](upgrade/knote-editor-no-ime.png)

Tag APK mengacu pada commit sumber build. Perubahan setelahnya dibatasi pada skrip pengambilan screenshot, dokumentasi dan workflow publikasi. Stable tetap v3.2.3.

## Verifikasi setelah publikasi

[Publikasi](https://github.com/azerodesign/kadan/actions/runs/52824612604) · [Pre-release](https://github.com/azerodesign/kadan/releases/tag/v3.2.4-snapshot.2) · [Unduh APK resmi](https://github.com/azerodesign/kadan/releases/download/v3.2.4-snapshot.2/Kadan-v3.2.4-snapshot.2.apk)

Unduhan publik identik byte demi byte dengan kandidat terverifikasi. Tag mengarah ke e8650a7. Pemilih versi Snapshot 1 diuji terhadap metadata GitHub aktual. Channel Snapshot memilih build 88, sementara Stable dan RC tidak menawarkannya.

[Pengujian updater pada emulator API 34](https://github.com/azerodesign/kadan/actions/runs/52824727070) lulus. Aplikasi Snapshot 1 mendeteksi dan mengunduh rilis, lalu membuka installer Android. Setelah konfirmasi, pemeriksaan package manager menemukan versionCode 88.

[Deteksi](updater/snapshot-1-detected-2.png) · [Konfirmasi](updater/android-confirmation.png) · [Instalasi](updater/snapshot-1-installed-2.png)

[Pengujian ulang screenshot debug](https://github.com/azerodesign/kadan/actions/runs/52823606789) menutup tutorial per fitur sebelum merekam [tampilan emulator](emulator). Bukti ini terpisah dari hasil pengujian APK bertanda tangan.
