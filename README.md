# SOA Scanner

**Aplikasi Android offline untuk operator packing** — scan barcode barang transfer order dari file EDP (`.xlsx`, `.csv`, `.docx`), cocokkan jumlahnya dengan kertas *continuous form*, lalu ceklis tanpa pindah-pindah baris.

Dipakai di satu HP Android di meja packing. Tanpa login, tanpa server, tanpa internet — semua order, item, dan riwayat scan tersimpan di SQLite lokal (Room).

| Beranda — daftar transfer order | Rekap — ceklis kertas EDP |
| :---: | :---: |
| ![Beranda](docs/screenshots/app-home.png) | ![Rekap](docs/screenshots/app-rekap.png) |

| Layar scan (prototipe) | Input qty / mode dus (prototipe) |
| :---: | :---: |
| ![Scan](docs/screenshots/prototype-scan.png) | ![Input qty](docs/screenshots/prototype-input-qty.png) |

> Dua gambar atas adalah render aplikasi Android asli. Dua gambar bawah berasal dari prototipe web (`prototype/`) karena kamera tidak bisa dirender di test runner. Semua layar prototipe: [`docs/screenshots/prototype-all.png`](docs/screenshots/prototype-all.png).

**Unduh:** [GitHub Releases — latest](https://github.com/dnyndra-sptra/soa-scanner/releases/latest) · `SOAScanner-1.0.2.apk` · ± 31,7 MB · Android 8.0+

---

## Daftar Isi

1. [Fitur](#1-fitur)
2. [Pasang di HP](#2-pasang-di-hp)
3. [Format file EDP & pemetaan kolom](#3-format-file-edp--pemetaan-kolom)
4. [Alur pemakaian](#4-alur-pemakaian)
5. [Mesin scanner & umpan balik](#5-mesin-scanner--umpan-balik)
6. [Rekap, catatan, dan arsip](#6-rekap-catatan-dan-arsip)
7. [Data & privasi](#7-data--privasi)
8. [Struktur proyek](#8-struktur-proyek)
9. [Build sendiri](#9-build-sendiri)
10. [Uji otomatis](#10-uji-otomatis)
11. [Prototipe web](#11-prototipe-web)
12. [Riwayat versi](#12-riwayat-versi)
13. [Lisensi & kredit](#13-lisensi--kredit)

---

## 1. Fitur

**Import file EDP**
- Format `.xlsx`, `.csv`, dan `.docx` (tabel pertama), dipilih lewat pemilih file Android (penyimpanan HP, WhatsApp, Google Drive).
- Deteksi otomatis baris header dan pemetaan kolom: `NO` (opsional), `ID`, `NAMA PRODUK`, `QTY` — case-insensitive, alias Indonesia/Inggris.
- Pratinjau 3–5 baris pertama, dropdown untuk koreksi manual jika deteksi meleset, hitungan "item siap diimpor" sebelum menyimpan.
- Normalisasi wajib: `sku_id` selalu String (nol di depan seperti `0012345` tidak hilang; akhiran `.0` dari sel numerik Excel dibuang; notasi ilmiah diubah ke angka biasa).
- QTY negatif dari EDP (mis. `-1`) otomatis dibaca positif (`1`). Baris kosong, baris tanpa SKU, dan baris footer `TOTAL` dilewati. `no_urut` otomatis 1..N bila kolom `NO` tidak ada.

**Scan cepat & packing**
- Kamera belakang continuous scan memakai CameraX + Google ML Kit Barcode Scanning mode *bundled* — tidak perlu unduh model, jalan offline.
- Format barcode: Code 128, Code 39, Code 93, EAN-13, EAN-8, UPC-A, UPC-E, ITF, Codabar, QR Code.
- **Quick +1**: setiap barcode terbaca menambah `scanned_qty + 1` dan langsung tersimpan (satu transaksi Room: update item + insert log).
- Debounce barcode yang sama: default 1200 ms (opsi 800 / 1200 / 2000 ms di Pengaturan).
- Ketuk layar kamera untuk fokus di titik itu (AF/AE) — berguna untuk tag harga kecil / jarak dekat. Tersedia juga senter, jeda/lanjutkan kamera, dan layar tetap menyala.
- **Cari Manual** (ID atau sebagian nama produk) untuk barcode rusak/tertutup.
- **Input Qty / Mode Dus**: tambah langsung (mis. `+20`) atau perkalian dus (`4 dus × 5 = +20`, tersimpan `multiplier_detail = "4x5"`).
- **Undo sticky** selalu tampil di layar Scan; membatalkan log terakhir dan mengurangi qty item terkait.
- **Riwayat Scan**: terbaru di atas — jam, `#no_urut`, SKU, nama, `+qty` / `+20 (4x5)`, dan tombol hapus per baris.
- SKU yang tidak ada di EDP tercatat sebagai `TIDAK_DI_LIST` (tidak menambah target item lain); SKU duplikat di EDP diarahkan ke baris pertama yang statusnya belum `PAS`.

**Status & umpan balik**

| Status | Kondisi | Warna | Audio & getar |
| :--- | :--- | :--- | :--- |
| `BELUM` | `scanned == 0` | Abu-abu `#64748B` | — |
| `KURANG` | `0 < scanned < target` | Amber `#D97706` | 1× beep pendek + getar ringan |
| `PAS` | `scanned == target` | Hijau `#16A34A` | 1× beep nada tinggi + getar halus |
| `LEBIH` | `scanned > target` | Merah `#DC2626` | 2× beep cepat + getar ganda |
| `TIDAK_DI_LIST` | SKU tidak ada di order | Ungu `#7E22CE` | 1× nada error rendah + getar panjang |

**Rekap & arsip**
- Daftar default urut `no_urut` kertas EDP (`#1`, `#2`, …) supaya operator tidak melompat-lompat saat mencentang kertas fisik.
- Filter cepat: `Semua` · `Belum` · `Kurang` · `Lebih` · `Pas` · `Tidak di List`.
- Catatan singkat per item (maks. 200 karakter) dan checkbox `Sudah diceklis di kertas EDP`.
- **Bagikan Ringkasan Selisih** (teks siap kirim WhatsApp/EDP) dan **Tandai Selesai** dengan dialog konfirmasi 2 langkah + checkbox kertas EDP.
- Order selesai masuk arsip di Beranda dan bisa dibuka kembali kapan pun (`Buka Kembali`).
- Nama order bisa diganti (maks. 40 karakter) tanpa mengubah item, qty, atau log.

**Pengaturan**
- Debounce barcode, bunyi & getar, layar tetap menyala (khusus layar Scan), reset order aktif, dan hapus semua data order (konfirmasi 2 langkah).

---

## 2. Pasang di HP

1. Buka halaman [Releases](https://github.com/dnyndra-sptra/soa-scanner/releases/latest) di HP Android, unduh `SOAScanner-1.0.2.apk`.
2. Buka file APK. Jika diminta, izinkan **Instal aplikasi tidak dikenal** untuk Chrome / File Manager.
3. Buka **SOA Scanner**, izinkan **kamera** saat diminta. Kamera boleh ditolak — Cari Manual dan Input Qty tetap bisa dipakai.
4. Tap **+ Import File EDP**, pilih file `.xlsx` / `.csv` / `.docx`, periksa pemetaan kolom, lalu **Simpan & Mulai Scan**.

Update versi cukup dengan memasang APK baru di atas aplikasi lama (tanda tangan sama, data tetap tersimpan). Butuh **Android 8.0 (API 26)** atau lebih baru.

Izin yang tercantum di APK: `CAMERA` dan `VIBRATE`. Library ML Kit membawa izin `INTERNET` / `ACCESS_NETWORK_STATE` bawaan — aplikasi tidak punya kode jaringan dan tidak mengirim data order.

---

## 3. Format file EDP & pemetaan kolom

Alias header yang dikenali (dinormalkan: huruf kecil, spasi & simbol diabaikan):

| Kolom | Alias |
| :--- | :--- |
| `no_urut` | `no`, `no.`, `urut`, `baris`, `#`, `number` |
| `sku_id` | `id`, `kode`, `sku`, `barcode`, `item id`, `kode barang`, `plu`, `id barang`, `part number` |
| `nama_produk` | `nama`, `nama produk`, `nama barang`, `deskripsi`, `item`, `produk`, `description` |
| `target_qty` | `qty`, `jumlah`, `jml`, `target`, `total`, `pcs`, `quantity` |

Aturan normalisasi yang dipakai saat import:

- **SKU selalu teks** — `0012345` tetap `0012345`; `12345.0` dari Excel menjadi `12345`; `9.1234E7` menjadi `91234000`; awalan `'` dari Excel dibuang.
- **QTY** diambil angkanya, dibulatkan ke bilangan bulat terdekat; nilai **negatif dibaca positif** (mis. `-1` → `1`, `-24 pcs` → `24`). Nilai `0` atau bukan angka dianggap tidak valid.
- Baris tanpa SKU, baris `TOTAL` / `SUBTOTAL` / `GRAND TOTAL` / `JUMLAH`, dan baris kosong dilewati.
- Jika kolom `NO` tidak dipetakan (atau nilainya ≤ 0), nomor urut dibuat otomatis 1..N sesuai urutan baris data.
- Jika satu SKU muncul di lebih dari satu baris, scan diarahkan ke baris pertama yang belum `PAS`; jika semua sudah `PAS`, ke baris pertama (status menjadi `LEBIH`).

File `.docx` dibaca dari tabel pertama pada `word/document.xml` (tanpa library berat). File `.xlsx` dibaca streaming per sel (shared strings, inline string, angka, dan formula cached value).

---

## 4. Alur pemakaian

1. **Beranda** → `+ Import File EDP` → pilih file → cek pemetaan & pratinjau → `Simpan & Mulai Scan`.
2. **Layar Scan** → arahkan kamera ke barcode. Setiap scan langsung menambah qty dan tersimpan.
3. Butuh koreksi? Tap kartu item terakhir (atau `Cari Manual`) → `Input Qty / Dus` → simpan. Salah scan? `Undo` atau hapus baris tertentu di `Riwayat`.
4. **Rekap →** untuk melihat semua item urut kertas EDP, mengisi catatan, dan mencentang `Sudah diceklis di kertas EDP`.
5. `Bagikan Ringkasan` untuk laporan selisih, atau `Tandai Selesai` → order pindah ke arsip **Selesai** di Beranda.

Kertas *continuous form* dari EDP tetap menjadi dokumen resmi dan diceklis manual setelah semua barang selesai di-scan.

---

## 5. Mesin scanner & umpan balik

- **Preview + analisis**: CameraX `Preview` + `ImageAnalysis` (target 1920×1080, `KEEP_ONLY_LATEST`) + ML Kit `barcode-scanning` bundled 17.3.0.
- **Debounce**: kelas `BarcodeDebouncer` — barcode yang sama dihitung lagi setelah jeda (default 1200 ms); nilai berbeda langsung diproses. Logika ini diuji terpisah di `BarcodeDebouncerTest`.
- **Fokus**: tap di layar kamera memicu `FocusMeteringAction` AF+AE di titik sentuh.
- **Utilitas**: senter, jeda/lanjutkan kamera, cari manual, input qty manual/mode dus, undo, riwayat.
- **Audio & getar**: `ToneGenerator` + `VibrationEffect` dengan pola berbeda untuk KURANG, PAS, LEBIH, dan TIDAK DI LIST (bisa dimatikan di Pengaturan).
- **Anti hilang data**: setiap scan = satu transaksi atomik Room (update `transfer_items.scanned_qty` + insert `scan_logs`), tanpa tombol simpan.
- Kamera hanya dirender di perangkat fisik; test otomatis memakai Robolectric sehingga tidak menguji jalur kamera.

---

## 6. Rekap, catatan, dan arsip

- Default urut nomor kertas EDP, filter status di atas daftar, dan header kolom `CEKLIS KERTAS` / `SCAN / TARGET`.
- Setiap baris: checkbox ceklis kertas, nomor urut, nama produk, SKU, `scanned / target`, badge status, dan catatan (jika ada).
- Tab `Tidak di List` menampilkan barcode yang pernah di-scan tapi tidak ada di EDP; baris bisa dihapus (qty tidak menambah target).
- Tap baris untuk membuka **Catatan Item**: catatan (≤ 200 karakter), checkbox ceklis, dan tombol `Input Qty / Dus`.
- **Bagikan Ringkasan** membuat teks ringkasan (nama order, jumlah item PAS/KURANG/LEBIH/BELUM, daftar selisih) dan membuka share sheet Android — siap dikirim ke WhatsApp EDP.
- **Tandai Selesai** menampilkan ringkasan status + peringatan bila masih ada item berselisih/belum di-scan + checkbox `Kertas EDP sudah diceklis manual`; tombol aktif setelah dicentang. Order selesai berstatus `SELESAI` dan bisa dibuka kembali.

---

## 7. Data & privasi

- **Lokal sepenuhnya**: database Room (`soa_scanner.db`) di penyimpanan internal aplikasi; `allowBackup="false"`.
- Tabel: `sessions`, `transfer_items` (FK cascade ke sesi), `scan_logs` (FK cascade ke sesi, `transfer_item_id` nullable untuk `TIDAK_DI_LIST`).
- Tidak ada login, tidak ada akun, tidak ada telemetri buatan aplikasi, dan kode aplikasi tidak membuka koneksi jaringan.
- Data bisa dihapus lewat **Pengaturan → Hapus semua data order** (konfirmasi 2 langkah) atau dengan uninstall aplikasi. **Reset order aktif** mengembalikan semua qty ter-scan ke 0 tanpa menghapus item/target.

---

## 8. Struktur proyek

```text
.
├── android/                        Proyek Android (Kotlin + Jetpack Compose)
│   ├── app/build.gradle.kts
│   └── app/src/
│       ├── main/java/com/agentsdeck/soascanner/
│       │   ├── data/               Room (entities, DAO, database, repository, settings)
│       │   ├── importer/           Parser EDP (.xlsx/.csv/.docx) + analisis & pemetaan kolom
│       │   ├── model/              ItemStatus (BELUM/KURANG/PAS/LEBIH/TIDAK_DI_LIST)
│       │   ├── ui/                 Home, Import, Scan, Rekap, Pengaturan, komponen, tema
│       │   ├── util/               Format tanggal/angka + SummaryBuilder (Formats.kt)
│       │   ├── MainActivity.kt
│       │   └── SoaApp.kt           Application + container manual (DB, repo, settings)
│       ├── main/res/               Ikon vektor, font Inter, logo & launcher icon
│       └── test/                   23 tes JVM (JUnit, Robolectric, smoke test Compose)
├── prototype/                      Prototipe web (generator Python → satu file HTML)
├── docs/
│   ├── PRD-SOA-Scanner-Android-v3.md
│   └── screenshots/
├── CHANGELOG.md
└── LICENSE
```

Arsitektur: MVVM + Repository, StateFlow untuk reaktivitas UI. Satu module `app`, tanpa framework DI (container manual di `SoaApp`). Versi toolchain: Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9, Compose BOM 2024.12.01, Room 2.6.1, CameraX 1.4.1, ML Kit barcode-scanning 17.3.0, KSP 2.0.21-1.0.28.

---

## 9. Build sendiri

Prasyarat: **JDK 17**, **Android SDK** platform 35 + build-tools 35.0.0 (`ANDROID_HOME` / `ANDROID_SDK_ROOT` mengarah ke SDK), dan Gradle wrapper 8.9 (otomatis diunduh `./gradlew`).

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

## 10. Uji otomatis

23 tes JVM lulus tanpa perangkat/emulator:

| Berkas | Tes | Cakupan |
| :--- | :---: | :--- |
| `importer/EdpParserTest` | 12 | CSV/XLSX/DOCX, deteksi header, alias kolom, SKU nol depan, QTY negatif → positif, footer & baris kosong, pratinjau |
| `data/TransferRepositoryTest` | 5 | Quick +1, duplikat SKU, mode dus + undo + hapus log, catatan/ceklis/rename/selesai/reset/hapus semua, nama order dari nama file |
| `ui/scan/BarcodeDebouncerTest` | 3 | Scan pertama, jendela debounce, barcode berbeda, debounce dapat diubah |
| `util/SummaryBuilderTest` | 1 | Format ringkasan selisih |
| `AppSmokeTest` | 1 | Splash → Beranda → Import (Robolectric + Compose UI test) |
| `ResourcesSmokeTest` | 1 | Semua drawable vektor & font inter bisa dimuat |

```bash
cd android && ./gradlew testDebugUnitTest
```

Test Room memakai database in-memory; test UI memakai Robolectric (`@GraphicsMode(NATIVE)`) sehingga alur nyata (ViewModel + Room Flow + navigasi) ikut teruji tanpa KVM.

---

## 11. Prototipe web

Folder `prototype/` berisi board HTML 9 layar yang dipakai untuk menyetujui desain sebelum aplikasi Android dibangun:

```bash
python3 prototype/build.py
# menulis prototype/prototype.html — buka di browser
# tambahkan ?shot=01 … ?shot=09 untuk menampilkan satu layar saja
```

Sumber: `build.py` (generator), `base.css`, `fonts/Inter.woff2`, `gramedia-wordmark.svg`. `prototype.html` sudah ikut di-commit agar bisa langsung dibuka.

---

## 12. Riwayat versi

Lihat [`CHANGELOG.md`](CHANGELOG.md). Ringkasnya:

- **1.0.2** — QTY EDP negatif (`-1`) dibaca positif → baris ikut terimpor, tombol `Simpan & Mulai Scan` aktif.
- **1.0.1** — perbaikan debounce scanner (scan pertama tidak lagi ditolak), tap-to-focus, analisis 1920×1080, format barcode eksplisit.
- **1.0.0** — rilis pertama.

---

## 13. Lisensi & kredit

- Kode: [MIT License](LICENSE) © 2026 Deny Indra Saputra.
- Identitas visual **Gramedia** (logo pada header, splash, ikon) adalah milik pemiliknya; di repo ini dipakai sebagai placeholder yang bisa ditimpa di `android/app/src/main/res/drawable/logo_gramedia.xml` dan `ic_launcher_foreground.xml`.
- Font **Inter** (SIL Open Font License) untuk aplikasi; **Plus Jakarta Sans** (SIL OFL) untuk prototipe web.
- Library: AndroidX Jetpack Compose, Room, CameraX, Navigation, Google ML Kit Barcode Scanning, FastExcel Reader.
