# Riwayat Versi

## 1.3.0 — 26 Desember 2026

- **Scanner (Transfer Order & Recek EDP):** satu frame maksimal satu scan; label produk dengan barcode ISBN + barcode ID hanya men-scan barcode ID (prefer non-ISBN), barcode lain di frame yang sama dikunci sampai hilang dari kamera; cooldown 700 ms antar scan. QR/2D tidak dibaca lagi.
- **Validasi barcode acak (Transfer Order):** barcode hasil kamera harus ID produk (diawali ≥ 5 digit, bukan ISBN-13 polos `978/979`); kode acak/potongan seperti `D1` ditolak dengan bunyi error + toast "Barcode bukan ID produk". Lookup nama juga hanya menerima hasil dengan ITEMID/BARCODE yang persis sama (tidak lagi memakai satu hasil fuzzy).
- **Suara lebih kencang:** `ToneGenerator` volume 100 + nada lebih panjang.
- **Voice-over TTS (Bahasa Indonesia):** Transfer Order → "Total X pcs" (total qty SKU yang di-scan); Recek EDP → "Kurang X pcs, pas Y pcs, lebih Z pcs". Mengikuti setelan suara scanner.
- **Pencarian:** kolom cari SKU/nama produk di layar Rekap dan sheet Riwayat Transfer Order.
- **Angka diringkas:** semua tampilan Transfer Order memakai total pcs (jumlah transaksi dihapus dari kartu sesi, statistik, baris rekap, dialog selesai, ringkasan teks).
- **Label cache/API dihapus dari UI:** pil status CACHE/API/FALLBACK/OFF & chip "Mencari nama" tidak ditampilkan lagi.
- **Excel:** sheet `Log Detail` dihapus — export .xlsx hanya berisi sheet `Rekap`.
- **Animasi:** transisi antar layar fade + scale halus; splash logo muncul dengan animasi fade/scale.
- **Tes:** 56 → 61 (BarcodeDebouncer 8 kasus baru API 1-scan-per-frame, validasi barcode, ringkasan pcs, total qty per SKU).


## 1.2.1 — 26 Desember 2026

- **Nama file export bisa diedit & berlaku untuk Bagikan:** sheet Export kini punya kolom **Nama File** (default = nama sesi, mis. `Transfer Order 25 Des 2026, 10.00`) dengan ekstensi mengikuti format; nama yang sama dipakai untuk **Simpan ke File** (SAF) maupun **Bagikan** via FileProvider, jadi file yang dibagikan tidak lagi memakai nama `rekap_<judul>_<stempel waktu>`. Karakter tidak sah (`/ \ : * ? " < > |`) dibersihkan otomatis; nama kosong → `Transfer Order`.
- **Tes:** 55 → 56 (tambah tes `ExportNames.fileNameFor`/`safe`).


## 1.2.0 — 26 Desember 2026

- **Penamaan modul:** **Recek Transfer Order → Recek EDP** (aplikasi tetap **SOA Scanner**, modul 2 tetap **Transfer Order**).
- **Hapus per project/modul:**
  - Recek EDP: ikon hapus di tiap baris order → dialog konfirmasi (item, catatan, ceklis, riwayat scan ikut terhapus); **Hapus semua order** di bawah daftar.
  - Transfer Order: ikon hapus di tiap baris sesi → dialog konfirmasi (log scan sesi ikut terhapus, cache nama produk tetap); **Hapus semua sesi** di bawah daftar.
  - Pengaturan → Hapus semua data order tetap ada (menghapus semua modul + cache) dengan konfirmasi 2 langkah.
- **Tampilan lebih bersih & profesional:** teks penjelasan panjang dihapus/dipersingkat di layar awal (kartu modul jadi ringkas: ikon + nama + 1 baris), header, layar scan, rekap, sheet export/riwayat, pengaturan, dan dialog; footer "Berjalan offline · data tersimpan di perangkat", bullet fitur, badge "Tanpa login & captcha", dan keterangan "Tersimpan otomatis di perangkat" diganti status singkat "Tersimpan".
- **Tes:** 53 → 55 (tambah tes hapus satu order/sesi & hapus semua sesi tanpa menghapus cache).


## 1.1.2 — 26 Desember 2026

- **Export Transfer Order (Excel, Word, PowerPoint, PDF):** kolom **JUMLAH TRANSAKSI** dihapus dari tabel rekap — kolom tinggal **NO, SKU ID, NAMA PRODUK, TOTAL QTY**; lebar kolom NAMA PRODUK ditambah. Ringkasan teks & layar Rekap tidak berubah.
- **Perbaikan scanner (scan ganda):** barcode yang sama tidak dihitung ulang selama masih terlihat di kamera. Barcode harus keluar dari pandangan ± 0,6 dtk dulu dan tetap menunggu jeda debounce (800/1200/2000 ms) sebelum bisa dihitung lagi — berhenti kebiasaan 1 barang ter-scan 3–4× saat barcode ditahan di depan kamera. Berlaku untuk modul Recek Transfer Order dan Transfer Order.
- **Tes:** 50 → 53 (6 kasus `BarcodeDebouncerTest`, termasuk regresi barcode ditahan; `OutboundExportTest` memastikan kolom JUMLAH TRANSAKSI tidak muncul lagi di 4 format).

## 1.1.1 — 26 Desember 2026

- **Ganti nama modul (tanpa perubahan alur/data):** **Recek Mutasi → Recek Transfer Order**; **Pendataan Kirim EDP → Transfer Order**.
- Ikutan menyesuaikan: layar awal, judul layar (Recek Transfer Order / Transfer Order / Rekap Transfer Order), judul sesi default (`Transfer Order <tanggal>, <jam>`), ringkasan teks (`TRANSFER ORDER — ...`), judul export (`REKAP TRANSFER ORDER`; PDF footer `SOA Scanner · Transfer Order`), teks pengaturan & dialog hapus data.
- Nama file export kosong-judul: `rekap_transfer_order_<tanggal_jam>.<ext>`. Data & skema Room tidak berubah (tetap v2).

## 1.1.0 — 26 Desember 2026

- **Modul baru: Pendataan Kirim EDP.** Layar awal kini menampilkan pilihan modul (**Recek Mutasi** / **Pendataan Kirim EDP**); alur dan data Recek Mutasi tidak diubah.
- **Room v2 dengan `MIGRATION_1_2`:** tabel baru `outbound_sessions`, `outbound_logs`, `product_cache`; data Recek lama tetap utuh.
- **Scan Kirim EDP:** quick +1 continuous scan, input qty manual & mode dus (`4 × 5 = 20`), input SKU manual, undo, riwayat, toggle **Tambahkan Nama Produk Otomatis** per sesi (default ON) di form sesi, layar Scan, dan Rekap.
- **Auto-pivot:** `SUM(qty)` per `sku_id` + jumlah transaksi, urut `sku_id`, dengan normalisasi SKU (trim, nol depan aman, akhiran `.0` Excel dibuang).
- **Lookup nama produk otomatis** via API SOA Mobile (tanpa login/captcha di aplikasi; Store Number, Entity, Endpoint dapat diubah di Pengaturan):
  - cek `product_cache` dulu (`CACHED`); kalau belum ada → log `FALLBACK` + antrean async (dedupe per SKU, jeda 250 ms) → sukses `API_OK` + cache (`source = API`);
  - gagal koneksi/5xx → banner non-blocking *"Lookup otomatis nonaktif sementara (pakai cache/manual)"* + tombol **Coba lagi** (jeda 20 dtk; 401/403 → 60 dtk);
  - 404 → tidak di-cache, nama bisa diisi manual di Rekap; toggle OFF → status `OFF`;
  - lookup diulang otomatis untuk SKU tanpa nama saat layar Scan dibuka lagi.
- **Rekap Kirim EDP:** edit/isi nama produk per SKU, statistik (SKU unik, total pcs, transaksi, belum bernama), bagikan teks, tandai selesai / buka kembali (arsip Selesai).
- **Export 4 format** (penulis native, tanpa library tambahan): `.xlsx` (sheet `Rekap` + `Log Detail`), `.docx` (tabel rekap + halaman log detail), `.pptx` (slide judul + tabel, maks. 13 baris/slide), `.pdf` (A4, header tabel berulang, `Halaman X / Y`). Bisa **Simpan ke File** (SAF) atau **Bagikan** (share sheet via `FileProvider`).
- **Pengaturan:** bagian **Lookup Produk** (Store Number / Entity / Endpoint API), hapus semua data kini juga menghapus sesi Kirim EDP & cache.
- **Tes:** 23 → **50 tes** (tambah `SkuNormalizerTest`, `OutboundTextTest`, `ProductLookupTest`, `OutboundRepositoryTest`, `MigrationTest`, `OutboundExportTest`; smoke test 2 alur). Berkas export divalidasi dengan openpyxl, python-docx, python-pptx, dan pypdf.

## 1.0.2 — 25 Desember 2026

- **Impor EDP:** QTY yang bernilai negatif (mis. `-1`) otomatis dibaca positif (nilai absolut). Baris tidak lagi dianggap tidak valid, sehingga hitungan item siap impor benar dan tombol **Simpan & Mulai Scan** aktif. `no_urut` negatif juga dinormalkan.
- Tes baru: `parseQty("-1") == 1` dan `negative_qty_rows_are_imported_as_positive`.

## 1.0.1 — 25 Desember 2026

- **Perbaikan scanner tidak merespons barcode:** debounce sebelumnya memakai sentinel `Long.MIN_VALUE` sehingga `now - last` overflow dan scan pertama selalu ditolak. Logika dipindah ke kelas `BarcodeDebouncer` + unit test (first scan, jendela debounce, ganti nilai).
- Tambah: ketuk layar kamera untuk fokus (AF/AE), resolusi analisis 1920×1080, daftar format barcode eksplisit (Code 128/39/93, EAN-13/8, UPC-A/E, ITF, Codabar, QR), detail error kamera/scanner ditampilkan di layar.

## 1.0.0 — 25 Desember 2026

- Rilis pertama: import EDP (`.xlsx` / `.csv` / `.docx`) + deteksi kolom otomatis, scan continuous CameraX + ML Kit (bundled), quick +1, input qty manual & mode dus (4 × 5 = +20), undo, riwayat scan, rekap urut kertas EDP (filter status, catatan, ceklis kertas, bagikan ringkasan), tandai selesai/arsip, ganti nama order, pengaturan, dan 19 tes awal.
