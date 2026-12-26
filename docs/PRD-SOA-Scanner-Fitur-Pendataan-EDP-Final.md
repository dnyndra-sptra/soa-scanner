# PRD Final — Fitur Baru **SOA Scanner**
## Modul: **Pendataan Kirim EDP (Scan → Auto-Pivot → Lookup Nama Produk API → Export)**

> **Konteks untuk AI Coding Agent:** Ini adalah **fitur tambahan** di dalam aplikasi Android **SOA Scanner** yang sudah berjalan. Pertahankan fitur lama (*Recek Mutasi*) tanpa merusak alur, UI, maupun datanya. Pisahkan lewat menu pilihan di layar awal (Beranda).

---

## 1. Tujuan & Ruang Lingkup
Mempermudah karyawan saat mengirim produk ke EDP dengan alur:
1. Scan barcode (`+1`, input banyak qty sekaligus, atau mode dus/perkalian).
2. Auto-pivot (menggabungkan dan menjumlahkan `qty` per `sku_id`).
3. Lookup nama produk secara opsional lewat **ceklis `Tambahkan Nama Produk Otomatis`** (menggunakan API/endpoint yang sudah terkonfigurasi di lingkungan/backend, dengan cache lokal & fallback aman).
4. Export hasil rekap ke **Excel (`.xlsx`)**, **Word (`.docx`)**, **PowerPoint (`.pptx`)**, atau **PDF (`.pdf`)**.

---

## 2. Aturan Autentikasi & Keamanan (Wajib)
- **DILARANG** melakukan *auto-solve captcha* atau menanam (*hardcode*) `username`/`password` mentah di dalam source code APK.
- Jika endpoint membutuhkan autentikasi, gunakan mekanisme **token/session aman** atau konfigurasi *backend/proxy* internal yang dikelola tim IT.
- **Cache-First / Offline-Fallback:** Simpan hasil lookup (`sku_id` → `nama_produk`, `updated_at`) ke tabel lokal Room (`product_cache`). Jika offline, timeout, atau `HTTP 401/403/404/5xx`, aplikasi **tidak boleh crash**—cukup fallback ke `product_cache` → riwayat *Recek Mutasi* → `"-"` (atau input manual).

---

## 3. Navigasi & UI Awal
- Layar awal **SOA Scanner** (logo Gramedia + judul **SOA Scanner**, tanpa login) menampilkan 2 menu terpisah:
  1. **Recek Mutasi** (fitur lama — tetap sama).
  2. **Pendataan Kirim EDP** (fitur baru).

---

## 4. Alur Pengguna — Pendataan Kirim EDP
1. **Buat / Buka Sesi:** Judul opsional (default tanggal & jam).
2. **Toggle / Ceklis Lookup:** Sediakan checkbox **`Tambahkan Nama Produk Otomatis`** di form sesi baru dan di header/pengaturan modul (default `ON` jika endpoint tersedia, bisa dimatikan kapan saja).
3. **Scan & Input Cepat:**
   - Continuous scan (CameraX + ML Kit bundled) dengan *debounce* & tombol **Undo sticky**.
   - Input banyak qty sekaligus & **Mode Dus/Kali** (mis. `4 × 5 = 20`).
   - Saat `sku_id` masuk, jika ceklis aktif: cek `product_cache` dulu; bila belum ada dan ada koneksi, panggil API lookup secara *async/non-blocking* (jangan menghentikan kecepatan scan).
4. **Rekap Otomatis (Auto-Pivot):**
   - Agregasi `SUM(qty)` per `sku_id` + jumlah transaksi.
   - Izinkan edit/isi `nama_produk` manual jika masih kosong.
5. **Export 4 Format:**
   - `.xlsx` (sheet `Rekap` + `Log Detail`), `.docx`, `.pptx` (paginasi otomatis), `.pdf` (paginasi otomatis + header berulang).
   - Bagikan via `FileProvider` (`ACTION_SEND`) atau simpan via `CreateDocument`.

---

## 5. Skema Tambahan Room (Terpisah dari Fitur Lama)
- `outbound_sessions`: `id`, `judul`, `auto_lookup_enabled` (Boolean), `tanggal_buat`, `status`.
- `outbound_logs`: `id`, `session_id` (FK CASCADE), `sku_id` (String, indexed), `nama_produk` (String?), `lookup_status` (`"CACHED"`, `"API_OK"`, `"FALLBACK"`, `"OFF"`), `qty` (Int), `input_mode`, `multiplier_detail`, `timestamp`.
- `product_cache`: `sku_id` (PK String), `nama_produk` (String), `source` (`"API"`, `"IMPORT"`, `"TRANSFER"`), `updated_at` (Long).

---

## 6. Query Auto-Pivot (SQLite / Room)
```sql
SELECT
  sku_id,
  COALESCE(MAX(NULLIF(nama_produk, '')), '-') AS nama_produk,
  SUM(qty) AS total_qty,
  COUNT(*) AS jumlah_transaksi
FROM outbound_logs
WHERE session_id = :sessionId
GROUP BY sku_id
ORDER BY sku_id ASC
```

---

## 7. Edge Cases Wajib
- **Rate limit / batch scan:** Saat scan cepat beruntun, antrikan lookup API (mis. *debounce* per `sku_id` atau *batch* kecil) agar tidak membanjiri server.
- **Leading zero:** `sku_id` selalu `String` yang sudah di-`.trim()` dan tanpa trailing `.0`.
- **Session expired:** Jika API mengembalikan status auth gagal, tampilkan banner non-blocking *"Lookup otomatis nonaktif sementara (pakai cache/manual)"* tanpa memblokir proses scan & export.
