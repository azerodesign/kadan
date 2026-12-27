# Changelog Kadan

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
- Launcher icon legacy + logo Pengaturan/updater kini logo Ember
  resmi (imp_f699629f); aset biru lama yang tidak terpakai dihapus.
  Label "Pratinjau" terakhir di Pengaturan diganti nama fiturnya.
- Mode Chat: "besok jam 8" tanpa pagi/malam diklarifikasi dulu
  (pagi/malam), sapaan dijawab kontekstual dari data lokal.
- Timeline Home tidak mengulang tugas di kartu Tugas berikutnya;
  navbar mengikuti posisi swipe pager secara real-time.
- Maskot Ember di onboarding, logo Ember di kartu update.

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
