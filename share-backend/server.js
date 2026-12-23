// Kadan Knote share-link backend (v2.0.13).
// Kecil, tanpa dependensi: Node stdlib saja, dengar di 127.0.0.1,
// Caddy yang menghadap publik (kadan.my.id).
//
// Model keamanan:
// - Token link (32 hex dari app, token share yang sudah ada sejak
//   v2.0.11) adalah kemampuan BACA publik: GET /s/<token>.
// - Tulis/hapus butuh rahasia pemilik terpisah (header
//   X-Kadan-Owner, dibuat app, disimpan lokal di HP, tidak pernah
//   ada di link publik). Upload pertama mengikat hash rahasia itu;
//   upload/hapus berikutnya harus cocok. Jadi orang yang menerima
//   link tidak bisa menimpa atau mematikan knote orang lain.
// - Di disk hanya hash token (nama file) + hash rahasia pemilik;
//   token mentah tidak disimpan.
// - Matikan/ganti link = DELETE sungguhan: file dihapus, GET
//   berikutnya 404. Header no-store + noindex di semua respons share
//   supaya Cloudflare/browser tidak menyimpan salinan basi.
"use strict";
const http = require("http");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");

const PORT = Number(process.env.PORT || 3090);
const DATA_DIR = process.env.KADAN_SHARE_DATA || path.join(__dirname, "data");
const MAX_BODY = 512 * 1024;
fs.mkdirSync(DATA_DIR, { recursive: true });

const TOKEN_RE = /^[a-f0-9]{32,64}$/;
const sha256 = (s) => crypto.createHash("sha256").update(s).digest("hex");
const fileFor = (token) => path.join(DATA_DIR, sha256(token) + ".json");

function timingSafeEq(a, b) {
  const ba = Buffer.from(String(a));
  const bb = Buffer.from(String(b));
  return ba.length === bb.length && crypto.timingSafeEqual(ba, bb);
}

function readNote(token) {
  try {
    return JSON.parse(fs.readFileSync(fileFor(token), "utf8"));
  } catch {
    return null;
  }
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function inlineHtml(text) {
  let out = escapeHtml(text);
  out = out.replace(/\[\[([^\]]+)\]\]/g, "$1");
  out = out.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  out = out.replace(/(?<!\*)\*([^*]+)\*(?!\*)/g, "<em>$1</em>");
  out = out.replace(/~~([^~]+)~~/g, "<del>$1</del>");
  out = out.replace(/`([^`]+)`/g, "<code>$1</code>");
  return out;
}

// Halaman publik bersih: format sama dengan noteHtmlPage di app,
// tanpa script, tanpa aset luar.
function noteHtmlPage(title, body, updatedAt) {
  let html = "";
  let inList = false;
  const closeList = () => {
    if (inList) { html += "</ul>\n"; inList = false; }
  };
  for (const raw of String(body).split("\n")) {
    const trimmed = raw.trim();
    if (!trimmed) { closeList(); continue; }
    if (trimmed.startsWith("### ")) { closeList(); html += `<h3>${inlineHtml(trimmed.slice(4))}</h3>\n`; }
    else if (trimmed.startsWith("## ")) { closeList(); html += `<h2>${inlineHtml(trimmed.slice(3))}</h2>\n`; }
    else if (trimmed.startsWith("# ")) { closeList(); html += `<h1>${inlineHtml(trimmed.slice(2))}</h1>\n`; }
    else if (/^- \[[xX]\] /.test(trimmed)) {
      if (!inList) { html += "<ul>\n"; inList = true; }
      html += `<li>☑ ${inlineHtml(trimmed.slice(6))}</li>\n`;
    } else if (trimmed.startsWith("- [ ] ")) {
      if (!inList) { html += "<ul>\n"; inList = true; }
      html += `<li>☐ ${inlineHtml(trimmed.slice(6))}</li>\n`;
    } else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
      if (!inList) { html += "<ul>\n"; inList = true; }
      html += `<li>${inlineHtml(trimmed.slice(2))}</li>\n`;
    } else if (trimmed.startsWith("> ")) {
      closeList(); html += `<blockquote>${inlineHtml(trimmed.slice(2))}</blockquote>\n`;
    } else {
      closeList(); html += `<p>${inlineHtml(trimmed)}</p>\n`;
    }
  }
  closeList();
  const safeTitle = escapeHtml(title || "Knote");
  const date = updatedAt
    ? new Date(updatedAt).toLocaleDateString("id-ID", {
        day: "numeric", month: "long", year: "numeric", timeZone: "Asia/Jakarta",
      })
    : "";
  return "<!doctype html>\n<html lang=\"id\"><head><meta charset=\"utf-8\">" +
    "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
    "<meta name=\"robots\" content=\"noindex,nofollow\">" +
    `<title>${safeTitle} · Knote</title><style>` +
    "body{font-family:system-ui,-apple-system,sans-serif;max-width:680px;" +
    "margin:0 auto;padding:40px 20px 56px;line-height:1.65;color:#18181b;background:#fff}" +
    "@media(prefers-color-scheme:dark){body{color:#f4f4f5;background:#0b1020}" +
    "blockquote{color:#a1a1aa;border-color:#3f3f46}code{background:#1e293b}" +
    ".meta,footer{color:#71717a}}" +
    "h1{font-size:28px;line-height:1.25;margin:0 0 8px}h2{font-size:21px;margin-top:28px}" +
    "h3{font-size:17px}.meta{color:#71717a;font-size:13px;margin:0 0 24px}" +
    "blockquote{border-left:3px solid #d4d4d8;margin:0;padding-left:14px;color:#52525b}" +
    "code{background:#f4f4f5;padding:1px 5px;border-radius:5px}" +
    "footer{margin-top:48px;color:#a1a1aa;font-size:13px}</style></head>" +
    `<body><h1>${safeTitle}</h1>` +
    (date ? `<p class="meta">Diperbarui ${escapeHtml(date)}</p>` : "") +
    html +
    "<footer>Dibagikan dari Knote · Kadan</footer></body></html>";
}

function gonePage() {
  return "<!doctype html>\n<html lang=\"id\"><head><meta charset=\"utf-8\">" +
    "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
    "<meta name=\"robots\" content=\"noindex,nofollow\">" +
    "<title>Link tidak aktif · Kadan</title><style>" +
    "body{font-family:system-ui,sans-serif;max-width:560px;margin:0 auto;" +
    "padding:64px 20px;line-height:1.6;color:#18181b;background:#fff;text-align:center}" +
    "@media(prefers-color-scheme:dark){body{color:#f4f4f5;background:#0b1020}}" +
    "h1{font-size:24px}p{color:#71717a}</style></head><body>" +
    "<h1>Link ini sudah tidak aktif</h1>" +
    "<p>Knote-nya mungkin sudah dimatikan atau linknya diganti pemiliknya.</p>" +
    "</body></html>";
}

function send(res, status, body, type) {
  res.writeHead(status, {
    "Content-Type": type || "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Robots-Tag": "noindex, nofollow",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer",
    "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'",
  });
  res.end(body);
}
const sendJson = (res, status, obj) => send(res, status, JSON.stringify(obj));

// Rate limit per IP (jendela geser 60 detik): tulis/hapus 30/menit,
// baca halaman publik 120/menit. Di belakang Cloudflare + Caddy, IP
// asli dari CF-Connecting-IP (fallback X-Forwarded-For hop pertama,
// lalu alamat socket). Map dibersihkan berkala supaya tidak tumbuh.
const RATE_WINDOW_MS = 60 * 1000;
const rateBuckets = new Map(); // kunci -> array timestamp
function clientIp(req) {
  const cf = req.headers["cf-connecting-ip"];
  if (cf) return String(cf).trim();
  const xff = req.headers["x-forwarded-for"];
  if (xff) return String(xff).split(",")[0].trim();
  return req.socket.remoteAddress || "?";
}
function rateLimited(key, limit) {
  const now = Date.now();
  const hits = (rateBuckets.get(key) || []).filter((t) => now - t < RATE_WINDOW_MS);
  hits.push(now);
  rateBuckets.set(key, hits);
  return hits.length > limit;
}
setInterval(() => {
  const now = Date.now();
  for (const [key, hits] of rateBuckets) {
    const fresh = hits.filter((t) => now - t < RATE_WINDOW_MS);
    if (fresh.length) rateBuckets.set(key, fresh);
    else rateBuckets.delete(key);
  }
}, RATE_WINDOW_MS).unref();

const server = http.createServer((req, res) => {
  const url = new URL(req.url, "http://127.0.0.1");
  const parts = url.pathname.split("/").filter(Boolean);

  const isWrite = parts.length === 3 && parts[0] === "api" && parts[1] === "share";
  const isRead = req.method === "GET" && parts.length === 2 && parts[0] === "s";
  if ((isWrite && rateLimited("w:" + clientIp(req), 30)) ||
      (isRead && rateLimited("r:" + clientIp(req), 120))) {
    return sendJson(res, 429, { error: "terlalu banyak permintaan, coba lagi sebentar" });
  }

  if (req.method === "GET" && url.pathname === "/health") {
    return sendJson(res, 200, { ok: true, service: "kadan-share" });
  }

  // Halaman publik: GET /s/<token>
  if (req.method === "GET" && parts.length === 2 && parts[0] === "s") {
    const token = parts[1].toLowerCase();
    const note = TOKEN_RE.test(token) ? readNote(token) : null;
    if (!note) return send(res, 404, gonePage(), "text/html; charset=utf-8");
    return send(res, 200, noteHtmlPage(note.title, note.body, note.updatedAt),
      "text/html; charset=utf-8");
  }

  // API pemilik: PUT/DELETE /api/share/<token>
  if (parts.length === 3 && parts[0] === "api" && parts[1] === "share" &&
      (req.method === "PUT" || req.method === "DELETE")) {
    const token = parts[2].toLowerCase();
    if (!TOKEN_RE.test(token)) return sendJson(res, 400, { error: "token tidak valid" });
    const owner = String(req.headers["x-kadan-owner"] || "");
    if (!/^[a-f0-9]{32,128}$/.test(owner)) {
      return sendJson(res, 401, { error: "rahasia pemilik tidak ada" });
    }
    const ownerHash = sha256(owner);
    const existing = readNote(token);
    if (existing && !timingSafeEq(existing.ownerHash, ownerHash)) {
      return sendJson(res, 403, { error: "bukan pemilik link ini" });
    }

    if (req.method === "DELETE") {
      try { fs.unlinkSync(fileFor(token)); } catch { /* sudah mati */ }
      return sendJson(res, 200, { ok: true, deleted: Boolean(existing) });
    }

    let size = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > MAX_BODY) {
        sendJson(res, 413, { error: "knote terlalu besar buat dibagikan" });
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      let payload;
      try {
        payload = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      } catch {
        return sendJson(res, 400, { error: "JSON tidak valid" });
      }
      const title = String(payload.title || "Knote").slice(0, 300);
      const body = String(payload.body || "");
      if (body.length > 400000) {
        return sendJson(res, 413, { error: "knote terlalu besar buat dibagikan" });
      }
      const record = {
        title,
        body,
        ownerHash,
        updatedAt: Number(payload.updatedAt) || Date.now(),
      };
      const tmp = fileFor(token) + ".tmp";
      fs.writeFileSync(tmp, JSON.stringify(record), { mode: 0o600 });
      fs.renameSync(tmp, fileFor(token));
      return sendJson(res, 200, { ok: true, url: `https://kadan.my.id/s/${token}` });
    });
    return;
  }

  return sendJson(res, 404, { error: "tidak ditemukan" });
});

server.listen(PORT, "127.0.0.1", () => {
  console.log(`kadan-share dengar di 127.0.0.1:${PORT}, data ${DATA_DIR}`);
});
