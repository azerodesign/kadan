# Changelog Kadan

## 3.2.4-snapshot.7 · Kandidat internal

- Instalasi menggunakan sesi Android dengan pemeriksaan ulang ukuran dan SHA-256.
- Pilot League opsional dengan catatan XP, Sparks, enam rank dan peringkat mingguan serta bulanan.
- Belum dipublikasikan. Pengujian HyperOS wajib sebelum rilis.

## 3.2.4-snapshot.6 · Ecosystem & Design Evolution · pratinjau

- Unduhan pembaruan menggunakan direktori privat, berkas sementara unik dan verifikasi sebelum penggantian atomik.
- Pengaturan layar penuh, pratinjau tema dan widget, profil terpisah dari keamanan akun.
- Sinkronisasi opsional, cadangan dan perangkat terhubung tersedia untuk pengujian. Ekspor data lokal sebelum mencoba. Tidak ada perubahan kanal Stable.

## 3.2.4-snapshot.5 · Kadan Identity · pratinjau

- Akun pribadi opsional melalui kode email. Pilihan penggunaan lokal tetap tersedia.
- Avatar Ember, username, bio, preferensi, sesi dan penghapusan akun.
- Identitas lintas platform tidak menyinkronkan tugas atau Knote.
- Perubahan alamat memerlukan kode di kedua alamat. Penghapusan akun membutuhkan kode baru dan konfirmasi.

## v3.2.4-snapshot.4 (versionCode 90) — Visual Refinement & Asset Integration

- Monochrome Silver dengan permukaan grafit, indikator semantik dan navigasi mengambang yang lebih ringkas.
- Knote mendukung input teks bergaya, daftar berlanjut, tabel, ubah ukuran, perataan, keterangan dan pratinjau foto. Sumber Markdown tetap tersedia.
- Dynamic Island dengan transisi pegas dan pilihan simulasi. Ekspresi Ember dan pratinjau aksesori tersedia secara lokal di Pusat Uji Fitur.
- Tidak ada perubahan skema Room, aktivasi akun, sinkronisasi atau ekonomi League.

## v3.2.4-snapshot.1 (versionCode 87) — Knote Sharing

- Tautan baru memakai /note/ dan alamat /s/ lama tetap memakai token yang sama.
- Pilih hingga empat gambar sebagai satu set untuk dibagikan bersama teks. Pilihan ini nonaktif secara default. Gambar publik dikompresi tanpa metadata asli.
- Isi diperiksa sebelum mengganti tautan. Status layanan dan batas permintaan ditampilkan saat berbagi gagal.
- Mewarisi perbaikan kandidat internal kode 86 berikut.

## v3.3.4 (versionCode 86) — kandidat internal dibatalkan

- Widget Aksi Cepat menggunakan margin yang didukung launcher. Cincin fokus tidak lagi membuat objek geometri setiap frame. Pengaturan alarm memiliki jalur cadangan pada perangkat yang tidak menyediakan layar izin khusus.
- Home membedakan pekerjaan hari ini, mendatang dan terlambat. Navigasi lima tab memberi ruang untuk tombol tambah sesuai konteks.
- Knote menampilkan satu daftar dengan filter dan pengurutan. Editor menyembunyikan navigasi selama menulis dan mempertahankan lampiran.
- Enam layar sambutan, panduan kontekstual, kartu Langkah awal, dan Panduan Kadan tersedia untuk membantu pengguna memulai.
- Streaks menampilkan enam tingkat api. Widget, Dynamic Island, notifikasi, dan Pusat uji fitur mengikuti tampilan Ember.
- Statistik aktivitas komunitas tetap opsional. Kanal pembaruan mempertahankan pilihan pengguna dan pemeriksaan APK.
- Catatan pembaruan lebih mudah dibaca. Pengunduh metadata menutup koneksi setelah membaca dan memilih rilis tanpa menyimpan salinan daftar kandidat.
- Jika jawaban server terputus, Knote menyimpan token yang sama agar tautan dapat dicoba lagi atau dicabut tanpa menganggap unggahan sudah berhasil.
- Knote menolak pengalihan permintaan berbagi dan memeriksa respons layanan sebelum menyatakan perubahan berhasil. Rute publik harus dipulihkan sebelum rilis.

## v3.2.3 (versionCode 80) — Ember Polish

Stable release — seluruh 16 pembaruan Ember Polish dari Snapshot 1–6 dan RC1:

1. **Fondasi Ember terpadu:** token charcoal–orange dipakai konsisten di
   Android, light/dark mode, layar, notifikasi, serta widget; kontras teks
   pada aksen oranye diperbaiki.
2. **Splash dan identitas:** splash memakai logo Ember dalam safe zone,
   mempertahankan tampilan light mode, dan menghindari white flash.
3. **Tipografi dan ikon lokal:** Fredoka untuk angka/judul, Manrope untuk UI,
   Sentient untuk Knote, serta ikon Font Awesome yang dibundel agar tetap
   tersedia offline.
4. **Pengaturan lebih terarah:** grouped settings, subpage Tentang/Lisensi/
   Fokus, serta navigasi yang memberi ruang lebih baik untuk tiap bagian.
5. **Statistik jujur:** Statistik Komunitas menampilkan jumlah unduhan yang
   terukur dan tidak menyamarkannya sebagai pengguna aktif.
6. **Knote ringkas:** kartu dan checklist memakai ruang lebih efisien tanpa
   membuang label, tag, tautan, atau informasi catatan.
7. **Streak lebih jelas:** heatmap memakai Ember orange; tingkat streak,
   milestone, animasi api/perayaan, freeze, dan reduced-motion tersedia.
8. **Widget Ember Glow:** latar charcoal dengan cahaya oranye–peach lokal,
   border halus, dan tipografi Ember.
9. **Widget Ember Pixel:** gaya dot-matrix dengan ikon pasir, api, dan
   checklist bergaya pixel.
10. **Widget tugas dan heatmap:** Daily Tasks 4×2 dan Contribution Heatmap
    4×2 menggunakan data produktivitas aktual.
11. **Widget streak dan fokus:** Streak Counter 2×2 dan Focus Timer 2×2
    menampilkan nilai aktual serta aksi/deep link yang sesuai.
12. **Widget ringkas dan overview:** Quick Knote 4×1, Upcoming Reminder 4×2,
    dan Productivity Overview 4×4, dengan resize dan empty state.
13. **Feature Demo Center:** sepuluh demo Alarm, Notification, Dynamic
    Island, Fullscreen Reminder, Focus, App Blocking, Sound, Vibration,
    animasi streak, dan preview widget memakai komponen produksi serta
    tidak mengubah data pengguna.
14. **Release channel yang jelas:** Stable menjadi default; RC dan Snapshot
    hanya dipilih secara eksplisit. Urutan versi angka dan tahap versi
    dipahami updater, tanpa downgrade otomatis.
15. **Deteksi update latar belakang:** pemeriksaan berkala mengikuti channel,
    preferensi pengguna, permission notifikasi, deduplikasi versi, dan
    Dynamic Island bila tersedia.
16. **Alur updater terverifikasi:** halaman update menampilkan changelog,
    ukuran dan progres; APK diperiksa package ID, sertifikat, versionCode,
    dan checksum bila tersedia, lalu dipasang melalui installer Android.

Kadan v3.2.3 mempertahankan database dan layanan Kotlin, serta menghapus
bundel React Native eksperimental yang sudah tidak dipakai. Font, maskot,
animasi, dan resource Ember penting tetap dibundel.

## v3.2.3-snapshot.3 (versionCode 75) — 2026-12-28

Snapshot 3 Ember Polish (Knote ringkas + pembersihan legacy), pre-release:

- Knote ringkas: kartu catatan di mode daftar memakai padding 9dp dan
  jarak baris 4dp (dari 11dp/6dp), preview 1 baris, dan checklist
  diringkas jadi satu baris (bar progres + angka selesai/total).
  Hasilnya satu layar memuat lebih banyak catatan; informasi (label,
  tag, jumlah kata, tautan, waktu relatif) tetap utuh. Tidak ada
  perubahan skema DB, jadi semua catatan lama terbaca apa adanya.
- Host React Native "Kadan Ember" dihapus total: ember/*.tsx,
  ember/specs, index.js, metro/babel/react-native config, package.json,
  package-lock.json, tsconfig.json, plugin com.facebook.react, blok
  react {}, dependensi react-android/hermes-android, includeBuild RN di
  settings.gradle.kts, EmberTasksActivity di manifest, emberLauncher di
  HomeScreen, dan entry "Pratinjau Kadan Ember" di Pengaturan. Efeknya:
  startup tidak lagi memuat Hermes/ReactHost, APK lebih kecil, dan CI
  tidak perlu node/npm/NDK/CMake lagi.
- Arsitektur didokumentasikan ulang: ARCHITECTURE.md dan
  docs/EMBER-SPIKE.md sekarang menyatakan spike itu historis dan sudah
  dihapus, supaya tidak ada klaim React Native yang menyesatkan.
- Api streak berevolusi (StreakFlameTier): enam tingkatan Percikan,
  Nyala, Membara, Membakar, Bara, Inferno pada ambang yang sama dengan
  milestone (0/7/14/30/60/100 hari). Warna tetap hue-locked ember,
  yang berubah skala (0,88x-1,20x) dan glow, jadi terasa memanas tanpa
  lompatan hue. StreaksScreen menampilkan chip tingkatan dan sisa hari
  ke tingkatan berikutnya. Reduce-motion mematikan animasi, tingkatan
  tetap terbaca dari skala.

## v3.2.3-snapshot.2 (versionCode 74) — 2026-12-28

Snapshot 2 Ember Polish (Pengaturan), pre-release:

- Sheet Pengaturan jadi grouped list ringkas bergaya Settings iOS:
  header identitas (logo resmi Ember + versi + build), lalu grup
  Tampilan (tema + kurangi animasi), Fokus, Data, dan Tentang.
  Sebelumnya semua section ditumpuk di satu sheet panjang.
- Komponen baru ui/settings/SettingsComponents.kt: SettingsGroup,
  SettingsGroupLabel, SettingsRowDivider, SettingsNavRow,
  SettingsToggleRow, SettingsInfoRow. Semua warna dari MaterialTheme,
  tidak ada hex lokal, jadi light mode ikut otomatis.
- ui/settings/SettingsSubpage.kt: kerangka subpage penuh dengan tombol
  kembali bulat, judul besar, konten scroll, dan inset navigation bar.
- Halaman baru: Tentang Kadan (filosofi, sejarah pengembangan, fitur,
  developer, changelog, versi dari BuildConfig), Lisensi (MIT dari
  LICENSE repo + daftar pustaka pihak ketiga yang benar-benar dibundel
  di assets/licenses), dan Statistik Komunitas.
- Statistik Komunitas hanya menampilkan angka yang benar-benar terukur:
  total unduhan APK dari GitHub Releases, di-cache 6 jam di DataStore.
  Pengguna aktif bulanan ditandai "belum tersedia" beserta alasannya
  (butuh backend anonim opt-in). Jumlah unduhan tidak pernah disebut
  sebagai MAU. Tidak ada analytics, device id, atau isi catatan yang
  dikirim; hanya satu GET ke api.github.com dengan User-Agent
  Kadan/<version>.
- Halaman Sesi Fokus: FocusSettings dipindah utuh dari sheet ke subpage
  penuh supaya pengaturan akses punya ruang baca layak.
- Screenshot test baru: about, about-light, license, community,
  settings-components.

## v3.2.3-snapshot.1 (versionCode 73) — 2026-12-28

Snapshot 1 Ember Polish (Design Foundation), pre-release:

- Splash fix: ikon splash sistem kini logo resmi Kadan Ember
  (monogram dari assets/brand/kadan-logo.svg, vector
  kadan_splash_icon) menggantikan PNG logo biru legacy. Background
  #101014, konten dibatasi lingkaran 72dp/108dp (safe zone 2/3),
  jadi tidak terpotong masking. Lapisan Compose juga memakai logo
  resmi, bukan maskot. Jendela Post mengikuti night qualifier
  supaya light mode tidak menampilkan bingkai gelap. Tanpa white
  flash, tanpa delay buatan.

- Typography terpusat (ui/theme/Type.kt): Fredoka heading/angka
  besar/streak/timer, Manrope UI utama, Sentient hanya editor/
  reading Knote. Font lokal offline res/font + lisensi di
  assets/licenses (Fredoka OFL Google Fonts; Manrope OFL +
  Sentient FFL Fontshare). Jakarta/Inter tidak dipakai lagi.
- Ikon utama Font Awesome Free 6.7.2 lokal (fa_* vector +
  KadanIcons registry): regular navigasi/sekunder, solid
  active/primary/status, fallback solid konsisten. Maskot
  kucing 3D + logo dipertahankan, tanpa emoji ikon UI.
- Ember tokens 90% charcoal + 10% orange: dark #101014/#19191F/
  #23232B, accent #FF7835, text #F5F5F7/#A1A1AA. Brown tint
  dibuang (Compose container, XML widget/launcher, notifikasi).
  Light mode dipertahankan.
- Splash Android SplashScreen API (androidx core-splashscreen,
  minSdk 26): logo Ember safe-zone di tengah, background
  #101014, tanpa white flash/artificial delay.
- Tanpa ubah schema DB/fitur/layout besar; signing produksi
  sama, upgrade in-place mempertahankan data.
- Tahap 3 koreksi warna Ember: semua permukaan memakai token
  terpusat. Teks/ikon di atas isian oranye kini memakai tinta
  gelap OnAccent (#2A1508), bukan putih (kontras 2,4:1 -> 6,6:1).
  Pill navigasi aktif, CTA dashboard, tombol sesi fokus, dan
  badge memakai pasangan yang sama. Glow LuminousCard memakai
  ember #C34B18, bukan cokelat #B34A1B. Heatmap streak memakai
  ramp ember (level 0 netral) di layar dan widget, menggantikan
  ramp cokelat #60351F/#A84D24. Widget dan drawable XML tidak lagi
  memakai amber #FFB74D. Light mode primary #C2460F agar teks
  putih di tombol lolos AA. Workflow release tidak lagi terpicu
  push ke main (hanya dispatch manual).

## v3.2.2 (versionCode 71) — 2026-12-28

- Navigasi satu sumber state (pager): urutan Home-Tasks-Calendar-
  Knote-Session, navbar sinkron real-time, Knote bukan Dialog
  fullscreen lagi (root cause swipe Calendar membuka Knote),
  swipe mati saat editor Knote terbuka, back konsisten.
- Knote redesign: header + maskot membaca, Daily Journal compact,
  filter Semua/Disematkan/Pribadi/Tag, list/grid, kartu tanpa
  gradien dekoratif; editor natural (judul/isi tanpa outlined
  field, metadata satu baris, autosave unobtrusive, toolbar ikon
  bold/italic/coret/heading/checklist/bullet/nomor/link/gambar/
  kamera mengikuti keyboard).
- Lampiran gambar Knote: banyak gambar per knote via Photo Picker
  + kamera, kompres maks 1600px JPEG 82, persisten offline,
  preview fullscreen zoom, ubah ukuran tampilan, hapus per gambar;
  migrasi Room 7->8 (attachments), imagePath lama tetap dibaca.
- Backup/restore Knote ZIP (notes.json + images/) via SAF.
- Halaman Streaks: hero api Lottie + maskot kontekstual, rekor +
  total hari produktif, heatmap GitHub-style 12 minggu/tahunan
  data asli (skala #25252D..#FF7835), ketuk kotak = detail,
  milestone 7/14/30/60/100/365, Streak Freeze existing + riwayat.
  Kartu streak besar di Settings jadi baris ringkas ke Streaks.
- Lottie lokal (res/raw, digambar khusus Kadan): api aktif/nonaktif,
  perayaan milestone, freeze, tugas selesai; fallback ikon statis,
  reduced motion dihormati, tanpa WebView/streaming.
- Widget heatmap 4x2 resize: streak + api statis + heatmap
  12 minggu + ringkasan hari ini, ketuk membuka Streaks.
- Maskot kontekstual 12 pose dari sticker sheet owner: Home
  melambai, Tasks checklist, Knote membaca/menulis, Fokus
  headphone (jeda kopi, selesai selebrasi), Chat berpikir,
  Streaks selebrasi, navbar tanpa latar kotak.
- Home: timeline hanya tugas hari ini tanpa duplikat kronologis,
  progres sesuai yang tampil, Next Task = belum selesai paling
  relevan. Data v3.2.1 + streak tidak reset, signing sama.

## v3.2.1 (versionCode 70) — 2026-12-28

- Ember Refinement: palet netral #101014/#19191F/#23232B + aksen
  #FF7835 (cokelat kusam dibuang), label "Pratinjau Ember" dihapus.
- Home 3 bagian: Daily Overview (greeting, tanggal, maskot Ember,
  progres, indikator streak kecil), Tugas berikutnya, Daily Timeline
  kronologis dengan checkbox selesai. Bento + kartu streak besar +
  kartu Knote di Home dihapus (statistik Knote di halaman Knote).
- Streak satu sumber kebenaran: indikator Home memakai
  computeStreak + ledger yang sama dengan kartu streak (fix 1 vs 5).
- Swipe fluid HorizontalPager 5 halaman Home/Tasks/Calendar/Knote/
  Session mengikuti jari; navbar mengikuti halaman aktif.
- Knote: header sederhana tanpa banner gradient/chip statistik,
  ringkasan satu baris; search/filter/daily journal/FAB tetap.
- Mode Chat: maskot Ember, indikator memproses, riwayat lokal
  tersimpan, label jujur rule-based offline (bukan LLM).
- Data v3.2.0 tetap: tanpa migrasi destruktif, signing sama,
  update in-place.

## v3.2.0 (versionCode 69) — 2026-12-28

- Dashboard Timeline + Bento: tile progres hari ini, streak, Knote, dan
  fokus berikutnya dari data existing, plus timeline tugas hari ini
  urut jam (ketuk membuka editor tugas yang sama).
- Tambah Tugas Minimal Editor: sheet dibuka ringkas — judul terfokus,
  ringkasan kategori/tanggal/jam efektif, catatan opsional; kategori,
  prioritas, jadwal, mode pengingat, offset, dan ulangi dilipat di
  tombol Detail. Edit tugas tetap terbuka penuh. Fitur simpan dan
  reminder tidak berubah.
- Identitas visual baru dari aset import imp_f699629f: maskot primary
  di header dan splash, empty-state/success di daftar kosong,
  expression-focus di tile Fokus, pose-working di editor tugas.
  Palet Ember charcoal-orange (#100E0D/#191614, aksen #F47732) tetap.
- Swipe navigation: geser kiri/kanan berpindah Home, Semua tugas,
  Kalender (ambang 140px); perilaku tombol back tidak berubah.
- Data pengguna, database Room, paket, dan sertifikat signing tidak
  berubah — update tanpa uninstall.
