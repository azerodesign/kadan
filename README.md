# Kadan — v3.2.0 Ember

<p align="center"><img src="kadan-logo.png" alt="Logo Kadan" width="160"></p>

Kadan adalah aplikasi pengingat pribadi, full Kotlin, untuk satu masalah
spesifik: Wildan sering lupa apa yang harus dikerjakan hari itu. Bukan
todo list pasif yang harus dibuka dulu baru ingat, tapi **reminder-first**:
aplikasi yang nyamperin lewat notifikasi.

- **Nama:** Kadan (sebelumnya Disela)
- **Paket:** `com.azerostudio.kadan`
- **Bahasa:** 100% Kotlin
- **UI:** Jetpack Compose, Material 3 Expressive **saja** via
  `androidx.compose.material3`. Jangan impor `androidx.compose.material`
  (Material 2). Tidak ada "Material 4" — itu bukan nama resmi Google.
- **Data:** Room, lokal saja. Tanpa login, tanpa sync, tanpa iklan.
- **Ringan:** tanpa backend, tanpa gambar berat, target HP mid-range
  dengan storage terbatas.

## Baru di v3.2.0 — Timeline + Bento, Minimal Editor

Lihat `CHANGELOG.md`. Dashboard Home dapat grid bento (progres,
streak, Knote, fokus) + timeline hari ini, editor tambah tugas jadi
minimal (detail dilipat), maskot resmi baru di header/splash/empty
state, dan swipe antar tab Home/Semua tugas/Kalender.

## Baru di v3.1.0 — Ember jadi identitas utama

- `main` adalah satu-satunya sumber kebenaran; rilis resmi berasal dari
  commit `main` terverifikasi dan ditandai Git tag.
- Full rebranding Ember sesuai `DESIGN.md`: tema terang/gelap, launcher,
  splash, widget, notifikasi, Dynamic Island, dan overlay Fokus memakai
  token Ember (gelap hangat #100E0D, aksen #F47732, amber #FFB46E).
- Pengingat pertama lebih cepat: onboarding ringkas (notifikasi + alarm
  tepat), kartu "siap muncul" sesudah simpan, Pengingat berikutnya di
  atas streak di Home.
- Paket, database Room v7, sertifikat signing, dan updater in-app tetap
  sama — update dari v2.2.3/v3.0.0 tanpa uninstall.

## Baru di v2.2.3 — logo balik ke yang dulu

- **Logo/ikon dikembalikan ke versi sebelum logo C** (logo v2.2.0:
  monogram K royal blue, splash navy malam + kucing Kadan), atas
  permintaan owner. Berlaku ke semua tempat: ikon launcher
  (adaptive + legacy + monochrome/themed + small icon notifikasi),
  splash (sistem Android 12+ dan lapisan Compose), header semua
  widget, kartu Tentang Kadan, dan `kadan-logo.png` repo.
- Logo C (v2.2.1) dan varian ikon kecilnya (v2.2.2) tidak dipakai
  lagi. Fitur tidak berubah sama sekali dari v2.2.2.

## Baru di v2.2.2 — varian ikon kecil logo C

- **Ikon launcher diperbaiki buat ukuran kecil:** di v2.2.1 mark K di
  launcher sempit, kuping kucing tidak terbaca, ekor nyatu sama kaki K,
  dan gradiennya pudar di sudut. Varian ikon kecil sekarang: K lebih
  gemuk dan besar, kuping dua spike tegas, ekor hook tebal dengan
  lubang negatif yang jelas, titik cyan tetap (tanpa titik kuning),
  gradasi royal blue diperdalam biar kontras naik.
- **Safe zone adaptive benar:** semua tinta masuk radius 32,8 dari
  pusat (batas safe zone 33), jadi tidak kepotong mask lingkaran /
  squircle launcher. Terverifikasi render 48px (adaptive, legacy, dan
  mask lingkaran).
- Berlaku ke adaptive icon, ikon legacy, monochrome/themed icon, dan
  small icon notifikasi. **Splash dan logo besar tidak berubah** —
  konsep logo C ukuran besar tetap dipakai di splash, widget, dan
  kartu Tentang. Fitur tidak berubah.

## Baru di v2.2.1 — logo C jadi logo resmi Kadan

- **Logo C resmi** (K putih kuping kucing + ekor lengkung + titik cyan
  di gradasi royal blue) dipasang di semua tempat brand: ikon
  launcher (adaptive + legacy + monochrome/themed + small icon
  notifikasi), splash (sistem Android 12+ dan lapisan Compose),
  header semua widget, kartu Tentang Kadan, dan `kadan-logo.png` repo.
- Maskot kucing tetap hidup di dalam aplikasi (dashboard, mode chat,
  sesi fokus, Knote) — yang diganti cuma logo brand, fitur tidak berubah.

## Baru di v2.2.0 — mode chat mini-AI lokal + fix "jam 8 malem"

- **Mode chat** (ikon chat di header Home): bikin pengingat pakai
  bahasa santai, mis. "ingetin gw nanti jam 8 malem update muse,
  notif aja". Kadan membalas draft konfirmasi (judul, tanggal/jam
  WIB, notif/alarm) dengan tombol Simpan / Ubah / Batal — belum
  disimpan sebelum dikonfirmasi. Koreksi multi-turn jalan:
  "ganti alarm", "majukan 30 menit", "bukan hari ini, besok",
  "jam 9 aja". Ambigu ("nanti malem" tanpa jam) ditanya jamnya,
  tidak ditebak. "Besok gue ada tugas apa?" dijawab dari data
  tugas yang ada. Semua parser deterministik lokal, offline,
  tanpa API AI; simpan lewat jalur reminder/alarm existing.
- **Fix parser**: "malem" sekarang dikenali sama seperti "malam"
  — "jam 8 malem" = 20.00 (sebelumnya salah baca 08.00). Berlaku
  juga di mode Teks Tambah tugas, yang sekarang ikut membaca
  "notif aja" / "pakai alarm" / "mode teks".

## Baru di v2.1.1 — splash kucing + Knote dibagusin

- **Splash screen baru**: layar pembuka navy malam `#03061C` dengan
  kucing Kadan (splash sistem Android 12+), dilanjutkan lapisan
  Compose singkat (±800 ms, ketuk buat langsung masuk) berisi kucing
  varian hari ini — malam hari ngantuk — wordmark Kadan, dan tagline.
  Tidak ada lagi flash putih sebelum app tampil, dan splash tidak
  menghalangi buka-dari-notifikasi (capture/Knote/fokus langsung
  terbuka) maupun onboarding. Aktifkan "Kurangi animasi" buat
  melewatinya.
- **Knote lebih rapi**: header Knote (kucing dalam ring, chip
  statistik berikon), kartu Harian dengan tombol Tulis/Buka yang
  jelas, chip filter terpilih bercentang, kolom cari dan kartu knote
  lebih tegas hierarkinya, empty state dengan contoh format
  (`[[wikilink]]`, checklist, `#tag`), editor judul lebih tegas,
  isi lebih lega dibaca, meta jadi pill ringkas, dan toolbar format
  jadi pill berikon. Tanpa perubahan data/logika — murni poles
  visual, tanpa migrasi DB.

## Baru di v2.0.11 — Harian + streak nulis, teks makin natural

- **Knote Harian**: kartu "Harian hari ini" di atas daftar Knote.
  Satu ketuk membuka (atau membuat) note harian hari itu berlabel
  Harian; streak nulis dihitung dari hari beruntun yang note
  hariannya benar-benar terisi (bukan cuma dibuka), lengkap dengan
  titik 7 hari terakhir. Tanpa migrasi DB — memakai label + tanggal
  buat yang sudah ada.
- **Mode teks tugas lebih natural**: "ingetin bawa buku besok jam 7",
  "beli kopi 30 menit lagi", "dalam 2 jam", "sejam lagi",
  "jam tujuh malam", "25 desember", "pekan depan", "bulan depan"
  sekarang terbaca jadi tanggal + jam. Hasil bacaan tetap tampil
  sebagai chip yang bisa dikoreksi sebelum Simpan.
- **Fondasi share note via link**: menu tahan-lama kartu knote ->
  "Link bagikan…" — token link acak per knote tersimpan lokal
  (bisa diganti/dimatikan; ganti token = link lama mati) dan knote
  bisa dibagikan sebagai halaman HTML bersih satu file, format yang
  sama yang nanti disajikan backend. Link publiknya sendiri baru
  aktif setelah domain + backend dipasang; app tidak pura-pura
  link-nya sudah hidup.

## Baru di v2.0.10 — poles quick chip, prioritas, ulangi

Tiga fitur ini sebenarnya sudah ada sejak v1.7.0; v2.0.10 memoles
celahnya, bukan bikin ulang:

- **Quick chip jam** ("1 jam lagi", "Nanti malam", "Besok pagi") kini
  menunjukkan jam hasilnya di label dan status terpilih, jadi kelihatan
  chip mana yang aktif. Lewat jam 19.00 labelnya jujur jadi
  "Besok malam · 19.00".
- **Prioritas** Tinggi kini juga nongol duluan di widget (sebelumnya
  widget urut jam saja), dan tugas tanpa jam diurutkan sebagai 08.00
  sesuai jam pengingat default-nya.
- **Ulangi** anti-duplikat: batal-centang lalu centang lagi tidak lagi
  melahirkan kemunculan kembar.

Termasuk perubahan v2.0.9 (Properti Knote bottom sheet) yang belum
sempat dirilis terpisah. Tanpa migrasi DB — data lama utuh.

## Baru di v2.0.9 — Properti Knote pindah ke bottom sheet

- Panel Properti tidak lagi nyampur inline di atas editor. Editor
  sekarang selalu bersih: header (ikon Baca/Tulis/Properti), banner
  judul, meta ringkas, lalu isi + toolbar format.
- Ketuk ikon info di header buat membuka **Properti knote** sebagai
  bottom sheet Material 3 terpisah (warna royal, ikon cover,
  label/folder, pengingat, lampiran gambar, metadata
  dibuat/diubah/kata/tautan). Tutup lewat swipe, tombol Selesai,
  ikon tutup, atau back — isi editor tidak bergeser/tertindih.
- Semua kontrol properti yang lama dipertahankan apa adanya,
  autosave tetap jalan. Tanpa migrasi DB.

## Baru di v2.0.8 — Knote kerasa app catatan beneran

- Ikon mode mata/pensil/info dari v2.0.7 dipertahankan; status
  autosave di meta editor sekarang jujur "Menyimpan…" saat kotor.
- Tidak ada tombol Simpan: autosave penuh. Toolbar format nempel
  di bawah (di atas keyboard), label ramah (Judul/Daftar/Checklist/
  Tautan/Kutipan) + aksi Coret baru, tanpa animasi spring per chip.
- Buka Edit langsung fokus nulis (kursor di akhir); knote kosong di
  mode Baca bisa diketuk buat mulai menulis.
- Mode Baca bebas simbol mentah: heading ####-######, ~~coret~~,
  ==sorot==, [label](url) tampil label saja (ketuk membuka tautan),
  gambar markdown, baris tabel, tag HTML, kutipan bersarang — semua
  terformat, bukan simbol mentah. Preview kartu ikut bersih.
- Metadata rapi: dibuat/diubah/kata/tautan keluar/backlinks di
  panel Properti; chip kartu jadi "N tautan" berikon graph.
- Data catatan lama tidak berubah — tanpa migrasi DB.

## Baru di v2.0.7 — mode Knote jadi ikon saja

- Kotak segmented **Baca | Tulis | Properti** di editor Knote
  dihilangkan. Sekarang tiga tombol ikon ringkas (mata = Baca,
  pensil = Tulis, info = Properti) dalam pill kecil sejajar
  header, di samping pin dan menu — tidak lagi makan satu baris
  penuh di atas isi note.
- Mode aktif tetap jelas: lingkaran royal blue di belakang ikon.
  Label tetap ada untuk aksesibilitas (contentDescription
  "Mode Baca" / "Mode Tulis" / "Properti knote" + status
  selected), fungsi tiap mode tidak berubah.

## Baru di v2.0.6 — layar Knote lebih rapih

- Segmented **Baca | Tulis | Properti** lebih ramping: tiga segmen
  sama lebar, ikon kecil + label, tinggi total ±42dp.
- Banner judul knote bukan lagi blok warna polos besar: wash gradasi
  aksen sangat tipis + lingkaran dekoratif samar + icon well gradien
  kecil, judul (maks 2 baris) dan meta label/pengingat rapih.
- Mode **Baca** ala dokumen: hierarki heading jelas (H1 bergaris
  aksen royal, H2 royal), paragraf lega, kutipan/callout
  (`> [!note]` dst) hanya aksen garis kiri tipis + label berikon —
  bukan kotak berwarna berat. Kode berlatar sangat tipis, wikilink
  royal tebal tanpa garis bawah (yang belum ada tetap bergaris).
- Meta editor satu baris ikon+teks kecil (kata, waktu baca,
  checklist, #tag, status simpan); chip label/#tag lebih kecil;
  backlinks & tautan keluar baris ringkas berikon + chevron dan
  kepala seksi berikon dengan pil jumlah.
- Mode Tulis & Properti ikut dirapikan (toolbar/field/panel lebih
  ramping). Data dan format note tidak berubah.

## Baru di v2.0.5 — kalender tidak kebuka sendiri

- Masuk halaman **Tugas terjadwal** tidak lagi langsung membuka
  dialog **Pilih tanggal**. Dialog kalender hanya terbuka saat
  tanggalnya (mis. "Selasa, 22 Desember" dengan chevron) diketuk.
  Akar masalahnya: handler navigasi halaman ikut menyalakan state
  dialog setiap tujuan halamannya Calendar; state dialog juga tidak
  lagi disimpan melewati rotasi/rekreasi activity.

## Baru di v2.0.4 — tambah tugas mode Teks, anti-glitch & anti-lag

- **Tambah tugas mode Teks** (switch **Biasa | Teks** di atas form
  Tambah tugas): tulis satu baris bahasa natural, misalnya
  "PR matematika besok jam 7 malam prioritas tinggi" — judul,
  tanggal (hari ini/besok/lusa/nama hari/tanggal N), jam
  (19:30, 19.30, jam 7 malam, setengah 8), prioritas
  tinggi/sedang/rendah, kategori (kata kunci atau "kategori X"),
  dan ulangi (harian/mingguan/tiap hari/…) dibaca otomatis.
  Hasil bacaan tampil sebagai chip pratinjau dan mengisi form
  detail di bawahnya, jadi tetap bisa diubah sebelum Simpan.
  Contoh bisa diketuk untuk mencoba; mode terakhir diingat.
  Ini beda dari **Mode teks** pengingat v2.0.3 (layar teks penuh
  saat jatuh tempo) — keduanya ada dan bisa dipakai bareng.
- **Glitch layar kunci fokus**: HOME sekarang dikirim sesudah
  overlay benar-benar tergambar (dulu seketika sesudah addView,
  transisi launcher berkedip di celah frame pertama); animasi
  masuk tidak lagi fade dari kosong; event konten app terkunci
  sesudah tombol keluar ditekan tidak lagi menaikkan ulang layar
  kunci (re-trigger loop); ikon app + gambar kucing di-cache/
  di-downsample supaya overlay naik lebih cepat.
- **Lag**: animasi pulse api streak, titik status sesi fokus, dan
  press-scale tidak lagi me-recompose layarnya tiap frame (nilai
  animasi dibaca di fase layer); countdown sesi tidak lagi
  me-recompose seluruh dashboard tiap detik; daftar tugas
  terfilter di-remember; jumlah link Knote dihitung sekali, bukan
  O(n²) per kartu saat scroll; bitmap Knote di-cache; gambar
  kucing/logo 512px di-downsample mendekati ukuran tampil;
  penjaga fokus tidak lagi memanggil PackageManager tiap tick.

## Baru di v2.0.3 — Mode teks

- MODE PENGINGAT di Tambah/edit tugas sekarang tiga pilihan:
  **Notifikasi saja**, **Mode teks**, **Alarm suara**. Mode teks
  menampilkan pengingat sebagai teks layar penuh yang jelas (judul
  tugas besar + catatan + tombol Selesai/Tunda 5/10 menit) **tanpa
  suara alarm** — beda dari notifikasi biasa yang cuma muncul di
  shade/heads-up.
- Pilihan tersimpan per tugas di kolom `reminderMode` yang sudah ada
  (nilai 2), jadi tidak ada migrasi database dan tugas lama tetap
  dengan mode sebelumnya. Edit tugas menampilkan mode tersimpan;
  tugas berulang mewarisi mode yang sama.
- Layar teks dibuka lewat full-screen intent notifikasi senyap.
  Di Android 14+ izin "tampil layar penuh" mungkin harus diizinkan
  manual di Pengaturan; tanpa izin itu pengingat tetap muncul
  sebagai notifikasi heads-up dan tap-nya membuka layar teks.

## Baru di v2.0.2 — anti-lag

- APK yang diinstal sekarang build setara release: R8 (minify +
  shrink resources) aktif dan tidak debuggable. Sebelumnya artefak
  CI adalah build debug murni — penyebab utama Kadan terasa lag
  (Compose + ART jalan mode debug). Tanda tangan tetap sama,
  update in-app tetap jalan.
- Gambar cover Knote di-decode di background (dulu sinkron di main
  thread tiap kartu masuk layar — jank scroll grid Knote).
- Selama sesi fokus: pemindaian jendela aksesibilitas 250→500 ms,
  query UsageStats penjaga cadangan jendelanya 15→4 detik, dan
  countdown overlay hanya digambar ulang saat detik berubah.

## Baru di v2.0.1 — fix glitch layar kunci sesi fokus

- Membuka aplikasi pilihan saat sesi fokus berjalan tidak lagi
  berkedip/glitch tanpa UI: layar kunci fokus sekarang naik sekali
  dan stabil. Akar masalahnya race antar deteksi aksesibilitas,
  polling jendela, dan penjaga cadangan — event beruntun membangun
  ulang overlay yang belum sempat attach, penjaga cadangan
  menurunkan layar kuncinya sendiri setelah user dilempar ke HOME,
  dan HOME/pencatatan percobaan berulang tiap polling.
- Tombol "Kembali ke sesi" dan "Ke layar utama" tetap jalan dan
  tidak lagi memicu layar kunci naik lagi selama transisi keluar;
  membuka lagi aplikasi terkunci tetap langsung diblokir. Kalau
  overlay gagal tampil, Kadan membuka layar sesi sebagai gantinya,
  bukan cuma melempar ke HOME tanpa penjelasan.

## Baru di v2.0.0 — Knote jauh lebih kaya

- **Editor Baca/Tulis**: mode Baca (WYSIWYG-lite) menyembunyikan simbol
  markdown — heading, tebal/miring, kutipan, kode, checkbox tampil
  terformat; mode Tulis tetap markdown + toolbar. Pin, wikilink,
  backlinks, graph, dan autosave tetap.
- **Warna, cover, label per knote**: palet keluarga royal blue,
  cover header gradien + ikon pilihan, label/folder dengan filter,
  plus filter #tag, seksi Disematkan + Terbaru, urut
  terbaru/terlama/judul, toggle grid/daftar, dan sorot pencarian.
- **Arsip & sampah**: arsipkan knote, pindah ke sampah, pulihkan,
  atau hapus permanen. **Pengingat per knote** (notifikasi, hidup
  lagi habis reboot), **duplikat**, **bagikan/ekspor .md & .txt**,
  salin isi, statistik kata/waktu baca, progres checklist, dan
  panel backlinks yang selalu tampil.
- **Template**: Rapat, Jurnal, Ide, PR, Belanja. **Lampiran gambar**
  dari galeri disimpan lokal di aplikasi dan tampil di kartu + editor.
- Migrasi database 5 ke 6 hanya menambah kolom Knote ber-default;
  knote dan tugas lama aman.

## Baru di v1.9.12 — kategori & ulangi lebih variatif, alarm suara

- **Kategori bawaan diperbanyak**: PR, Pekerjaan Sekolah, Pekerjaan
  Bisnis, Plan, Rutinitas (lama, tidak berubah) + **Client, Pribadi,
  Kesehatan, Ibadah, Belanja, Lainnya**. Tiap kategori ikon vektor +
  warna aksen sendiri di chip sheet Tambah tugas; kategori custom
  tetap bisa dibuat dan pilihan ikonnya ikut diperbanyak.
- **Ulangi diperbanyak dan semuanya nyata**: Sekali, Harian, **Hari
  kerja (Sen–Jum)**, **Tiap 2 hari**, **Tiap 3 hari**, Mingguan,
  **Bulanan**. Selesai dicentang, kemunculan berikutnya dibuat
  otomatis sesuai pola (hari kerja melompati Sabtu/Minggu, bulanan
  mengikuti kalender).
- **Mode pengingat per tugas**: *Notifikasi saja* (default) atau
  **Alarm suara**. Mode alarm menampilkan layar alarm penuh di atas
  lock screen, bunyi alarm sistem berulang + getar, tombol **Selesai**
  dan **Tunda 5/10 menit** (juga ada di notifikasinya). Berhenti
  sendiri setelah 2 menit kalau tidak disentuh. Butuh izin alarm
  tepat waktu; di Android 14+ izin tampil layar penuh mungkin harus
  diaktifkan manual — sheet Tambah tugas menampilkan statusnya dan
  tombol ke pengaturan, dan tanpa izin itu alarm tetap bunyi lewat
  notifikasi.
- **Set jam pengingat lebih jelas**: jam terpilih tampil (WIB), bisa
  diganti/dihapus, tanpa jam berarti pengingat 08.00 WIB; memilih
  Alarm suara langsung membuka pemilih jam.
- **Ikon sheet dipoles** (vektor konsisten, bukan emoji; logo
  monogram K dan maskot kucing tidak berubah) dan **animasi
  dipendekkan** (transisi 110–180ms) supaya lebih ringan di HyperOS;
  toggle Kurangi animasi tetap dihormati.
- Data: migrasi DB 4→5 hanya menambah kolom `reminderMode`
  (default notifikasi); tugas lama tidak berubah.

## Baru di v1.9.11 — ukuran logo app diperbaiki (patch saja)

- **Monogram K di ikon aplikasi diperkecil** masuk safe zone adaptive
  icon Android (lingkaran tengah 66dp dari kanvas 108dp), jadi tidak
  lagi kepotong tepi kiri/atas/bawah oleh mask launcher
  (lingkaran/squircle). Berlaku konsisten: adaptive + round +
  monochrome themed icon, ikon legacy, dan splash (memakai foreground
  yang sama).
- Desain dan warna logo tidak berubah; logo di dalam aplikasi
  (Tentang/widget) dan maskot kucing tetap seperti sebelumnya.
- Tanpa perubahan fitur/data.

## Baru di v1.9.10 — logo monogram K konsisten di semua tempat (patch saja)

- **Logo brand baru**: monogram **K** putih di royal blue `#1D44C8`,
  kuping kucing di atas stem + kaki lengkung ekor (launcher mulai
  v1.9.9, dilengkapi di v1.9.10). Dipakai konsisten di launcher
  icon (adaptive + round + monochrome themed icon), ikon
  notifikasi, splash Android 12+, kartu Tentang di Pengaturan,
  header widget, dan README ini.
- **Maskot kucing tetap** di konten aplikasi (header, empty state,
  nav Home, layar fokus, Knote) — yang diganti cuma logo brand.
- Tanpa perubahan fitur/data.

## Baru di v1.9.7 — Fokus lebih ketat, Graph Knote hidup, 6 widget baru (patch saja)

- **Fokus Kadan diperketat**: layar kunci sekarang focusable (back
  gesture/key tidak lagi lolos ke app terkunci), overlay tidak turun
  saat recents/shade notifikasi/launcher muncul, deteksi app terkunci
  lewat event window-state + content-changed + polling daftar jendela
  4x/detik (split-screen/floating/deep link notifikasi ketahuan),
  app terkunci langsung dilempar ke home, percobaan membuka app
  terkunci dicatat. Mematikan aksesibilitas di tengah sesi = sesi
  batal + tercatat + notifikasi peringatan. Sesi yang masih jalan
  setelah restart HP lanjut dan langsung diperiksa saat service
  terhubung. Jujur: tanpa device owner, Android tetap mengizinkan
  user mematikan aksesibilitas, force-stop, uninstall, atau safe
  mode — itu tidak bisa dicegah app biasa, sekarang minimal tercatat.
- **Layar kunci Fokus**: countdown live per detik, progress ring
  sesi, ikon + nama app terkunci, maskot Kadan, tombol jelas.
- **Graph Knote**: sedikit node berkumpul rapat di tengah, banyak
  node layout force-directed, node bisa diseret, pinch zoom + pan,
  ukuran node mengikuti koneksi, tap node = highlight koneksinya
  (tap lagi / tombol Buka Knote buat membuka), 0 koneksi ada hint
  contoh [[Judul]] pakai judul knote asli + garis putus-putus,
  kartu graph proporsional jumlah node.
- **6 widget baru** (total 7): Streak, Pengingat Berikutnya compact,
  Tugas Hari Ini besar dengan checkbox selesai, Aksi Cepat
  (Tugas/Knote/Fokus), Knote pinned/terakhir, Progress Hari Ini.
  Data nyata Room/DataStore, refresh saat data berubah, resize bebas.

## Baru di v1.9.5 — density beneran ringkas (patch saja)

- **Kartu pengingat 146 -> 118 (v1.9.4) -> 84dp** — tombol
  Fokus/Tambah pindah ke kanan sejajar teks (bukan baris sendiri),
  judul 23 -> 19sp, label 15 -> 12sp, detail 15 -> 13sp, padding
  17/12 -> 13/10dp.
- **Kartu streak ringkas di Home** — padding 16/14 -> 13/10dp,
  judul titleLarge 19/25 -> titleMedium 15/20sp, lingkaran 7 hari
  36 -> 30dp, jarak antar-bagian 12 -> 8dp.
- **Header & tipografi turun** — "Hari ini" 35 -> 26sp, "Kadan"
  25 -> 21sp, "Daftar tugas" 23 -> 19sp, line-height teks dashboard
  size+6 -> size+3sp, headlineLarge 28 -> 24sp, titleLarge
  19 -> 17sp, bodyMedium 14 -> 13sp. Spacing layar 20 -> 14dp,
  kartu 16 -> 12dp, hero 20 -> 13dp.
- **Baris & navigasi ringkas** — baris tugas 56 -> 48dp, nav bawah
  69 -> 56dp (padding 21/19 -> 10/10dp), FAB 58 -> 48dp, chip
  kategori 48 -> 40dp, chip M3 bawaan 32dp. Target sentuh >= 40dp.
- **Emoji -> vektor** — freeze/centang/trofi streak memakai
  drawable vektor, bukan glyph emoji.

## Baru di v1.9.3 — Fokus Kadan tidak berfungsi: status jujur + anti-crash

- **Akar masalah** — deklarasi service di manifest dan
  `res/xml/kadan_focus_accessibility.xml` sebenarnya valid
  (permission, intent-filter, meta-data, deskripsi semua ada). Yang
  rusak: (1) deteksi lama menggabungkan daftar toggle
  `Settings.Secure` dengan daftar layanan berjalan, jadi UI bilang
  "Aktif" padahal HyperOS bilang "Layanan ini tidak berfungsi"
  (toggle nyala, service tidak terikat — umum setelah update/reinstall
  APK sideload); (2) service & overlay tanpa perlindungan exception,
  satu error di coroutine/event bisa membunuh proses dan service
  tidak diikat ulang sampai toggle diulang; (3) `typeWindowsChanged`
  tanpa `flagRetrieveInteractiveWindows`, jadi event itu tidak
  dikirim sistem dengan andal.
- **Status 3 keadaan** — Pengaturan > Fokus menampilkan Berjalan /
  Toggle nyala tapi tidak berjalan / Mati, lengkap dengan kartu
  panduan perbaikan (toggle mati-nyala, Izinkan setelan terbatas di
  Info aplikasi) dan tombol langsung ke Aksesibilitas / Info aplikasi.
- **Anti-crash** — `onServiceConnected` memasang `serviceInfo`
  programatik, semua handler event/overlay dibungkus try/catch +
  log `KadanFocus`, coroutine observer punya exception handler.
- **Setelah update ke versi ini** — kalau Fokus Kadan tertulis tidak
  berfungsi, matikan toggle-nya di Aksesibilitas lalu nyalakan lagi
  (sekali saja; binding lama memang harus diikat ulang).

## Baru di v1.9.0 — streaks, pengaturan rapi, animasi smooth

- **Streak harian** — selesaikan minimal 1 tugas per hari
  (Asia/Jakarta, dari `completedAt` asli). Kartu streak di Home dan
  Pengaturan: angka hari, kalender mini 7 hari, rekor terbaik,
  progress ke milestone berikutnya.
- **Freeze** — stok awal 1; kalau kemarin kosong padahal streak
  sedang jalan (≥2 hari), freeze otomatis dipakai supaya streak
  tidak putus. Milestone 7/14/30 memberi +1 freeze (maks stok 2).
  Milestone 3/7/14/30 memunculkan kartu perayaan sekali.
- **Persistensi streak** — best/freeze/milestone di DataStore
  (`kadan_settings`), tanpa migrasi Room.
- **Pengaturan dirombak** — kartu Tentang Kadan + versi + Cek update
  paling atas sheet, lalu streak, lalu section Tampilan / Fokus /
  Data dengan ikon chip konsisten dan spacing seragam.
- **Animasi lebih smooth** — transisi antar tab (fade+slide spring
  searah tab), transisi layar Fokus/Knote/Info device/Struktur data,
  `animateItem` di list tugas, press-scale kartu/tombol/nav, pill nav
  dan label yang menganimasi, progress hari ini + streak yang
  menganimasi, centang tugas scale-in, entrance stagger di
  Pengaturan. Durasi 200–350ms spring.
- **Kurangi animasi** — toggle baru di Pengaturan > Tampilan
  (tersimpan di DataStore); mematikan/mempersingkat semua gerak di atas.

## Baru di v1.8.0 — Knote fluid redesign

Knote tidak lagi daftar kaku satu kolom:

- **Masonry 2 kolom** — kartu staggered tinggi bervariasi, entrance
  stagger fade+rise, press scale spring saat ditekan.
- **Kartu hidup** — strip gradient royal per knote (dari #tag pertama /
  hash judul), chip #tag dari body (ketuk = filter), chip jumlah
  wikilink, progress checkbox, waktu relatif ("baru saja", "5 mnt
  lalu") + jumlah kata, indikator pin.
- **Header hero** — gradient royal + maskot kucing + chip statistik
  (total, disematkan, wikilink, #tag).
- **Filter & urutan** — chip Semua / Disematkan / #tag yang ditemukan,
  toggle Terbaru / Judul A–Z, seksi Disematkan selalu di atas,
  pencarian dengan tombol clear animasi.
- **FAB extended** "+ Knote baru" yang menyusut jadi ikon saat scroll,
  menggantikan tombol full-width.
- **Long-press kartu** — sematkan/lepas sematan, buka, hapus
  (dengan konfirmasi).
- **Editor** — toolbar markdown + tombol #tag, hitung kata live,
  chip #tag live, autosave debounce 1,2 detik dengan indikator status.
- **Empty state** — maskot + CTA + template Jurnal/Ide/PR yang membuat
  knote terisi lalu langsung membuka editor.

## Baru di v1.7.0 — update besar dari ROADMAP

Semua isi ROADMAP (disimpan 2026-12-22) dikerjakan:

- **Quick chip jam** — di JADWAL sheet Tambah tugas: "1 jam lagi",
  "Nanti malam" (19.00, besok malam kalau sudah lewat), "Besok pagi"
  (07.00). Sekali ketuk langsung set tanggal+jam, tanpa picker.
- **Prioritas** — chip Rendah/Sedang/Tinggi, tersimpan di
  `tasks.priority`. Tinggi diurutkan duluan dalam hari yang sama dan
  dapat badge merah; Rendah badge redup; Sedang tanpa badge.
- **Ulangi harian/mingguan (auto-roll)** — chip Ulangi
  Sekali/Harian/Mingguan (`tasks.recurrence`). Tugas berulang yang
  diselesaikan (centang atau selesai sesi fokus) langsung melahirkan
  kemunculan berikutnya + alarmnya. Basis tanggal
  max(jatuh tempo, hari ini) supaya yang telat tidak melahirkan yang
  telat juga. Rutinitas lama (`isRecurring`) di-backfill jadi harian.
- **Kategori custom** — tombol "+ Kategori" di sheet: nama + pilih ikon
  dari drawable yang sudah ada, tersimpan di tabel `custom_categories`
  (label + kunci ikon). Muncul sebagai chip di sheet dan pilihan filter
  daftar tugas. Label duplikat ditolak.
- **Catatan tugas nyambung Knote** — `[[Judul Knote]]` di catatan tugas
  tampil sebagai chip link di baris tugas; diketuk membuka Knote
  langsung ke knote itu kalau ada.
- **Empty state** — kartu "Belum ada pengingat" dapat tombol
  "+ Tambah pengingat"; Home yang benar-benar kosong menampilkan
  ilustrasi kucing Kadan + tombol "Tambah tugas pertama" di tengah;
  Knote kosong juga dapat ilustrasi kucing + "Buat knote pertama".
- **Tombol Simpan** — hint kecil "isi judul dulu" saat masih abu-abu.
- **Bottom nav/FAB** — pill aktif "Home" dilebarkan (bobot + ikon lebih
  kecil, label tidak kepotong lagi), spacer tengah dilebarkan dan FAB
  sedikit dikecilkan supaya tidak nabrak ikon kalender.
- **Database v3** — migrasi asli 2→3 (`MIGRATION_2_3`): ADD COLUMN
  `priority`/`recurrence` ber-default + CREATE `custom_categories`.
  Bukan destructive; tugas dan knote lama utuh.

## Baru di v1.6.1 — Knote di depan, ikon ikut tema, diagram, animasi download

Perbaikan dari feedback atas v1.6.0:

- **Namanya Knote** — fitur note ala Obsidian sekarang resmi bernama
  **Knote** di semua teks yang dilihat user (judul layar, menu,
  Pengaturan, widget, kartu sambutan). Nama internal (`Note`, tabel
  `notes`) tetap, biar data lama tidak perlu migrasi.
- **Knote di halaman depan** — kartu utama di Home (di bawah kartu
  pengingat berikutnya): jumlah knote, dua knote terakhir (yang
  disematkan duluan) bisa diketuk, tombol **Buka Knote** dan
  **Knote baru** yang langsung masuk editor. Akses lama dari header
  dashboard, Pengaturan, dan widget tetap ada.
- **Ikon ikut palet tema** — ikon fitur baru tidak lagi tint `primary`
  polos (di tema gelap warnanya pucat kebiruan, kelihatan cyan sendiri).
  Sekarang ikon duduk di chip `primaryContainer` (biru muda di tema
  terang, royal dalam di tema gelap) dengan ikon `onPrimaryContainer`,
  konsisten di kartu Home, Pengaturan, layar Knote, graph, dan struktur
  data.
- **Diagram struktur data** — di layar Struktur data, di atas daftar
  tabel, ada diagram visual dari skema nyata: node `kadan.db` bercabang
  ke entitas `tasks` dan `notes` (kolom, tipe, badge PK, jumlah record
  dibaca dari database), plus relasinya dilabeli jujur — wikilink
  `notes.body [[Judul]] → notes.title`, `tasks.category` teks label
  (bukan tabel), dan tidak ada foreign key antara `tasks` dan `notes`.
  Tabel sistem SQLite disebut apa adanya.
- **Animasi download update kelihatan** — akar masalahnya: progress
  dikirim dari thread IO untuk menulis state Compose (update gampang
  ter-coalesce, bar kelihatan diam) dan bar baru muncul setelah koneksi
  GitHub tersambung. Sekarang progress selalu dikirim di Main thread,
  bar langsung muncul di 0% sejak tombol ditekan, dan tampilannya bar
  tebal ber-shimmer + persen besar yang bergerak + titik berdenyut +
  MB/kecepatan/ETA seperti sebelumnya.

## Baru di v1.6.0 — Big update: Knote, Struktur data, Royal blue, Widget

Empat hal sekaligus, data tugas lama aman (migrasi Room 1 → 2 beneran,
bukan destructive — tabel `tasks` tidak disentuh):

- **Knote gaya Obsidian** — entity `Note` baru di Room. Daftar knote
  (sematkan yang penting), editor markdown dengan toolbar sisip
  (bold/italic/heading/list/checkbox/wikilink/code/quote), pratinjau
  render sederhana (heading, **bold**, *italic*, list, checkbox yang
  bisa di-tap buat coret, quote, code block, divider), wikilink
  `[[Judul]]` yang bisa di-tap pindah knote (yang belum ada langsung
  dibikin), backlinks + tautan keluar, pencarian judul/isi, dan graph
  node-edge dari wikilink plus daftar koneksinya. Akses dari ikon Knote
  di header dashboard, Pengaturan, atau tombol Knote di widget. Judul
  harus unik (aturan Obsidian) supaya wikilink tidak ambigu.
- **Struktur data** — layar transparansi database dari Pengaturan:
  daftar tabel Room nyata dari `sqlite_master`, jumlah record per
  tabel, skema kolom dari `PRAGMA table_info`, SQL `CREATE TABLE`,
  sampel record (20 pertama per tabel), index, dan ukuran file
  `kadan.db` + `-wal` + `-shm`. Semua dibaca langsung, read-only,
  tidak ada angka dummy.
- **Royal blue elegant** — aksen utama digeser dari biru laut/cyan ke
  biru royal pekat (`#1D44C8`, gradient `#2E56E8 → #122E9E`, gelap
  `#8FA9FF` di atas navy malam) konsisten di tema terang/gelap,
  dashboard, sesi fokus, overlay, widget, dan warna notifikasi.
  Identitas dan struktur layar tidak berubah.
- **Widget baru** — kartu pengingat berikutnya (yang telat dilabeli
  TELAT, tidak disamarkan), sampai 4 tugas hari ini dengan tombol ✓
  buat tandai selesai langsung dari home screen (alarm ikut dibatalkan),
  quick add "+ Tugas" langsung ke capture sheet, tombol Knote dan Buka.
  Bisa di-resize bebas, refresh berkala 30 menit + langsung tiap data
  berubah.

Catatan jujur: markdown-nya subset sederhana (bukan CommonMark penuh,
tidak ada nesting bold-di-dalam-italic, tabel, atau gambar), graph-nya
layout lingkaran deterministik (bukan force-directed), dan widget
menampilkan maksimal 4 tugas hari ini (sisanya "+N lagi").

## Baru di v1.5.9 — Download update kelihatan prosesnya

Sebelumnya pas download update in-app tombolnya cuma abu-abu dan layarnya
diam — tidak ketahuan lagi jalan atau macet. Sekarang prosesnya nyata dan
selalu kelihatan: state jelas memeriksa → mengunduh → memverifikasi →
siap install / gagal. Saat mengunduh ada progress bar determinate yang
bergerak halus (tween) plus teks "Mengunduh vX.Y.Z — 42% (5,1 dari
12,2 MB)", kecepatan unduh (KB/d atau MB/d), dan estimasi sisa waktu.
Total ukuran dibaca dari Content-Length respons (fallback ukuran asset
dari API GitHub); kalau dua-duanya tidak ada, bar-nya indeterminate tapi
MB terunduh tetap berjalan. Update UI di-throttle (~150 ms / tiap persen
berubah) biar tidak jank. Selama download tombol jadi **Batalkan
unduhan** (file parsial dibuang); jaringan putus di tengah dilaporkan
jujur dengan tombol **Coba lagi**. Sebelum installer dibuka, file
diverifikasi: ukuran harus pas dan isinya beneran APK Kadan. Catatan
jujur: progress ini baru terasa saat update ke versi *sesudah* v1.5.9,
karena yang mengunduh v1.5.9 adalah versi lama yang belum punya
progress. Identitas visual, logika pengingat, sesi fokus, dan tanda
tangan APK tidak berubah.

## Baru di v1.5.8 — Info device jadi ringkasan hidup

Melanjutkan ikon info device di v1.5.7, layarnya sekarang dibuka kartu
hero biru ocean: model, merek, versi Android, chip ringkas (RAM, sisa
storage, resolusi, chipset), plus progress bar pemakaian RAM dan
penyimpanan internal (persen + "terpakai dari total · tersedia", dibaca
langsung dari sistem). Ada tombol **Salin spesifikasi** satu ketuk
(dengan umpan balik "Tersalin ✓") dan tombol **Perbarui** buat membaca
ulang angka tanpa keluar layar. Section **Baterai** baru menampilkan
data nyata sistem: level + progress bar, status dan sumber daya,
kesehatan, suhu, tegangan. Data nyata lain: waktu nyala sejak boot,
zona waktu, bahasa, versi kernel, refresh rate layar. Baris spek
dipisah divider halus, nilai rata kanan. Nilai yang sistem laporkan
kosong/"unknown" ditampilkan jujur sebagai "Tidak tersedia". Kartu
sambutan update juga diperbarui isinya ke catatan v1.5.8. Identitas
visual (chip biru muda/primary), logika pengingat, sesi fokus, overlay
kunci, dan update in-app tidak berubah; tanda tangan APK tetap permanen
seperti v1.5.6+.

## Baru di v1.5.5 — Ikon bersih: kucing transparan, sisanya vector

Logo kucing di header, bottom nav, Pengaturan, sesi fokus, dan overlay
sekarang pakai `kadan_cat_launcher` — kucing yang sama dengan latar
transparan, bukan PNG kotak biru `icon_cat_3d`. Semua ikon PNG 3D kotak
lainnya (settings, tugas, kalender, timer, notifikasi, mode gelap, fokus,
akses, info device, tombol Tambah) diganti vector Material Symbols
Rounded (`ic_kadan_*` + `ic_dashboard_*` yang sudah ada), ditint konsisten
mengikuti tema. Tidak ada lagi referensi `icon_*_3d` di kode UI; file PNG
lamanya masih di repo tapi tidak dipakai. Logika pengingat/notifikasi
tidak berubah.

## Baru di v1.5.3 — Layar sesi fokus & layar kunci dibetulkan

Bahasa desainnya tetap (biru laut/putih, kucing Kadan), strukturnya yang
dirapikan. Layar sesi sekarang punya ring timer sebagai hero: sisa waktu
gede di tengah ring, label "Fokus berlangsung" dan "berakhir pukul …" di
bawahnya. State-nya lengkap dan terbaca sekilas — belum mulai, berlangsung,
dijeda, selesai — dengan tombol utama kontekstual Mulai → Jeda → Lanjutkan.
Jeda itu beneran: hitungan membeku, layar kunci turun, dan Jangan Ganggu
diserahkan kembali selama jeda. "Akhiri sesi" sekarang terpisah di bawah
tombol utama dan minta konfirmasi, bukan lagi tombol yang sama dengan
tombol mulai. Aplikasi terkunci ditampilkan sebagai ikon asli + nama.

Layar kunci saat aplikasi terblokir dibuka juga dirombak hierarkinya:
kucing Kadan di atas, "Waktunya belum selesai", lalu ikon + "[Nama app]
terkunci X menit lagi", CTA primer "Kembali ke sesi", dan aksi keluar kecil
"Ke layar utama" terpisah di bawahnya. Kontras teksnya dihitung ulang
(semua ≥ 4.5:1; gradient tombol lama cuma 1.78:1 di ujung terangnya),
target sentuh ≥ 48dp, masuk dengan fade/slide singkat tapi CTA langsung
bisa ditekan, dan kontennya bisa di-scroll supaya font besar tetap usable.

## Baru di v1.5.2 — Ikon notifikasi Kadan beneran

Semua notifikasi (pengingat jatuh tempo, nudge PR, sesi fokus selesai,
overlay pengingat) sekarang pakai ikon kecil `ic_stat_kadan` — huruf K
yang sama dengan ikon launcher, digambar ulang di grid status bar 24dp
sebagai alpha mask putih. Placeholder ikon info sistem yang dipakai
sejak v1 resmi pensiun: notifikasi Kadan sekarang kelihatan Kadan,
bukan notifikasi generik yang gampang ke-dismiss.

## Baru di v1.4.1 — Run baru, tersangka utama dicopot

v1.4 gagal di CI pada step Build debug APK dengan satu-satunya
error publik "Process completed with exit code 1" — isi log-nya
hanya bisa dibaca setelah sign-in GitHub, jadi penyebab pastinya
belum terverifikasi dari log. v1.4.1 ini adalah run baru dengan
perbaikan tersangka utama, bukan tebak-tebakan buta: `animateItem()`
di baris tugas dicopot, karena itu panggilan paling sensitif
versi di antara semua yang ditambahkan v1.4, sementara motion
hero/stat (AnimatedVisibility) dipertahankan. Kalau run ini hijau,
tersangkanya terkonfirmasi; kalau masih merah, tersangka
berikutnya adalah dependency animasi / icon vector, dan log dari
run baru inilah yang akan dibaca.

## Baru di v1.4 — Design lock ala Fotara, tapi tetap Kadan

v1.3 merombak tampilan; v1.4 mengunci supaya tampilan itu tidak
melenceng lagi tiap ada layar baru. Pelajarannya dari Fotara
(analisis 2026-11-01, dari release notes publiknya — bukan dari
kode/asetnya, yang proprietary dan tidak dipublish): produk keliatan
cakep bukan karena satu layar, tapi karena semua layar pakai angka
yang sama, motion yang sama, dan ikon yang beneran.

- **Token spacing terkunci (`ui/theme/Spacing.kt`):** Screen 16,
  Section 12, Gap 8, Card 16, Compact 12, Hero 20, Tiny 4, Small 8,
  Large 16, FabClearance 80. Layar dilarang invent padding/gap di
  luar skala ini — kalau butuh angka baru, tambah di sini dulu.
- **Satu top bar (`ui/KadanTopBar.kt`):** tidak ada layar yang
  membangun TopAppBar sendiri lagi. Warna container, label brand
  "KADAN", ukuran headline, dan slot actions selalu sama, jadi
  ikon tidak geser-geser antar layar.
- **Satu motion (`ui/theme/Motion.kt`):** hero masuk pakai spring
  (drop -1/3 tinggi, damping 0.8, stiffness medium-low) + fade;
  kartu statistik fade + naik kecil, stagger 80 ms; baris tugas
  pakai `animateItem` bawaan LazyColumn. Selain itu tidak ada
  animasi — app pengingat yang menganimasikan segalanya terasa
  lambat, yang menganimasikan satu hal saat masuk terasa hidup.
- **Ikon launcher final (vector, bukan placeholder):** huruf K
  putih tebal dari tiga stroke di atas background biru laut
  `#0369A1` (`ic_launcher_foreground.xml`). Karena ini vector
  XML, ia bisa di-push lewat connector seperti file teks biasa —
  tidak seperti PNG yang harus di-upload manual. Ikon notifikasi
  masih pakai ikon info sistem — itu PR terpisah.
- **Yang TIDAK berubah:** logika pengingat, nudge PR 15:15 WIB,
  BootReceiver, widget, DataStore tema, Room `kadan.db`,
  applicationId, warna Biru Laut + Charcoal. Identitas Kadan
  dipertahankan; yang ditiru dari Fotara adalah disiplinnya,
  bukan warna cyan-glow / navy-nya, bukan densitas workspace-nya
  (Kadan tetap reminder-first, Home tetap satu layar cepat).

## Baru di v1.3 — Rombak Home, biar bedanya keliatan

v1.2 cuma ganti token warna, dan itu terbukti keliatan sama kayak
Disela di HP nyata (laporan Wildan 2026-11-01). v1.3 merombak layar
Hari Ini-nya, tanpa mengubah logika pengingat, data, atau capture:

- **Hero card biru laut solid:** kartu `primary` (bukan abu-abu lagi)
  dengan tanggal, satu headline status ("X tugas telat." /
  "X tugas tersisa." / "Hari ini bersih."), tugas berikutnya, dan
  progress bar tugas hari ini (selesai / total tugas jatuh tempo
  hari ini saja — tugas masa depan tidak ikut menggelembungkan bar).
- **Tiga kartu statistik terpisah:** Hari ini / Telat / Belum selesai
  jadi tiga kartu sendiri dengan strip aksen, bukan satu strip angka.
  Kartu Telat jadi `errorContainer` hanya kalau angkanya di atas nol.
- **FAB solid biru laut:** tombol Tambah pakai `primary`/`onPrimary`,
  bukan `primaryContainer` yang pudar.
- **Top bar bermerek:** label "KADAN" kecil warna primary di atas
  "Hari Ini" headline, di atas `surfaceContainerLow`.
- **Tema pindah ke footer:** chip Sistem / Terang / Gelap sekarang di
  kartu "Tampilan" di bawah daftar tugas, jadi bagian atas layar
  bersih untuk hero + statistik. Persistensi DataStore tidak berubah.
- **Kartu tugas ber-border:** tugas normal pakai `surfaceContainer`
  + border `outlineVariant` supaya kartunya kebaca di charcoal;
  tugas telat tetap `errorContainer` + kata "Telat".
- **Empty state baru:** kartu "Semua beres." menggantikan teks
  "Belum ada tugas" yang polos.
- **Yang TIDAK berubah:** semua logika v1.2 (alarm exact, nudge PR
  15:15 WIB, BootReceiver, widget, DataStore tema, Room `kadan.db`,
  applicationId sama — tugas lama tetap kebawa).

## Baru di v1.2 — Biru Laut + Hitam Charcoal, gaya semi-tech / SaaS

Desain dari referensi yang dikonfirmasi Wildan 2026-11-01 (kartu gelap,
pill/chip, header ringkas ala widget, light + dark dari widget yang sama),
diterjemahkan ke Material 3 Expressive — bukan jiplak komponen web/iOS.
Basisnya adalah codebase Kadan yang sudah di-rename di repo ini
(package `com.azerostudio.kadan`); v1.2 tidak mengubah package lagi.

- **Tema Biru Laut + Charcoal:** light primary `#0369A1`, dark primary
  `#38B6E8` di atas background charcoal `#0C1116`, kartu
  `surfaceContainer #17222A`. Dynamic colour (Material You) dimatikan
  default supaya brand konsisten. Satu-satunya file berisi hex adalah
  `ui/theme/Color.kt`; layar lain hanya pakai color roles.
- **Tema manual:** chip Sistem / Terang / Gelap di layar Hari Ini,
  tersimpan di DataStore (`kadan_settings`), bertahan setelah restart.
- **Header Hari Ini ala SaaS:** kartu ringkasan dengan angka besar —
  Hari ini / Telat / Belum selesai — plus nama tugas berikutnya.
  Prioritas tetap: telat dulu, lalu hari ini, lalu PR. Kata "Telat"
  tetap dipakai, bukan warna saja.
- **Widget Hari Ini (minimal):** `KadanWidgetProvider` + layout
  `widget_kadan.xml` — hitungan hari ini / telat / belum selesai,
  tugas berikutnya, tombol Tambah yang membuka capture sheet.
  Update saat app menyimpan/menghapus tugas dan saat onResume, bukan
  polling berkala (updatePeriodMillis = 0).
- **Yang TIDAK berubah:** logika pengingat sama persis (alarm exact,
  rantai nudge PR 15:15 WIB, BootReceiver, cek ulang database, plus
  hardening notifikasi di repo: cek izin + tangkap SecurityException).
  Ikon launcher/notifikasi masih placeholder — itu PR berikutnya,
  bukan bagian v1.2 ini.


## Yang ada di v1

### Kategori (persis, Bahasa Indonesia)
PR, Pekerjaan Sekolah, Pekerjaan Bisnis, Plan, Rutinitas. PR adalah
kategori prioritas utama.

### Layar "Hari Ini"
Scaffold + TopAppBar, baris FilterChip (Semua + 5 kategori), LazyColumn
berisi Card/ListItem dengan Checkbox (seluruh baris bisa diketuk, target
minimal 48 dp), judul di `titleMedium`, waktu/kategori di `bodySmall`
dengan `onSurfaceVariant`. Di atas list ada hitungan: berapa yang jatuh
tempo hari ini, berapa yang telat, berapa yang belum selesai. Tugas yang
telat tampil dengan `errorContainer` **dan** kata "Telat" — tidak pernah
warna saja.

### Capture (tambah tugas)
Satu ExtendedFloatingActionButton "Tambah" membuka ModalBottomSheet:
judul, FilterChip kategori, tanggal (DatePickerDialog), jam opsional
(TimePicker yang dibungkus AlertDialog — tidak ada TimePickerDialog di
Material 3 Compose), catatan opsional, Simpan (filled Button) dan Batal
(TextButton). Target: judul + kategori + tanggal selesai dalam ~10 detik.
Kategori default adalah PR. Mengetuk sebuah tugas membuka sheet yang
sama dalam mode ubah, termasuk tombol Hapus.

### Hapus dengan Undo
Menghapus tugas menampilkan Snackbar "… dihapus — Urungkan". Mengetuk
Urungkan mengembalikan tugas (dengan id baru, dan alarmnya dijadwalkan
ulang). Menutup Snackbar tanpa Urungkan berarti hapus permanen.

## Pengingat — bagian tersulit, dan yang paling jujur dibatasi

### 1. Nudge capture PR — Senin–Jumat 15:15 WIB
Setiap hari kerja, Kadan mengirim notifikasi: **"Hari ini ada PR apa?"**
Mengetuknya membuka capture sheet dengan kategori PR sudah terpilih.
Ini menjawab jebakan utama PR: kalau PR-nya saja lupa, maka PR itu juga
tidak akan pernah diinput. Nudge ini adalah pengingat untuk *mencatat*,
bukan pengingat untuk tugas yang sudah dicatat.

Jadwalnya adalah rantai, bukan alarm berulang: `PrNudgeReceiver`
menampilkan nudge lalu memanggil `ReminderScheduler.schedulePrNudge()`
lagi untuk hari kerja berikutnya. Alarm berulang tidak bisa melewati
Sabtu/Minggu, jadi rantai adalah bentuk yang benar. Semua waktu dihitung
di zona `Asia/Jakarta`, bukan UTC atau default perangkat.

### 2. Pengingat jatuh tempo
Setiap tugas mendapat satu alarm tepat (exact alarm) di tanggal/jamnya.
Tugas tanpa jam diingatkan jam 08:00 WIB di hari jatuh temponya.
Alarm disimpan per id tugas, dibatalkan saat tugas selesai/dihapus, dan
diperiksa ulang ke database sebelum notifikasi tampil (tugas yang sudah
selesai/dihapus tidak memunculkan notifikasi basi).

### 3. Setelah reboot
Alarm Android hilang saat reboot. `BootReceiver` (dengan izin
`RECEIVE_BOOT_COMPLETED`) menjadwalkan ulang semua pengingat tugas yang
belum selesai dan rantai nudge PR setelah `BOOT_COMPLETED`.

### Izin yang harus aktif agar pengingat benar-benar bunyi
1. **Notifikasi** (`POST_NOTIFICATIONS`, Android 13+): diminta sekali
   saat pertama dibuka. Tanpa ini, tidak ada pengingat yang bisa tampil.
2. **Alarm tepat** (`SCHEDULE_EXACT_ALARM`, Android 12+): ini bukan
   izin runtime, melainkan pengaturan sistem "Alarm & pengingat". Jika
   belum aktif, layar Hari Ini menampilkan banner dengan tombol ke
   Pengaturan. Jika izin ini ditolak, alarm jatuh kembali ke penjadwalan
   tidak-tepat (inexact) — aplikasi tidak boleh mengklaim pengingat
   tepat sudah terpasang dalam kondisi itu.

### Peringatan MIUI / Redmi — baca sebelum mengklaim pengingat "berfungsi"
Xiaomi (MIUI) agresif mematikan alarm/notifikasi aplikasi demi hemat
baterai, terlepas dari apakah kode di atas sudah benar. **Pengingat
Kadan belum terbukti berfungsi sampai diuji di HP Redmi yang nyata,
dengan aplikasi dikecualikan dari optimasi baterai.** Build yang lolos
di VM atau di CI tidak membuktikan apa-apa soal ini. Lihat "Yang harus
diuji pertama" di bawah.

## Yang TIDAK ada di v1 (sengaja dipotong)

- **Pengingat H-1 malam hari:** dijadwalkan sebagai v1.1. Alasannya
  sederhana: satu alarm ekstra per tugas menggandakan logika
  penjadwalan/pembatalan/reschedule, dan v1 harus membuktikan dulu bahwa
  satu alarm jatuh tempo + nudge PR benar-benar bunyi di HP nyata.
- **Auto-roll Rutinitas:** kolom `isRecurring` disimpan, tapi tugas
  Rutinitas belum otomatis bergulir ke hari berikutnya. Di v1 ia
  berperilaku seperti tugas biasa; pengguna mengubah tanggalnya atau
  membuat ulang. Jangan mengklaim sebaliknya.
- **Login, sync, backup cloud, dan statistik:** tidak ada di v1.2.
  Tema manual dan widget Hari Ini SUDAH ada di v1.2 (lihat di atas).
  Statistik / streak penuh masih kandidat berikutnya, setelah loop
  inti v1.2 terbukti di HP nyata.
- **Edit lewat gestur swipe:** tidak ada. Edit lewat ketukan pada tugas.
- **Ikon launcher final:** ikon yang ada sekarang adalah placeholder
  (cakram putih dengan celah di tengah, di
  `res/drawable/ic_launcher_foreground.xml`). Notifikasi v1 memakai ikon
  info sistem. Ganti keduanya begitu aset ikon Kadan yang sebenarnya
  tersedia.

## Cara build

### Opsi A — GitHub Actions (cara yang direkomendasikan untuk v1)
1. Buat repo GitHub baru (jangan push dulu sampai pemilik repo
   memutuskan nama repo dan visibilitasnya).
2. Salin seluruh isi folder ini ke root repo.
3. Push ke branch `main`. Workflow `.github/workflows/android.yml`
   otomatis berjalan dan mengunggah artefak `kadan-debug-apk`
   (file `app-debug.apk`, debug, belum ditandatangani rilis).
4. Unduh APK itu dari tab Actions repo, instal di HP Redmi, dan uji
   sesuai daftar di bawah.

Catatan: workflow ini tidak memakai `./gradlew` karena
`gradle-wrapper.jar` sengaja tidak disertakan (lihat
`gradle/wrapper/gradle-wrapper.properties`). Ia menginstal Gradle 8.7
lewat `gradle/actions/setup-gradle`. Jika wrapper ditambahkan nanti,
ganti langkah build menjadi `./gradlew assembleDebug`.

### Opsi B — Lokal (butuh Android SDK + JDK 17)
1. Instal Android Studio / command-line tools, terima lisensi SDK,
   dan instal platform Android API 34.
2. Sebelum build pertama, verifikasi versi di
   `gradle/libs.versions.toml` di halaman rilis resmi (AGP, Kotlin,
   Compose BOM, Room). Jangan menyalin versi dari blog tanpa memeriksa.
3. Jalankan `gradle assembleDebug` dari root proyek.
4. APK debug ada di `app/build/outputs/apk/debug/app-debug.apk`.

### Kenapa tidak ada APK di folder ini
Proyek ini ditulis di VM tanpa Android SDK dan dengan RAM bebas
~400 MB — build Gradle penuh di sana tidak realistis (download SDK
besar + OOM). Jadi yang dikirim adalah kode lengkap + workflow CI,
bukan APK biner. Lihat "Status verifikasi" di bawah.

## Status verifikasi (jujur, diperbarui untuk v1.2)

**Histori nyata v1.0.0 (era Disela, sebelum rename):** CI run #3
sukses, rilis v1.0.0 debug APK 9.59 MB, notifikasi bunyi di HP nyata,
dan nudge PR Senin 2026-10-26 15:15 WIB muncul. Bagian di bawah ini
adalah status ASLI saat v1 pertama ditulis, dan sudah tidak berlaku
lagi untuk klaim 'belum pernah di-build'.
**v1.2 terbukti terinstal di HP Wildan 2026-11-01** (screenshot:
chip Tema + header angka 0/0/0 ada di layar) — tapi tampilannya
dinilai "gada bedanya sama Disela", makanya v1.3 ini dirombak.
**v1.3 sendiri BELUM pernah di-build** sampai push v1.3 memicu CI
di repo Kadan; **v1.4 juga BELUM pernah di-build** sampai push
ini memicu CI yang sama.

## Status verifikasi asli v1 (per 2026-10-25, sebelum rename)

**Sudah diverifikasi di VM ini:**
- Seluruh file Kotlin/Gradle/Manifest/workflow ada dan terbaca; tidak
  ada impor `androidx.compose.material` (M2) di kode mana pun.
- Tidak ada warna hex di file layar (`ui/HomeScreen.kt`,
  `ui/CaptureSheet.kt`) — semua warna lewat peran `colorScheme`.
  Hex hanya ada di `ui/theme/Color.kt`, satu-satunya tempat yang
  diizinkan.
- Struktur proyek lengkap: settings, version catalog, manifest dengan
  tiga izin pengingat, Application, database Room, ViewModel, dua layar,
  tiga receiver notifikasi, dan workflow CI.

**BELUM diverifikasi (jangan diklaim sudah):**
- APK biner belum pernah di-build — tidak lokal (tanpa SDK), tidak
  lewat CI (belum ada repo / belum ada push).
- Notifikasi belum pernah diuji di HP nyata, apalagi di Redmi/MIUI.
- Nomor versi `material3` (lewat Compose BOM di catalog) harus dicek
  ulang di halaman rilis saat build pertama; jika BOM itu sudah tidak
  tersedia, bump catalog dan build ulang.
- Sintaks Kotlin belum dikompilasi oleh kotlinc/Gradle di VM ini
  (tidak ada kompiler Kotlin di PATH). Kode ditulis dengan hati-hati
  mengikuti API Material 3 yang terdokumentasi (termasuk tidak adanya
  TimePickerDialog), tetapi kompilasi pertama yang sah adalah build CI
  atau build lokal dengan SDK.

## Yang harus diuji pertama di HP Redmi

1. **Nudge PR:** atur jam sistem ke hari kerja sebelum 15:15, pastikan
   notifikasi "Hari ini ada PR apa?" muncul jam 15:15 WIB, dan
   mengetuknya membuka capture dengan kategori PR terpilih.
2. **Pengingat jatuh tempo:** buat tugas dengan jam 5 menit ke depan,
   tutup aplikasi, pastikan notifikasinya bunyi tepat waktu.
3. **Setelah reboot:** buat tugas, reboot HP, pastikan pengingatnya
   masih terjadwal (BootReceiver).
4. **Tema gelap + font besar:** aktifkan dark mode sistem dan ukuran
   font terbesar, pastikan tidak ada teks terpotong dan tidak ada warna
   yang hilang.
5. **Optimasi baterai MIUI:** jika notifikasi tidak bunyi, cek
   Pengaturan → Baterai → Kadan → "Tanpa batasan" / whitelist, lalu
   ulangi tes 1–2. Ini adalah langkah yang paling sering menentukan
   apakah reminder app "berfungsi" di Xiaomi.

## Struktur file

```
settings.gradle.kts, build.gradle.kts, gradle.properties
gradle/libs.versions.toml, gradle/wrapper/gradle-wrapper.properties
app/build.gradle.kts, app/proguard-rules.pro
app/src/main/AndroidManifest.xml
app/src/main/java/com/azerostudio/kadan/
  MainActivity.kt, KadanApplication.kt
  data/ Category.kt, Task.kt, TaskDao.kt, KadanDatabase.kt, TaskRepository.kt
  notifications/ NotificationHelper.kt, ReminderScheduler.kt,
                 ReminderReceiver.kt, PrNudgeReceiver.kt, BootReceiver.kt
  ui/ KadanViewModel.kt, HomeScreen.kt, CaptureSheet.kt
  ui/theme/ Color.kt, Type.kt, Shape.kt, Theme.kt
.github/workflows/android.yml
```
