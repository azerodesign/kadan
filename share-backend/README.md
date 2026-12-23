# Kadan share-link backend

Backend kecil share link Knote publik (`https://kadan.my.id/s/<token>`),
Node stdlib saja tanpa dependensi. Sumber kebenaran file ini; salinan
yang berjalan ada di VPS pemilik (`~/kadan-share/server.js`, systemd
`kadan-share.service`, dengar hanya di `127.0.0.1:3090`, Caddy yang
menghadap publik untuk `kadan.my.id`).

- `GET /s/<token>` — halaman HTML bersih satu knote (tanpa script),
  `404` kalau link sudah dimatikan/diganti.
- `PUT /api/share/<token>` — terbitkan/perbarui isi. Wajib header
  `X-Kadan-Owner` (rahasia pemilik dari app, tidak ada di link);
  upload pertama mengikat hash rahasia itu.
- `DELETE /api/share/<token>` — matikan link sungguhan (file dihapus).
- Di disk hanya hash token (nama file) + hash rahasia pemilik.
- Respons share selalu `Cache-Control: no-store` + `noindex`.

Catatan TLS: Cloudflare zone `kadan.my.id` memakai mode Flexible
(CF→origin HTTP :80) karena origin :443 tidak terjangkau dari
Cloudflare di VPS ini (522), pola yang sama dengan domain lain di
VPS yang sama. Publik tetap HTTPS lewat Cloudflare.
