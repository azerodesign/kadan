# Changelog Kadan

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
