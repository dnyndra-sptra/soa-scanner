# SOA Scanner

**Aplikasi Android untuk operator toko** — dua modul dalam satu aplikasi:

1. **Recek EDP** — cocokkan hasil scan dengan file EDP (`.xlsx`, `.csv`, `.docx`) dan ceklis kertas *continuous form*.
2. **Transfer Order** — scan barang yang dikirim ke EDP tanpa file EDP, qty digabung otomatis per SKU (*auto-pivot*), nama produk dilengkapi otomatis dari API SOA Mobile, lalu diexport ke Excel, Word, PowerPoint, atau PDF.

Tanpa login, tanpa server sendiri; semua data tersimpan di SQLite lokal (Room). Layar awal menampilkan pilihan modul — **Recek EDP** tetap sama seperti sebelumnya.

| Layar awal — pilih modul | Transfer Order — sesi |
| :---: | :---: |
| ![Pilih modul](docs/screenshots/outbound-start.png) | ![Sesi Transfer Order](docs/screenshots/outbound-home.png) |

| Rekap Transfer Order — auto-pivot | Layar scan Transfer Order |
| :---: | :---: |
| ![Rekap Transfer Order](docs/screenshots/outbound-rekap.png) | ![Scan Transfer Order](docs/screenshots/outbound-scan.png) |

| Recek EDP — beranda | Rekap Recek EDP |
| :---: | :---: |
| ![Beranda Recek](docs/screenshots/app-home.png) | ![Rekap Recek](docs/screenshots/app-rekap.png) |

> Tangkapan layar adalah render aplikasi Android asli lewat Robolectric. Di layar scan, area kamera tidak bisa dirender di test runner (di HP kamera aktif normal). Tangkapan prototipe web lama: [`docs/screenshots/prototype-all.png`](docs/screenshots/prototype-all.png).

**Unduh:** [GitHub Releases — latest](https://github.com/dnyndra-sptra/soa-scanner/releases/latest) · `SOAScanner-1.3.0.apk` · ± 32 MB · Android 8.0+

---

## Daftar Isi

1. [Fitur](#1-fitur)
2. [Pasang di HP](#2-pasang-di-hp)
3. [Modul Recek EDP](#3-modul-recek-edp)
4. [Modul Transfer Order](#4-modul-transfer-order)
5. [Data & privasi](#5-data--privasi)
6. [Struktur proyek](#6-struktur-proyek)
7. [Build sendiri](#7-build-sendiri)
8. [Uji otomatis](#8-uji-otomatis)
9. [Prototipe web](#9-prototipe-web)
10. [Riwayat versi](#10-riwayat-versi)
11. [Lisensi & kredit](#11-lisensi--kredit)

---

## 1. Fitur

**Layar awal**
- Logo Gramedia + judul **SOA Scanner**, tanpa login: dua kartu modul **Recek EDP** dan **Transfer Order** (ikon, satu baris keterangan, panah).
- Pengaturan (ikon kanan atas): suara/voice-over & getar, debounce scanner, layar tetap menyala, Lookup Produk, reset order, hapus semua data.

**Modul Recek EDP (alur Recek tetap sama)**
- Import file EDP `.xlsx`, `.csv`, `.docx` (tabel pertama) lewat pemilih file Android; deteksi otomatis header & kolom (alias Indonesia/Inggris) + pratinjau 3–5 baris + koreksi manual.
- Normalisasi: `sku_id` selalu String (nol depan aman, akhiran `.0` Excel dibuang, notasi ilmiah diubah); QTY negatif (`-1`) dibaca positif; baris footer/kosong dilewati; `no_urut` otomatis 1..N bila kolom `NO` tidak ada.
- Scan continuous CameraX + ML Kit *bundled* (offline), quick +1, debounce barcode, tap-to-focus, senter, jeda kamera; cari manual, input qty / mode dus, undo sticky, riwayat scan.
- Rekap urut kertas EDP, filter status, catatan, ceklis kertas, bagikan ringkasan teks, tandai selesai/arsip, buka kembali, ganti nama order.
- **Hapus order:** ikon tempat sampah di setiap baris order (dengan konfirmasi) + **Hapus semua order** di bawah daftar.
- **Voice-over hasil scan:** setelah scan menyebut *"Kurang X pcs, pas Y pcs, lebih Z pcs"* (voice-over hanya aktif bila suara scanner menyala).

**Modul Transfer Order (baru di 1.1.0)**
- Buat sesi (judul opsional, default tanggal & jam) + toggle **Tambahkan Nama Produk Otomatis** (default ON, bisa diubah kapan saja di form sesi, layar Scan, dan Rekap).
- Scan continuous + quick +1, input qty banyak sekaligus, mode dus (`4 × 5 = +20`), input SKU manual, undo sticky, riwayat scan.
- **Auto-pivot**: `SUM(qty)` per `sku_id`, urut `sku_id`. Di layar semua angka diringkas jadi **total pcs** (tanpa jumlah transaksi); label cache/API lookup tidak ditampilkan di UI.
- **Lookup nama produk** otomatis dari API SOA Mobile (async, antre, cache lokal, fallback aman — detail di [bagian 4](#4-modul-transfer-order)).
- Edit/isi nama produk manual per SKU di layar Rekap.
- **Voice-over hasil scan:** menyebut total qty SKU yang baru di-scan (*"Total 4 pcs"*), aktif bila suara scanner menyala.
- **Pencarian:** kolom cari SKU/nama produk di layar **Rekap** dan **Riwayat scan**.
- **Export 4 format**: `.xlsx` (hanya sheet `Rekap`), `.docx`, `.pptx` (paginasi otomatis), `.pdf` (paginasi otomatis + header tabel berulang). Nama file diisi di sheet Export (default nama sesi) dan dipakai untuk **Simpan ke File** maupun **Bagikan** (share sheet via `FileProvider`).
- Bagikan ringkasan teks (WhatsApp/email), tandai sesi selesai → arsip Selesai, buka kembali.
- **Hapus sesi:** ikon tempat sampah di setiap baris sesi (dengan konfirmasi) + **Hapus semua sesi** di bawah daftar (cache nama produk tetap).

---

## 2. Pasang di HP

1. Buka halaman [Releases](https://github.com/dnyndra-sptra/soa-scanner/releases/latest), unduh `SOAScanner-1.3.0.apk`.
2. Buka file APK, izinkan **Instal aplikasi tidak dikenal** untuk Chrome / File Manager bila diminta.
3. Buka **SOA Scanner**, izinkan **kamera** saat diminta. Kalau ditolak, scanner otomatis memakai mode manual (input SKU + qty) — tidak crash.
4. Pilih modul di layar awal. Untuk Transfer Order: **Buat Sesi Baru** → **Mulai Scan** → scan → **Rekap** → **Export**.

Update versi cukup memasang APK baru di atas aplikasi lama (keystore sama, data tetap tersimpan). Update 1.0.x → 1.1.x menjalankan migrasi Room 1 → 2 otomatis; order Recek EDP lama tetap utuh. Butuh **Android 8.0 (API 26)** atau lebih baru.

Izin di APK: `CAMERA`, `VIBRATE` (plus `INTERNET`/`ACCESS_NETWORK_STATE` bawaan library ML Kit). Izin internet dipakai juga untuk lookup nama produk; aplikasi tidak punya akun/server sendiri dan tidak mengirim data order ke mana pun selain query SKU ke API lookup.

---

## 3. Modul Recek EDP

Alias header file EDP yang dikenali (dinormalkan: huruf kecil, spasi & simbol diabaikan):

| Kolom | Alias |
| :--- | :--- |
| `no_urut` | `no`, `no.`, `urut`, `baris`, `#`, `number` |
| `sku_id` | `id`, `kode`, `sku`, `barcode`, `item id`, `kode barang`, `plu`, `id barang`, `part number` |
| `nama_produk` | `nama`, `nama produk`, `nama barang`, `deskripsi`, `item`, `produk`, `description` |
| `target_qty` | `qty`, `jumlah`, `jml`, `target`, `total`, `pcs`, `quantity` |

Aturan normalisasi saat import:

- **SKU selalu teks** — `0012345` tetap `0012345`; `12345.0` dari Excel menjadi `12345`; `9.1234E7` menjadi `91234000`; awalan `'` dari Excel dibuang.
- **QTY** diambil angkanya, dibulatkan ke bilangan bulat terdekat; nilai **negatif dibaca positif** (mis. `-1` → `1`, `-24 pcs` → `24`). Nilai `0` atau bukan angka dianggap tidak valid.
- Baris tanpa SKU, baris `TOTAL` / `SUBTOTAL` / `GRAND TOTAL` / `JUMLAH`, dan baris kosong dilewati.
- Jika kolom `NO` tidak dipetakan (atau nilainya ≤ 0), nomor urut dibuat otomatis 1..N sesuai urutan baris data.
- Jika satu SKU muncul di lebih dari satu baris, scan diarahkan ke baris pertama yang belum `PAS`; jika semua sudah `PAS`, ke baris pertama (status menjadi `LEBIH`).

File `.docx` dibaca dari tabel pertama pada `word/document.xml` (tanpa library berat). File `.xlsx` dibaca streaming per sel (shared strings, inline string, angka, formula cached value).

**Scanner & umpan balik**

- CameraX `Preview` + `ImageAnalysis` (target 1920×1080, `KEEP_ONLY_LATEST`) + ML Kit `barcode-scanning` bundled (Code 128/39/93, EAN-13/8, UPC-A/E, ITF, Codabar — barcode 2D/QR tidak dibaca).
- Kelas `BarcodeDebouncer`:
  - **Satu frame = maksimal satu scan**; barcode yang sama tidak dihitung lagi selama masih terlihat di kamera (harus hilang ± 0,6 dtk + debounce 800/1200/2000 ms).
  - Label dengan beberapa barcode (ISBN + ID): dipilih yang **bukan ISBN** (`978…`/`979…`), barcode lain di frame itu dikunci sampai hilang dari kamera — ditambah **cooldown 700 ms** setelah tiap scan. Diuji di `BarcodeDebouncerTest` (8 kasus).
  - Modul Transfer Order: barcode hasil kamera divalidasi (`SkuNormalizer.isPlausibleScan`) — kode acak/potongan seperti `D1`, atau ISBN-13 polos tanpa sufiks toko, ditolak dengan bunyi error + toast *"Barcode bukan ID produk"*. Lookup nama juga hanya menerima hasil yang ITEMID/BARCODE-nya persis sama dengan SKU.
- **Suara:** `ToneGenerator` volume 100 dengan nada lebih panjang; **voice-over TTS Bahasa Indonesia** (bila suara scanner menyala): Recek EDP → *"Kurang X pcs, pas Y pcs, lebih Z pcs"* (kurang = sisa pcs item yang belum pas, pas = pcs item tepat target, lebih = pcs kelebihan), Transfer Order → *"Total X pcs"* (total qty SKU yang di-scan).
- Tap layar kamera → `FocusMeteringAction` AF+AE di titik sentuh; senter; jeda/lanjutkan; layar tetap menyala.
- `ToneGenerator` (volume 100) + `VibrationEffect` dengan pola berbeda untuk KURANG, PAS, LEBIH, dan TIDAK DI LIST.
- Setiap scan = satu transaksi atomik Room (update `transfer_items.scanned_qty` + insert `scan_logs`).

| Status | Kondisi | Warna | Audio & getar |
| :--- | :--- | :--- | :--- |
| `BELUM` | `scanned == 0` | Abu-abu `#64748B` | — |
| `KURANG` | `0 < scanned < target` | Amber `#D97706` | 1× beep pendek + getar ringan |
| `PAS` | `scanned == target` | Hijau `#16A34A` | 1× beep nada tinggi + getar halus |
| `LEBIH` | `scanned > target` | Merah `#DC2626` | 2× beep cepat + getar ganda |
| `TIDAK_DI_LIST` | SKU tidak ada di order | Ungu `#7E22CE` | 1× nada error rendah + getar panjang |

Alur: **Import File EDP** → koreksi pemetaan → **Simpan & Mulai Scan** → scan/input → **Rekap →** (catatan, ceklis kertas, bagikan ringkasan, tandai selesai). Kertas *continuous form* tetap dokumen resmi yang diceklis manual.

---

## 4. Modul Transfer Order

### Alur pengguna

1. **Layar awal → Transfer Order** → daftar sesi (Aktif / Selesai) + riwayat sesi lama.
2. **Buat Sesi Baru** → judul opsional (default `Transfer Order <tanggal>, <jam>`) + toggle **Tambahkan Nama Produk Otomatis** (default ON) → **Mulai Scan**.
3. **Layar Scan**: kamera continuous scan, quick +1, `Undo`, `Input Qty / Dus` (untuk SKU terakhir atau input SKU manual), `Riwayat`, `Rekap →`. Toggle lookup juga tersedia di panel atas layar.
4. **Layar Rekap**: auto-pivot per SKU (urut SKU), statistik SKU unik / total pcs / transaksi / belum bernama, ketuk baris untuk mengisi atau mengubah nama produk, `Bagikan Teks`, `Export`, dan tombol bendera untuk **Tandai Selesai** / **Buka Kembali**.
5. **Export**: pilih format → `Simpan ke File` (SAF `ACTION_CREATE_DOCUMENT`) atau `Bagikan` (share sheet via `FileProvider`, berkas di `cacheDir/exports/`).

### Auto-pivot

```sql
SELECT
  sku_id,
  COALESCE(MAX(NULLIF(TRIM(nama_produk), '')), '-') AS nama_produk,
  SUM(qty) AS total_qty,
  COUNT(*) AS jumlah_transaksi
FROM outbound_logs
WHERE session_id = :sessionId
GROUP BY sku_id
ORDER BY sku_id ASC
```

`sku_id` dinormalisasi dengan `SkuNormalizer`: trim, buang awalan apostrof Excel, buang akhiran `.0` (mis. `12345.0` → `12345`); nol di depan tetap dipertahankan.

### Lookup nama produk otomatis

- **Saat SKU masuk** (scan atau input manual): cek `product_cache` dulu.
  - cache ada → log memakai nama cache, status `CACHED`, tidak ada panggilan API.
  - cache belum ada → log memakai nama dari log sebelumnya / riwayat *Recek EDP* (jika ada) dengan status `FALLBACK`, lalu SKU masuk antrean lookup **async** (scan tidak pernah menunggu).
- **Antrean** (`OutboundScanViewModel`): dedupe per SKU per sesi, satu worker berurutan, jeda 250 ms antar request agar tidak membanjiri server. Saat layar Scan dibuka lagi, SKU yang masih `FALLBACK`/`OFF` tanpa nama otomatis di-lookup ulang.
- **Sukses** → nama disimpan ke `product_cache` (`source = "API"`) dan semua log `FALLBACK`/`OFF` untuk SKU itu di sesi diperbarui → status `API_OK`.
- **Gagal** (timeout/IOException/HTTP 5xx) → banner non-blocking *"Lookup otomatis nonaktif sementara (pakai cache/manual)"* + tombol **Coba lagi**; antrean berhenti sementara 20 detik. **401/403** → banner sama, jeda 60 detik. Scan & export tetap jalan.
- **404 / tidak ketemu** → SKU tidak di-cache; tetap `FALLBACK`, nama bisa diisi manual di Rekap.
- **Toggle OFF** → log baru berstatus `OFF` (nama hanya dari cache/riwayat), tidak ada panggilan API. Menyalakan toggle lagi otomatis me-retry SKU yang belum bernama.
- **Tanpa login & captcha di aplikasi** — tidak ada username, password, atau captcha yang disimpan di APK. Store Number, Entity, dan Endpoint API dapat diubah di **Pengaturan → Lookup Produk** (default mengikuti konfigurasi toko).
- Parser memilih hasil yang `ITEMID`/`BARCODE`-nya persis sama dengan SKU yang di-scan; bila hanya ada satu hasil, hasil itu dipakai; bila ambigu (banyak hasil tanpa yang persis sama) dianggap tidak ketemu (tidak menebak nama). Nama diambil dari `DESCRIPTION`, fallback ke `NAME`.

| `lookup_status` | Arti |
| :--- | :--- |
| `CACHED` | Nama dari `product_cache` (tanpa request API) |
| `API_OK` | Nama hasil lookup API (atau sudah diperbarui dari API) |
| `FALLBACK` | Belum ada nama API; memakai nama riwayat/log lain atau menunggu antrean / isi manual |
| `OFF` | Toggle nama otomatis dimatikan untuk sesi ini |

### Export 4 format

Semua penulis ditulis native (OOXML/PDF minimal, tanpa library tambahan) dan diuji dengan pembaca standar (openpyxl, python-docx, python-pptx, pypdf):

| Format | Isi | Catatan |
| :--- | :--- | :--- |
| `.xlsx` | Hanya sheet `Rekap` (NO, SKU ID, NAMA PRODUK, TOTAL QTY) — sheet `Log Detail` dihapus (1.3.0) | Header beku (`freeze pane`), qty bertipe numerik; tanpa kolom jumlah transaksi |
| `.docx` | Judul + tabel Rekap per SKU + halaman **Log Detail** | Header tabel diulang di halaman berikutnya (`tblHeader`) |
| `.pptx` | 1 slide judul + slide tabel Rekap | Maks. 13 baris data per slide, nomor `Halaman X / Y` |
| `.pdf` | Rekap per SKU + Log Detail (A4) | Header tabel berulang tiap halaman, footer `Halaman X / Y`, teks ASCII aman |

Nama file diisi di sheet **Export** (kolom **Nama File**, default = nama sesi dan bisa diedit) lalu dipakai untuk **Simpan ke File** maupun **Bagikan** — jadi file yang dibagikan namanya sama dengan yang diketik, mis. `Transfer Order 25 Des 2026, 10.00.xlsx`. Karakter tidak sah (`/ \ : * ? " < > |`) dibersihkan otomatis. Kolom `MODE` = `SCAN` / `MANUAL` / `MULTIPLIER` (detail dus mis. `4x5`).

### Skema Room (v2) & migrasi

Tabel baru — terpisah dari tabel Recek EDP:

- `outbound_sessions`: `id`, `judul`, `auto_lookup_enabled` (Boolean), `tanggal_buat`, `status` (`AKTIF`/`SELESAI`).
- `outbound_logs`: `id`, `session_id` (FK CASCADE), `sku_id` (indexed), `nama_produk` (nullable), `lookup_status`, `qty`, `input_mode`, `multiplier_detail`, `timestamp`; index `(session_id)` dan `(sku_id)`.
- `product_cache`: `sku_id` (PK), `nama_produk`, `source` (`API`/`IMPORT`/`TRANSFER`), `updated_at`.

`AppDatabase` naik ke versi 2 dengan `MIGRATION_1_2` (CREATE TABLE/INDEX untuk 3 tabel di atas). Data `sessions`, `transfer_items`, `scan_logs` tidak disentuh; diuji di `MigrationTest`.

---

## 5. Data & privasi

- **Lokal sepenuhnya** untuk data transaksi: database Room (`soa_scanner.db`) di penyimpanan internal aplikasi; `allowBackup="false"`.
- Tabel Recek: `sessions`, `transfer_items`, `scan_logs`. Tabel Transfer Order: lihat bagian 4.
- Tidak ada login, akun, atau telemetri buatan aplikasi. Satu-satunya panggilan jaringan adalah lookup nama produk: mengirim `StoreNumber`, `Entity`, dan SKU yang di-scan ke endpoint API yang dikonfigurasi di Pengaturan (dapat dimatikan lewat toggle atau dengan mengganti endpoint).
- **Pengaturan → Hapus semua data order** membersihkan kedua modul sekaligus (order Recek, sesi/log Transfer Order, dan `product_cache`) dengan konfirmasi 2 langkah. **Reset order aktif** hanya untuk order Recek EDP.

---

## 6. Struktur proyek

```text
.
├── android/                        Proyek Android (Kotlin + Jetpack Compose)
│   ├── app/build.gradle.kts
│   └── app/src/
│       ├── main/java/com/agentsdeck/soascanner/
│       │   ├── data/               Room: entities, DAO, database (v2 + MIGRATION_1_2),
│       │   │                       TransferRepository (Recek), OutboundRepository (Transfer Order),
│       │   │                       SettingsRepository (termasuk konfigurasi lookup)
│       │   ├── importer/           Parser EDP (.xlsx/.csv/.docx) + analisis & pemetaan kolom
│       │   ├── lookup/             ProductLookupClient + ProductSearchParser (API nama produk)
│       │   ├── export/             XlsxExport, DocxExport, PptxExport, PdfExport, ExportWriter
│       │   ├── model/              ItemStatus
│       │   ├── ui/                 start/, home/, importflow/, scan/, rekap/, outbound/, settings/, components/, theme/
│       │   ├── util/               Formats, SummaryBuilder, OutboundSummaryText, SkuNormalizer
│       │   ├── MainActivity.kt
│       │   └── SoaApp.kt           Application + container manual (DB, repo, settings, lookup client)
│       ├── main/res/               Ikon vektor, font Inter, logo & launcher icon, xml/file_paths.xml
│       └── test/                   61 tes JVM (JUnit, Robolectric, smoke test Compose)
├── prototype/                      Prototipe web (generator Python → satu file HTML)
├── docs/
│   ├── PRD-SOA-Scanner-Android-v3.md
│   ├── PRD-SOA-Scanner-Fitur-Pendataan-EDP-Final.md
│   └── screenshots/
├── CHANGELOG.md
└── LICENSE
```

Arsitektur: MVVM + Repository, StateFlow untuk reaktivitas UI. Satu module `app`, tanpa framework DI (container manual di `SoaApp`). Versi toolchain: Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9, Compose BOM 2024.12.01, Room 2.6.1, CameraX 1.4.1, ML Kit barcode-scanning 17.3.0, KSP 2.0.21-1.0.28.

---

## 7. Build sendiri

Prasyarat: **JDK 17**, **Android SDK** platform 35 + build-tools 35.0.0 (`ANDROID_HOME` / `ANDROID_SDK_ROOT` mengarah ke SDK), Gradle wrapper 8.9 (otomatis diunduh `./gradlew`).

```bash
cd android

# uji
./gradlew testDebugUnitTest

# build APK release
./gradlew assembleRelease
# hasil: app/build/outputs/apk/release/app-release.apk
```

**Penandatanganan.** Repo ini tidak menyertakan keystore. Tanpa `keystore.properties`, build release otomatis memakai debug key (cukup untuk uji lokal). Untuk APK rilis yang ditandatangani kunci sendiri:

```bash
cd android
mkdir -p keystore
keytool -genkeypair -v -keystore keystore/soa-scanner.jks \
  -alias soascanner -keyalg RSA -keysize 2048 -validity 10000

cat > keystore.properties <<'EOF'
storeFile=keystore/soa-scanner.jks
storePassword=GANTI_SANDI
keyAlias=soascanner
keyPassword=GANTI_SANDI
EOF
```

`keystore/` dan `keystore.properties` sudah masuk `.gitignore` — jangan pernah di-commit. Naikkan `versionCode` dan `versionName` di `android/app/build.gradle.kts` untuk rilis berikutnya; pasang update dengan keystore yang sama agar data lama tetap terbaca.

---

## 8. Uji otomatis

61 tes JVM lulus tanpa perangkat/emulator:

| Berkas | Tes | Cakupan |
| :--- | :---: | :--- |
| `importer/EdpParserTest` | 12 | CSV/XLSX/DOCX, deteksi header, alias kolom, SKU nol depan, QTY negatif → positif, footer & baris kosong, pratinjau |
| `data/TransferRepositoryTest` | 7 | Recek: quick +1, duplikat SKU, mode dus + undo + hapus log, catatan/ceklis/rename/selesai/reset/hapus semua, hapus satu order (item & log ikut), ringkasan pcs kurang/pas/lebih untuk voice-over |
| `ui/scan/BarcodeDebouncerTest` | 8 | Scan pertama (jam kecil), barcode ditahan tidak dihitung ulang, dua barcode satu frame → pilih non-ISBN & hanya 1 scan, barcode lain terkunci sampai hilang, cooldown 700 ms, muncul lagi setelah hilang, debounce 800 ms dihormati, `clear()` |
| `util/SummaryBuilderTest` | 1 | Format ringkasan selisih Recek |
| `util/SkuNormalizerTest` | 5 | Trim, nol depan, akhiran `.0`, apostrof Excel, SKU non-numerik, qty negatif, validasi barcode scan (tolak kode acak & ISBN polos) |
| `util/OutboundTextTest` | 1 | Ringkasan teks Transfer Order |
| `lookup/ProductLookupTest` | 8 | Parser respons API (exact match item ID/barcode, hasil tunggal, ambigu, 404/401/403/5xx, JSON rusak), payload & URL client via transport stub |
| `data/OutboundRepositoryTest` | 9 | Auto-pivot (SUM + count, urut SKU), cache → CACHED, fallback riwayat Recek, `applyLookup` → API_OK + cache, toggle OFF/ON, manual/mode dus/undo/hapus log, edit nama, selesai, deleteAll, hapus sesi & hapus semua sesi (cache tetap), total qty per SKU untuk voice-over |
| `data/MigrationTest` | 1 | Migrasi Room 1 → 2: data Recek lama utuh, tabel Transfer Order baru bisa dipakai |
| `export/OutboundExportTest` | 6 | XLSX (hanya sheet Rekap, 4 kolom, tanpa Log Detail), DOCX (2 tabel, rekap 4 kolom), PPTX (paginasi + jumlah slide, 4 kolom), PDF (3 halaman, header berulang, nomor halaman), kolom JUMLAH TRANSAKSI sudah dihapus, nama file = nama sesi (bisa diedit, disanitasi) untuk Simpan & Bagikan |
| `AppSmokeTest` | 2 | Splash → layar awal → Recek → Import; layar awal → Transfer Order → buat sesi → scan → Rekap kosong |
| `ResourcesSmokeTest` | 1 | Semua drawable vektor & font Inter bisa dimuat |

```bash
cd android && ./gradlew testDebugUnitTest
```

Test memakai Robolectric (`@GraphicsMode(NATIVE)`) untuk Room, Compose UI, dan migrasi; test export menghasilkan berkas contoh di `app/build/tmp/outbound-export-samples/` yang sudah divalidasi dengan openpyxl, python-docx, python-pptx, dan pypdf. Yang belum bisa diuji otomatis (perlu perangkat): kamera nyata, pemilih dokumen SAF, dan share sheet (`FileProvider`).

---

## 9. Prototipe web

Folder `prototype/` berisi board HTML 9 layar desain Recek EDP yang dipakai sebelum aplikasi Android dibangun:

```bash
python3 prototype/build.py
# menulis prototype/prototype.html — buka di browser
# tambahkan ?shot=01 … ?shot=09 untuk menampilkan satu layar saja
```

Sumber: `build.py` (generator), `base.css`, `fonts/Inter.woff2`, `gramedia-wordmark.svg`. `prototype.html` sudah ikut di-commit agar bisa langsung dibuka.

---

## 10. Riwayat versi

Lihat [`CHANGELOG.md`](CHANGELOG.md). Ringkasnya:

- **1.3.0** — perbaikan scanner & UX Transfer Order/Recek EDP: satu frame maksimal satu scan (label dengan barcode ISBN + ID hanya men-scan barcode ID, barcode lain dikunci + cooldown 700 ms), validasi barcode acak (tolak `D1`/ISBN polos/kode non-ID) dan lookup hanya nama yang cocok persis; suara scanner lebih kencang (volume 100, nada lebih panjang) + voice-over TTS (*"Total X pcs"* di Transfer Order, *"Kurang X pcs, pas Y pcs, lebih Z pcs"* di Recek EDP); kolom pencarian di Rekap & Riwayat Transfer Order; angka di layar diringkas jadi total pcs; label cache/API di hasil scan dihapus; sheet Log Detail di export Excel dihapus; animasi buka aplikasi diperhalus (fade+scale).
- **1.2.1** — nama file export bisa diedit di sheet Export (default = nama sesi) dan dipakai sama untuk **Simpan ke File** maupun **Bagikan** — file yang dibagikan tidak lagi bernama `rekap_..._<stempel waktu>`.
- **1.2.0** — nama modul **Recek Transfer Order → Recek EDP** (singkat, tidak mirip dengan Transfer Order); tiap project/sesi bisa dihapus (ikon hapus + konfirmasi) plus hapus semua per modul, di Recek EDP maupun Transfer Order; teks-teks penjelasan dihapus/dipersingkat (layar awal, header, pengaturan, dialog, layar scan) sehingga tampilan lebih bersih.
- **1.1.2** — export `.xlsx`/`.docx`/`.pptx`/`.pdf` tidak lagi memuat kolom **JUMLAH TRANSAKSI** (rekap cukup NO, SKU ID, NAMA PRODUK, TOTAL QTY); kolom NAMA PRODUK dilebarkan. Scanner: barcode yang sama tidak dihitung ulang selama masih terlihat di kamera — harus hilang ± 0,6 dtk dulu (plus debounce 800/1200/2000 ms) sehingga satu barang tidak ter-scan 3–4×.
- **1.1.1** — ganti nama modul: **Recek Mutasi → Recek Transfer Order**, **Pendataan Kirim EDP → Transfer Order**; judul sesi default, ringkasan teks, dan judul export ikut menjadi `TRANSFER ORDER` / `REKAP TRANSFER ORDER`. Tidak ada perubahan alur/data.
- **1.1.0** — modul baru **Transfer Order**: layar awal pilih modul, Room v2 (migrasi 1 → 2), scan + auto-pivot per SKU, lookup nama produk otomatis via API SOA Mobile (cache lokal, antrean async, fallback aman, banner saat gagal), edit nama manual, export `.xlsx`/`.docx`/`.pptx`/`.pdf` via simpan/bagikan, pengaturan lookup.
- **1.0.2** — QTY EDP negatif (`-1`) dibaca positif → baris ikut terimpor, tombol `Simpan & Mulai Scan` aktif.
- **1.0.1** — perbaikan debounce scanner (scan pertama tidak lagi ditolak), tap-to-focus, analisis 1920×1080, format barcode eksplisit.
- **1.0.0** — rilis pertama (Recek EDP).

---

## 11. Lisensi & kredit

- Kode: [MIT License](LICENSE) © 2026 Deny Indra Saputra.
- Identitas visual **Gramedia** (logo pada header, splash, ikon) adalah milik pemiliknya; di repo ini dipakai sebagai placeholder yang bisa ditimpa di `android/app/src/main/res/drawable/logo_gramedia.xml` dan `ic_launcher_foreground.xml`.
- Font **Inter** (SIL Open Font License) untuk aplikasi; **Plus Jakarta Sans** (SIL OFL) untuk prototipe web.
- Library: AndroidX Jetpack Compose, Room, CameraX, Navigation, Google ML Kit Barcode Scanning, FastExcel Reader. Penulis XLSX/DOCX/PPTX/PDF dibuat sendiri (tanpa library pihak ketiga).
