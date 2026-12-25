# Product Requirements Document (PRD) — Aplikasi Android **SOA Scanner**

> **Konteks untuk AI Coding Agent:** Dokumen ini adalah spesifikasi lengkap untuk membangun aplikasi Android *offline-first* bernama **SOA Scanner** dengan identitas visual/logo **Gramedia**. Aplikasi ini digunakan oleh karyawan toko (1 HP Android) sebagai alat bantu *recek* dan *packing* barang mutasi antar-toko berdasarkan file data dari EDP (`.xlsx`, `.csv`, `.docx`) dan kertas *continuous form* (rangkap merah-putih). Bangun dengan kode yang bersih, arsitektur modular, UI/UX operasional yang tegas dan profesional (tanpa gaya "template AI" / gradien neon).

---

## 1. Ringkasan Produk & Identitas Aplikasi

- **Nama Aplikasi:** SOA Scanner
- **Identitas & Logo:** Gunakan **logo Gramedia** pada:
  - *Launcher / App Icon* (adaptive icon Android: background putih bersih `#FFFFFF` atau biru Gramedia dengan logo di tengah, proporsi aman).
  - *Splash Screen* sederhana saat aplikasi dibuka (maks. 1 detik, langsung ke Beranda tanpa animasi berat).
  - *Header / Top Bar* layar Beranda (ukuran proporsional, tidak memakan ruang kerja).
  - *(Catatan aset untuk developer/agent: sediakan placeholder `res/drawable/logo_gramedia.png` atau vector drawable agar aset resmi Gramedia dapat langsung ditimpa tanpa mengubah kode layout.)*
- **Platform:** Android (Native: Kotlin + Jetpack Compose + Material 3 yang dikustomisasi rata/bersih)
- **Tanpa Login:** Aplikasi langsung membuka Beranda / Daftar Sesi saat pertama dijalankan.
- **Offline-First:** 100% fitur berjalan tanpa koneksi internet. Semua data sesi, item, dan log scan disimpan lokal di SQLite/Room.
- **Perangkat:** 1 HP Android yang dipegang operator *scanner* di meja *packing*.
- **Output Resmi:** Kertas *continuous form* dari EDP tetap menjadi dokumen resmi yang diceklis manual setelah semua barang selesai di-scan dan statusnya sesuai.

---

## 2. Alur Pengguna (User Flow)

1. **Beranda (Daftar Sesi)**
   - Tanpa login. Header menampilkan logo Gramedia + nama **SOA Scanner**.
   - Menampilkan daftar sesi mutasi (Aktif / Selesai) dan tombol utama **`+ Import File EDP`**.
2. **Import File EDP & Auto-Detect Kolom**
   - Pilih file `.xlsx`, `.csv`, atau `.docx` dari penyimpanan HP / WhatsApp / Google Drive melalui Android Storage Access Framework (`ActivityResultContracts.OpenDocument`).
   - Sistem otomatis memindai baris header dan memetakan kolom: `NO` (opsional), `ID`, `NAMA PRODUK`, dan `QTY`.
   - Tampilkan **pratinjau 3–5 baris pertama** + dropdown untuk koreksi manual jika deteksi otomatis meleset.
   - Setelah konfirmasi → simpan ke database lokal dan langsung buka layar **Scan**.
3. **Layar Scan Cepat & Packing**
   - Kamera belakang aktif terus-menerus (*continuous scan*) menggunakan **CameraX + Google ML Kit Barcode Scanning (bundled)**.
   - Mendukung barcode 1D (Code 128, Code 39, EAN-13, EAN-8, UPC-A/E, ITF, Codabar) maupun QR Code.
   - **Quick +1 (Default):** Setiap barcode yang terbaca otomatis menambah `scanned_qty + 1`.
   - **Input Qty Manual / Mode Dus (Perkalian):** Ketuk kartu item hasil scan (atau cari item manual) untuk menambah jumlah langsung (mis. `+20`) atau mode perkalian dus (mis. `4 dus × 5 rim = +20`, seperti kasus *PAPER ONE FC 75 GR A4*).
   - **Tombol Undo Sticky:** Selalu terlihat di area bawah layar kamera; 1 ketukan membatalkan log scan/input terakhir beserta notifikasi *toast*.
   - **Riwayat Scan (Sheet/Tab):** Menampilkan log berurutan (terbaru di atas) untuk memastikan apakah suatu barang sudah pernah di-scan atau belum.
4. **Layar Rekap & Pendamping Ceklis Kertas EDP**
   - Daftar default diurutkan berdasarkan **`no_urut` kertas EDP** (`#1`, `#2`, ..., `#95`) agar operator tidak melompat-lompat saat mencentang kertas fisik.
   - Filter cepat berdasarkan status: `Semua` | `Belum` | `Kurang` | `Lebih` | `Pas` | `Tidak di List`.
   - Fitur tambah **catatan singkat** per item (mis. *"dus penyok"*, *"kurang 1 rim"*).
   - Opsional checkbox kecil `Sudah Diceklis di Kertas` per baris.
   - Opsional tombol **Bagikan Ringkasan Selisih** (plain text siap kirim ke WhatsApp EDP).
5. **Tandai Sesi Selesai**
   - Simpan sebagai arsip lokal di Beranda agar sewaktu-waktu dapat dibuka kembali.

---

## 3. Spesifikasi Fungsional Detail

### 3.1 Parser File & Deteksi Kolom Otomatis
- **Format didukung:** `.xlsx` (Excel), `.csv`, dan `.docx` (baca tabel pertama pada dokumen Word).
- **Smart Header Matching (case-insensitive, trim spasi & simbol):**
  - `no_urut`: `no`, `no.`, `urut`, `baris`, `#`, `number` *(jika tidak ditemukan, otomatis generate 1..N sesuai urutan baris data)*
  - `sku_id`: `id`, `kode`, `sku`, `barcode`, `item id`, `kode barang`, `plu`, `id barang`, `part number`
  - `nama_produk`: `nama`, `nama produk`, `nama barang`, `deskripsi`, `item`, `produk`, `description`
  - `target_qty`: `qty`, `jumlah`, `jml`, `target`, `total`, `pcs`, `quantity`
- **Aturan Normalisasi Data (Wajib):**
  - `sku_id` **WAJIB disimpan sebagai `String`** (bukan `Int`/`Long`) agar angka nol di depan (leading zero, mis. `0012345`) tidak hilang. Lakukan `.trim()` dan hapus trailing `.0` jika berasal dari sel numerik Excel.
  - Abaikan baris kosong atau baris footer total (mis. baris tanpa `sku_id`).
  - `target_qty` diparsing ke `Int` positif.

### 3.2 Mesin Scanner & Utilitas Kamera
- **Continuous Scan** tanpa menutup preview kamera setelah berhasil membaca.
- **Debounce** untuk barcode yang sama agar tidak terjadi *double scan* tidak sengaja: default `1200ms` (sediakan pilihan di Pengaturan: `Cepat 800ms`, `Normal 1200ms`, `Aman 2000ms`).
- **Keep Screen On** selama berada di layar Scan.
- **Tombol Utilitas:**
  - Toggle **Flash / Senter**.
  - Toggle **Pause / Resume** kamera.
  - **Cari Manual** (ketik ID atau sebagian nama produk) jika barcode rusak/kusut atau dus tertutup.

### 3.3 Mode Input Qty Manual & Perkalian Dus
Tersedia melalui *Bottom Sheet* cepat saat operator mengetuk kartu item atau memilih dari pencarian manual:
- **Tab 1 — Tambah Langsung:** Masukkan angka `qty` (mis. `5`, `20`), lalu simpan (`+20`).
- **Tab 2 — Mode Dus / Kali:** Masukkan `Jumlah Dus` (mis. `4`) × `Isi per Dus` (mis. `5`), tampilkan pratinjau otomatis `4 × 5 = 20 pcs`, lalu simpan (`+20`, simpan `multiplier_detail = "4x5"`).

### 3.4 Status Item, Indikator Visual & Umpan Balik Audio/Haptic

| Status | Kondisi | Warna Badge | Teks Contoh | Audio & Getar |
| :--- | :--- | :--- | :--- | :--- |
| `BELUM` | `scanned == 0` | Abu-abu netral (`#64748B`) | `0 / 5 • Belum` | — |
| `KURANG` | `0 < scanned < target` | Amber (`#D97706`) | `3 / 5 • Kurang 2` | 1× beep pendek + getar ringan |
| `PAS` | `scanned == target` | Hijau (`#16A34A`) | `5 / 5 • ✓ PAS` | 1× beep nada tinggi + getar halus |
| `LEBIH` | `scanned > target` | Merah terang (`#DC2626`) | `6 / 5 • LEBIH +1` | 2× beep cepat peringatan + getar ganda |
| `TIDAK_DI_LIST` | `sku_id` tidak ada di sesi | Merah gelap / Ungu (`#7E22CE`) | `Tidak di List` | 1× nada error rendah + getar panjang |

### 3.5 Undo Cepat & Riwayat Scan (Scan History)
- **Tombol Undo Sticky:** Selalu tampil di layar Scan (non-aktif/redup jika belum ada log). Menekan Undo menghapus baris terbaru di `scan_logs`, mengurangi `scanned_qty` sesuai `delta_qty` pada `transfer_items`, dan menampilkan Snackbar/Toast: `"Dibatalkan: <NAMA PRODUK> (-<QTY>)"`.
- **Layar / Bottom Sheet Riwayat Scan:**
  - Urutan terbaru di atas.
  - Setiap baris menampilkan: `timestamp` (`HH:mm:ss`), `#no_urut`, `sku_id`, `nama_produk`, `delta_qty` (contoh `+1` atau `+20 (4x5)`), dan tombol **Hapus** per baris jika perlu mengoreksi item di tengah daftar.

---

## 4. Panduan Desain UI/UX (Bersih, Operasional & Tidak Kelihatan Buatan AI)

- **Hindari:** Gradien ungu/biru neon, glassmorphism, drop shadow tebal, corner radius berlebihan, atau animasi berat yang menghambat kecepatan scan.
- **Palet Warna:**
  - Latar Utama: `#F7F8FA` (putih keabuan lembut)
  - Permukaan Kartu: `#FFFFFF` dengan border tipis `#E2E8F0`
  - Teks Utama: `#0F172A` (charcoal/slate gelap)
  - Teks Sekunder: `#64748B`
  - Aksen Utama: `#1D4ED8` (biru korporat yang selaras dengan nuansa operasional Gramedia) atau `#0F172A`
  - Warna cerah (Hijau, Amber, Merah, Ungu) **hanya digunakan untuk status kecocokan**.
- **Tipografi:**
  - Sans-serif bersih (mis. `Inter` atau `Plus Jakarta Sans` / default Roboto yang tertata).
  - Gunakan **`fontFeatureSettings = "tnum"` (`tabular-nums`)** pada semua angka (`NO`, `ID`, `QTY`, `scanned/target`, waktu) agar sejajar vertikal seperti buku inventaris.
- **Ergonomi Lapangan:**
  - Semua tombol aksi utama (Undo, Senter, Mode Kali, Simpan) memiliki tinggi/area sentuh minimal **48dp**.
  - Tata letak **Layar Scan**: ±45% bagian atas untuk viewport kamera + bingkai scan horizontal; ±55% bagian bawah menampilkan kartu item terakhir yang di-scan (ukuran besar & jelas), bar progres sesi (`12 / 95 Item PAS`), tombol **Undo**, **Input Qty / Dus**, dan **Riwayat**.

---

## 5. Skema Database Lokal (Room / SQLite)

### Tabel `sessions`
| Kolom | Tipe | Keterangan |
| :--- | :--- | :--- |
| `id` | `Long` (PK, auto) | ID sesi |
| `nama_file` | `String` | Nama file sumber dari EDP |
| `tanggal_import` | `Long` | Epoch millis |
| `status` | `String` | `"AKTIF"` atau `"SELESAI"` |

### Tabel `transfer_items`
| Kolom | Tipe | Keterangan |
| :--- | :--- | :--- |
| `id` | `Long` (PK, auto) | ID baris item |
| `session_id` | `Long` (FK) | Relasi ke `sessions.id` (CASCADE) |
| `no_urut` | `Int` | Nomor baris sesuai kertas EDP |
| `sku_id` | `String` | ID/barcode barang (disimpan sebagai teks, indexed) |
| `nama_produk` | `String` | Nama barang |
| `target_qty` | `Int` | Jumlah target sesuai file EDP |
| `scanned_qty` | `Int` | Akumulasi hasil scan/input |
| `note` | `String?` | Catatan bebas per item |
| `checked_on_paper` | `Boolean` | Tanda sudah diceklis di kertas fisik |

### Tabel `scan_logs`
| Kolom | Tipe | Keterangan |
| :--- | :--- | :--- |
| `id` | `Long` (PK, auto) | ID log scan |
| `session_id` | `Long` (FK) | Relasi ke `sessions.id` (CASCADE) |
| `transfer_item_id` | `Long?` (FK) | Nullable jika barang `TIDAK_DI_LIST` |
| `raw_barcode` | `String` | Kode mentah dari scanner / input |
| `nama_produk_snapshot` | `String` | Nama produk saat di-scan (atau `"Tidak ada di list EDP"`) |
| `delta_qty` | `Int` | Jumlah yang ditambahkan (`1`, `5`, `20`, dll.) |
| `input_mode` | `String` | `"SCAN"`, `"MANUAL"`, atau `"MULTIPLIER"` |
| `multiplier_detail` | `String?` | Contoh: `"4x5"` jika menggunakan mode dus |
| `timestamp` | `Long` | Epoch millis |

---

## 6. Rekomendasi Arsitektur & Dependencies (Android)

- **Arsitektur:** MVVM + Repository Pattern (StateFlow untuk reaktivitas UI).
- **UI:** Kotlin + Jetpack Compose + Material 3 + Navigation Compose.
- **Scanner:** `androidx.camera:camera-camera2`, `camera-lifecycle`, `camera-view` + `com.google.mlkit:barcode-scanning` (versi *bundled* agar offline tanpa unduh model).
- **Database:** `androidx.room:room-runtime`, `room-ktx`, `room-compiler` (KSP).
- **File Parsing:**
  - `.xlsx`: FastExcel Reader (`org.dhatim:fastexcel-reader`) atau Apache POI minimal.
  - `.csv`: OpenCSV atau parser CSV ringan berbasis Kotlin.
  - `.docx`: Baca ZIP entry `word/document.xml` menggunakan `ZipInputStream` + `XmlPullParser` bawaan Android untuk mengekstrak baris `<w:tbl>` / `<w:tr>` / `<w:tc>` (ringan dan tanpa dependency besar).
- **Audio & Haptic:** `ToneGenerator` / `SoundPool` + `VibratorManager`.

---

## 7. Checklist Keamanan & Edge Cases yang Wajib Ditangani

1. **Anti Hilang Data:** Setiap 1 scan langsung di-*commit* ke Room dalam transaksi atomik (`transfer_items.scanned_qty` + insert `scan_logs`).
2. **Leading Zero pada Barcode/ID:** Pastikan `0012345` tidak berubah menjadi `12345` saat import Excel maupun saat dibandingkan dengan hasil scan kamera.
3. **Konfirmasi Reset / Hapus Sesi:** Gunakan dialog konfirmasi 2 langkah agar tidak terhapus tidak sengaja.
4. **Izin Kamera Ditolak:** Tampilkan pesan jelas dan tombol untuk membuka Pengaturan Aplikasi, sambil tetap mengizinkan mode **Cari & Input Manual**.
5. **Duplikasi ID di File EDP:** Jika file EDP memiliki 2 baris dengan `sku_id` yang sama, tampilkan pilihan *sheet* saat di-scan atau arahkan ke baris pertama yang statusnya masih `BELUM`/`KURANG`.
