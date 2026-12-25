# Riwayat Versi

## 1.0.2 — 25 Desember 2026

- **Impor EDP:** QTY yang bernilai negatif (mis. `-1`) otomatis dibaca positif (nilai absolut). Baris tidak lagi dianggap tidak valid, sehingga hitungan item siap impor benar dan tombol **Simpan & Mulai Scan** aktif. `no_urut` negatif juga dinormalkan.
- Tes baru: `parseQty("-1") == 1` dan `negative_qty_rows_are_imported_as_positive`.

## 1.0.1 — 25 Desember 2026

- **Perbaikan scanner tidak merespons barcode:** debounce sebelumnya memakai sentinel `Long.MIN_VALUE` sehingga `now - last` overflow dan scan pertama selalu ditolak. Logika dipindah ke kelas `BarcodeDebouncer` + unit test (first scan, jendela debounce, ganti nilai).
- Tambah: ketuk layar kamera untuk fokus (AF/AE), resolusi analisis 1920×1080, daftar format barcode eksplisit (Code 128/39/93, EAN-13/8, UPC-A/E, ITF, Codabar, QR), detail error kamera/scanner ditampilkan di layar.

## 1.0.0 — 25 Desember 2026

- Rilis pertama: import EDP (`.xlsx` / `.csv` / `.docx`) + deteksi kolom otomatis, scan continuous CameraX + ML Kit (bundled), quick +1, input qty manual & mode dus (4 × 5 = +20), undo, riwayat scan, rekap urut kertas EDP (filter status, catatan, ceklis kertas, bagikan ringkasan), tandai selesai/arsip, ganti nama order, pengaturan, dan 19 tes awal.
