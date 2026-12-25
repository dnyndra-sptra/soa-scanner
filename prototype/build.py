#!/usr/bin/env python3
"""Builds the SOA Scanner HTML prototype board."""
import re, pathlib

ROOT = pathlib.Path(__file__).resolve().parent
LOGO = re.search(r'<g.*</g>', (ROOT / 'gramedia-wordmark.svg').read_text(), re.S).group(0)
CSS = (ROOT / 'base.css').read_text()

ICONS = {
    'back': '<path d="M19 12H5"/><path d="M12 19l-7-7 7-7"/>',
    'chev': '<path d="M6 9.5l6 6 6-6"/>',
    'kebab': '<circle cx="12" cy="5" r="1.5"/><circle cx="12" cy="12" r="1.5"/><circle cx="12" cy="19" r="1.5"/>',
    'plus': '<path d="M12 5v14M5 12h14"/>',
    'minus': '<path d="M5 12h14"/>',
    'x': '<path d="M18 6L6 18M6 6l12 12"/>',
    'undo': '<path d="M9 14L4.5 9.5 9 5"/><path d="M4.5 9.5H14a5.5 5.5 0 0 1 0 11h-3.5"/>',
    'search': '<circle cx="11" cy="11" r="6.6"/><path d="M20.2 20.2l-4.4-4.4"/>',
    'history': '<path d="M3.2 12a8.8 8.8 0 1 0 2.9-6.5"/><path d="M3 4.5v4.8h4.8"/><path d="M12 7.6V12l3 1.9"/>',
    'pause': '<rect x="7" y="5" width="3.4" height="14" rx="1"/><rect x="13.6" y="5" width="3.4" height="14" rx="1"/>',
    'trash': '<path d="M4 7h16"/><path d="M9.2 7V4.6h5.6V7"/><path d="M6.6 7l.9 12.4h9l.9-12.4"/><path d="M10.1 11v5.2M13.9 11v5.2"/>',
    'sliders': '<path d="M4 7h9M17.5 7H20M4 12h3.5M11.5 12H20M4 17h9M17.5 17H20"/><circle cx="15" cy="7" r="2.1"/><circle cx="9" cy="12" r="2.1"/><circle cx="15" cy="17" r="2.1"/>',
    'share': '<path d="M12 15.5V3.5"/><path d="M8 7.5l4-4 4 4"/><path d="M5 12.5v6a1.6 1.6 0 0 0 1.6 1.6h10.8A1.6 1.6 0 0 0 19 18.5v-6"/>',
    'scan': '<path d="M4 8.5V6.3A2.3 2.3 0 0 1 6.3 4h2.2"/><path d="M15.5 4h2.2A2.3 2.3 0 0 1 20 6.3v2.2"/><path d="M20 15.5v2.2a2.3 2.3 0 0 1-2.3 2.3h-2.2"/><path d="M8.5 20H6.3A2.3 2.3 0 0 1 4 17.7v-2.2"/><path d="M4.8 12h14.4"/>',
    'check': '<path d="M4.5 12.6l5 5L19.5 7"/>',
    'pencil': '<path d="M4 20l1.1-4.1L16.3 4.7a2.05 2.05 0 0 1 2.9 2.9L8 18.8 4 20z"/><path d="M14.6 6.4l3 3"/>',
    'arrow': '<path d="M4.5 12h15"/><path d="M13.5 6l6 6-6 6"/>',
    'file': '<path d="M14 3H7.2A2.2 2.2 0 0 0 5 5.2v13.6A2.2 2.2 0 0 0 7.2 21h9.6a2.2 2.2 0 0 0 2.2-2.2V8l-5-5z"/><path d="M14 3v5h5"/>',
    'bolt': '<path d="M13.2 2.6L5.1 13.4h5.6l-1 8 8.2-11h-5.7l1-7.8z"/>',
    'flag': '<path d="M5.5 21V4"/><path d="M5.5 4.5h11l-2.6 4 2.6 4h-11"/>',
    'info': '<circle cx="12" cy="12" r="8.6"/><path d="M12 11v5.5"/><circle cx="12" cy="7.8" r=".6" fill="currentColor"/>',
}


def ic(name, cls='', mode='stroke'):
    if mode == 'fill':
        attrs = 'fill="currentColor" stroke="none"'
    else:
        attrs = 'fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"'
    return f'<svg class="ic {cls}" viewBox="0 0 24 24" {attrs}>{ICONS[name]}</svg>'


def flash_off():
    return ('<svg class="ic" viewBox="0 0 24 24"><path d="M13.2 2.8L5.4 13.3h5.4l-.9 7.7 8-10.6h-5.6l.9-7.6z" fill="currentColor"/>'
            '<path d="M4.2 4.2l15.6 15.6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>')


def statusbar(ondark=False):
    cls = 'statusbar ondark' if ondark else 'statusbar'
    return f'''<div class="{cls}"><span class="sbclock">08:47</span>
<div class="sbic">
<svg viewBox="0 0 15 11"><rect x="0" y="7.4" width="2.6" height="3.6" rx=".7" fill="currentColor"/><rect x="4" y="5.2" width="2.6" height="5.8" rx=".7" fill="currentColor"/><rect x="8" y="2.8" width="2.6" height="8.2" rx=".7" fill="currentColor"/><rect x="12" y="0" width="2.6" height="11" rx=".7" fill="currentColor"/></svg>
<svg viewBox="0 0 16 11"><path d="M1.2 3.6C3.1 1.9 5.4 1 8 1s4.9.9 6.8 2.6" fill="none" stroke="currentColor" stroke-width="1.55" stroke-linecap="round"/><path d="M3.5 6.1C4.7 5 6.2 4.4 8 4.4s3.3.6 4.5 1.7" fill="none" stroke="currentColor" stroke-width="1.55" stroke-linecap="round"/><circle cx="8" cy="9" r="1.3" fill="currentColor"/></svg>
<svg viewBox="0 0 23 11"><rect x=".6" y=".6" width="18.8" height="9.8" rx="2.6" fill="none" stroke="currentColor" stroke-width="1.1" opacity=".45"/><rect x="2.1" y="2.1" width="13.6" height="6.8" rx="1.2" fill="currentColor"/><path d="M21 3.6c1.2.5 1.2 3.3 0 3.8V3.6z" fill="currentColor" opacity=".45"/></svg>
</div></div>'''


# ------------------------------------------------------------------ 01 home
def screen_home(extra=''):
    return f'''
<div class="screen">
  <div class="chrome">
    {statusbar()}
    <div class="bar homebar">
      <svg class="hlogo" viewBox="0 0 264.6 45.46" fill="currentColor"><use href="#glogo"/></svg>
      <span class="vsep"></span>
      <span class="hname">SOA Scanner</span>
      <div class="iconbtn">{ic('sliders')}</div>
    </div>
  </div>
  <div class="homebody">
    <div class="krow"><span class="klabel">TRANSFER ORDER</span><span class="kcount">5 order · 2 aktif</span></div>
    <div class="slabel"><i class="dot"></i>AKTIF <b>· 2</b></div>
    <div class="ses">
      <div class="ses-top"><span class="ses-name">Transfer Order 0247</span><span class="pill aktif">AKTIF</span><span class="ses-edit">{ic('pencil')}</span></div>
      <div class="ses-meta">TO_0247_EDP.xlsx · <b>24 Des 2026, 08:12</b></div>
      <div class="ses-prog"><span class="lab"><b>12</b> / 95 <span class="pas">PAS</span></span><span class="pct">13%</span></div>
      <div class="pbar"><i style="width:12.6%"></i></div>
      <div class="ses-stats"><span><i class="sdot dot-amber"></i><b>8</b> kurang</span><span><i class="sdot dot-red"></i><b>3</b> lebih</span><span><i class="sdot dot-slate"></i><b>72</b> belum</span></div>
    </div>
    <div class="ses">
      <div class="ses-top"><span class="ses-name">Transfer Order 0248</span><span class="pill aktif">AKTIF</span><span class="ses-edit">{ic('pencil')}</span></div>
      <div class="ses-meta">TO_0248_EDP.xlsx · <b>25 Des 2026, 07:55</b></div>
      <div class="ses-prog"><span class="lab"><b>0</b> / 38 <span class="pas">PAS</span></span><span class="pct">0%</span></div>
      <div class="pbar"><i style="width:0%"></i></div>
      <div class="ses-stats"><span><i class="sdot dot-slate"></i><b>38</b> belum</span><span>Belum ada scan</span></div>
    </div>
    <div class="slabel done"><i class="dot"></i>SELESAI <b>· 3</b></div>
    <div class="ses done">
      <div class="ses-top"><span class="ses-name">Transfer Order 0244</span><span class="pill selesai">SELESAI</span><span class="ses-edit">{ic('pencil')}</span></div>
      <div class="ses-meta">TO_0244_EDP.xlsx · 22 Des 2026 · <span class="pas-inline">95/95 PAS</span></div>
    </div>
    <div class="ses done">
      <div class="ses-top"><span class="ses-name">Transfer Order 0241</span><span class="pill selesai">SELESAI</span><span class="ses-edit">{ic('pencil')}</span></div>
      <div class="ses-meta">TO_0241_EDP.xlsx · 19 Des 2026 · <span class="pas-inline">62/62 PAS</span></div>
    </div>
    <div class="ses done">
      <div class="ses-top"><span class="ses-name">Transfer Order 0239</span><span class="pill selesai">SELESAI</span><span class="ses-edit">{ic('pencil')}</span></div>
      <div class="ses-meta">TO_0239_EDP.xlsx · 17 Des 2026 · <span class="pas-inline">48/48 PAS</span></div>
    </div>
    <div class="foothint">Data tersimpan di perangkat · berjalan offline</div>
  </div>
  <div class="dock">
    <div class="btn">{ic('plus')}Import File EDP</div>
    <div class="navbar"><span></span></div>
  </div>{extra}
</div>'''


# ------------------------------------------------------------------ 02 import
def screen_import():
    mapping = [('NO', 'A', 'NO'), ('ID', 'B', 'KODE BARANG'), ('NAMA PRODUK', 'C', 'NAMA PRODUK'), ('QTY', 'D', 'QTY')]
    maprows = ''.join(
        f'<div class="maprow"><span class="maplab">{lab}</span><div class="mapctl"><span class="colchip">{col}</span><span class="mapval">{val}</span>{ic("chev")}</div></div>'
        for lab, col, val in mapping)
    preview = [('1', '0012345', 'PAPER ONE FC 75 GR A4', '20'),
               ('2', '0012388', 'PAPER ONE FC 80 GR A4', '10'),
               ('3', '0045210', 'BUKU TULIS SIDU 38 LBR', '24'),
               ('4', '0045211', 'BUKU TULIS SIDU 58 LBR', '24'),
               ('5', '0078402', 'PULPEN STANDARD AE7', '12')]
    prow = ''.join(
        f'<div class="trow"><span class="tc c-no">{n}</span><span class="tc c-id">{sid}</span><span class="tc c-nama">{nm}</span><span class="tc c-qty">{q}</span></div>'
        for n, sid, nm, q in preview)
    return f'''
<div class="screen">
  <div class="chrome">
    {statusbar()}
    <div class="bar">
      <div class="iconbtn">{ic('back')}</div>
      <div class="ttlblock"><div class="ttl">Import File EDP</div></div>
    </div>
  </div>
  <div class="impbody">
    <div class="filecard">
      <div class="ficon">{ic('file')}<b>XLSX</b></div>
      <div class="fmeta"><div class="fname">TO_0247_EDP.xlsx</div><div class="fsub">Excel · 18 KB · 95 baris data</div></div>
      <div class="fchange">Ganti</div>
    </div>
    <div class="sec"><h4>PEMETAAN KOLOM</h4><span>Terdeteksi otomatis dari header</span></div>
    <div class="panelcard">{maprows}</div>
    <div class="sec"><h4>PRATINJAU</h4><span>5 dari 95 baris</span></div>
    <div class="tbl">
      <div class="trow th"><span class="tc c-no">#</span><span class="tc c-id">ID</span><span class="tc c-nama">NAMA PRODUK</span><span class="tc c-qty">QTY</span></div>
      {prow}
    </div>
    <div class="imeta">
      <div class="imrow">{ic('check', 'ok')}<span><b>95 item siap diimpor.</b> 2 baris kosong &amp; footer dilewati.</span></div>
      <div class="imrow">{ic('info')}<span><b>ID dibaca sebagai teks.</b> Nol di depan tetap utuh — 0012345 tidak berubah jadi 12345.</span></div>
    </div>
  </div>
  <div class="dock">
    <div class="btn">{ic('scan')}Simpan &amp; Mulai Scan</div>
    <div class="navbar"><span></span></div>
  </div>
</div>'''


# ------------------------------------------------------------------ 03 scan
def barcode_bars(x0, x1, y, h):
    widths = [2, 1, 1, 2, 1, 3, 1, 1, 2, 1, 1, 3, 1, 2, 1, 1, 2, 2, 1, 3, 1, 1, 1, 2, 2,
              1, 3, 1, 1, 2, 1, 3, 1, 1, 2, 2, 1, 1, 2, 1, 3, 1, 2, 1, 1, 2, 1, 1, 3, 2,
              1, 2, 1, 1, 2, 1, 2, 1]
    scale = (x1 - x0) / sum(widths)
    x = x0
    out = []
    for i, w in enumerate(widths):
        ww = w * scale
        if i % 2 == 0:
            out.append(f'<rect x="{x:.2f}" y="{y}" width="{ww:.2f}" height="{h}" fill="#101418"/>')
        x += ww
    return ''.join(out)


def scan_scene(uid):
    bars = barcode_bars(120, 240, 186, 33)
    return f'''<svg class="camscene" viewBox="0 0 360 372" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg">
<defs>
<filter id="bl{uid}" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="7"/></filter>
<filter id="bl2{uid}" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="2.6"/></filter>
</defs>
<rect width="360" height="372" fill="#1E2530"/>
<g filter="url(#bl{uid})">
<rect x="-30" y="16" width="144" height="88" rx="4" fill="#2A3341"/>
<rect x="240" y="-10" width="160" height="92" rx="4" fill="#2B3442"/>
<rect x="120" y="-34" width="120" height="70" rx="4" fill="#252E3B"/>
<rect x="-30" y="106" width="86" height="58" rx="4" fill="#28313E"/>
</g>
<g filter="url(#bl2{uid})">
<polygon points="0,82 48,73 62,128 0,139" fill="#6B5B46"/>
<polygon points="0,139 62,128 60,170 0,180" fill="#584A38"/>
</g>
<rect x="0" y="254" width="360" height="118" fill="#38322B"/>
<rect x="0" y="254" width="360" height="3" fill="#4B4237"/>
<ellipse cx="192" cy="266" rx="158" ry="12" fill="#0A0E14" opacity=".62" filter="url(#bl{uid})"/>
<polygon points="116,62 268,70 322,156 58,148" fill="#C7A87E"/>
<polygon points="58,148 322,156 318,260 60,254" fill="#AF8D64"/>
<polygon points="58,148 128,150 129,255 60,254" fill="#A07F58" opacity=".5"/>
<polygon points="180,65 204,66 207,153 173,151" fill="#E0C8A3" opacity=".42"/>
<line x1="58" y1="148" x2="322" y2="156" stroke="#E6D0B2" stroke-width="1" opacity=".45"/>
<line x1="116" y1="62" x2="268" y2="70" stroke="#E6D0B2" stroke-width="1" opacity=".35"/>
<g transform="rotate(1.5 180 205)">
<rect x="113" y="170" width="134" height="72" rx="2" fill="#F2EFE6"/>
<rect x="113" y="170" width="134" height="1.4" fill="#DAD3C4"/>
<text x="119" y="181.5" font-family="Inter, sans-serif" font-size="6.2" font-weight="700" letter-spacing=".2" fill="#1F2937">PAPER ONE FC 75 GR A4</text>
<text x="241" y="181.5" text-anchor="end" font-family="Inter, sans-serif" font-size="4.6" font-weight="600" fill="#4B5563">20 PCS</text>
{bars}
<text x="180" y="235" text-anchor="middle" font-family="Inter, sans-serif" font-size="10.4" font-weight="700" letter-spacing="1.4" fill="#111827">0012345</text>
</g>
</svg>'''


def screen_scan(uid='a', extra=''):
    return f'''
<div class="screen">
  <div class="scam">
    {scan_scene(uid)}
    <div class="camvig"></div>
    <div class="scanwin"><i class="cnr tl"></i><i class="cnr tr"></i><i class="cnr bl"></i><i class="cnr br"></i></div>
    <div class="camui">
      {statusbar(True)}
      <div class="cambar">
        <div class="iconbtn">{ic('back')}</div>
        <div><div class="carname">Transfer Order 0247</div><div class="carsub">Scan barang</div></div>
        <div class="grow"></div>
        <div class="ctools">
          <div class="ctool">{ic('bolt', mode='fill')}</div>
          <div class="ctool">{ic('pause', mode='fill')}</div>
        </div>
      </div>
    </div>
    <div class="camhint">Arahkan barcode ke dalam kotak</div>
    <div class="camchip"><i></i>Kamera aktif · Quick +1</div>
  </div>
  <div class="panel">
    <div class="lastcard">
      <div class="lc-top"><span class="lc-id">#1 · 0012345</span><span class="badge b-pas">{ic('check')}PAS</span></div>
      <div class="lc-name">PAPER ONE FC 75 GR A4</div>
      <div class="lc-bot">
        <div class="lc-qty"><b>20</b><span>/ 20</span></div>
        <div class="lc-add">Baru +20<em>4×5</em></div>
      </div>
    </div>
    <div class="prog">
      <div class="prog-top"><span class="prog-lab"><b>12</b> / 95 <span class="pas">Item PAS</span></span><span class="prog-pct">13%</span></div>
      <div class="pbar"><i style="width:12.6%"></i></div>
      <div class="tally">
        <div class="t pas"><b>12</b><span>PAS</span></div>
        <div class="t kurang"><b>8</b><span>KURANG</span></div>
        <div class="t lebih"><b>3</b><span>LEBIH</span></div>
        <div class="t belum"><b>72</b><span>BELUM</span></div>
      </div>
    </div>
    <div class="acts">
      <div class="btn btn-undo">{ic('undo')}Undo</div>
      <div class="btn btn-qty">{ic('plus')}Input Qty / Dus</div>
    </div>
    <div class="acts2">
      <div class="gbtn">{ic('history')}Riwayat <span class="cnt">24</span></div>
      <div class="gbtn">{ic('search')}Cari Manual</div>
      <div class="gbtn gbtn-rekap">Rekap {ic('arrow')}</div>
    </div>
    <div class="scanfoot">{ic('check')}Tersimpan otomatis di perangkat · 08:47:12</div>
    <div class="navbar scanNav"><span></span></div>
  </div>{extra}
</div>'''


# ------------------------------------------------------------------ 04 qty sheet
def screen_qty():
    return screen_scan('b', f'''
<div class="veil">
  <div class="scrim"></div>
  <div class="sheet">
    <div class="grab"></div>
    <div class="sh-head">
      <div><h3>Input Qty</h3><p>Tambah qty tanpa scan barcode</p></div>
      <div class="iconbtn">{ic('x')}</div>
    </div>
    <div class="prodbox"><b>PAPER ONE FC 75 GR A4</b><span>#1 · 0012345 · Target 20 · Ter-scan 0</span></div>
    <div class="tabs"><div class="tab">Tambah Langsung</div><div class="tab on">Mode Dus / Kali</div></div>
    <div class="sh-body">
      <div class="steppers">
        <div class="sfield"><label>JUMLAH DUS</label><div class="stepbox"><span class="sbtn">{ic('minus')}</span><span class="sval">4</span><span class="sbtn">{ic('plus')}</span></div></div>
        <div class="sx">×</div>
        <div class="sfield"><label>ISI PER DUS <em>· PCS</em></label><div class="stepbox"><span class="sbtn">{ic('minus')}</span><span class="sval">5</span><span class="sbtn">{ic('plus')}</span></div></div>
      </div>
      <div class="calcbox">
        <div class="calc-top">HASIL TAMBAHAN</div>
        <div class="calc-line"><span class="calc-expr">4 × 5</span><span class="calc-res">20<small>pcs</small></span></div>
        <div class="calc-fore">{ic('check')}Setelah simpan: <b>20 / 20</b> · PAS</div>
      </div>
      <div class="sh-note">Dicatat di Riwayat Scan sebagai <b>+20 (4×5)</b>.</div>
    </div>
    <div class="sh-foot">
      <div class="btn">{ic('plus')}Simpan +20 pcs</div>
      <div class="navbar"><span></span></div>
    </div>
  </div>
</div>''')


# ------------------------------------------------------------------ 05 rekap
def rekap_row(num, name, sku, scan, target, badge_cls, badge_txt, checked=False, note=None, badge_icon=False):
    chk = f'<div class="rbox on">{ic("check")}</div>' if checked else '<div class="rbox"></div>'
    note_html = f'<div class="rnote">{ic("pencil")}{note}</div>' if note else ''
    txt = f'{ic("check")}{badge_txt}' if badge_icon else badge_txt
    return f'''<div class="rrow">
  <div class="rchk">{chk}</div>
  <div class="rnum">#{num}</div>
  <div class="rmain"><div class="rname">{name}</div><div class="rmeta">{sku}</div>{note_html}</div>
  <div class="rright"><div class="rqty"><b>{scan}</b> / {target}</div><span class="badge {badge_cls}">{txt}</span></div>
</div>'''


def screen_rekap(extra=''):
    rows = ''.join([
        rekap_row(1, 'PAPER ONE FC 75 GR A4', '0012345', 20, 20, 'b-pas', 'PAS', checked=True, badge_icon=True),
        rekap_row(2, 'PAPER ONE FC 80 GR A4', '0012388', 10, 10, 'b-pas', 'PAS', checked=True, badge_icon=True),
        rekap_row(3, 'BUKU TULIS SIDU 38 LBR', '0045210', 18, 24, 'b-kurang', 'KURANG 6', note='belum ketemu 6 pcs'),
        rekap_row(4, 'BUKU TULIS SIDU 58 LBR', '0045211', 5, 24, 'b-kurang', 'KURANG 19', note='dus penyok'),
        rekap_row(5, 'PULPEN STANDARD AE7', '0078402', 13, 12, 'b-lebih', 'LEBIH +1', checked=True),
        rekap_row(6, 'PAPER ONE FC 70 GR F4', '0062101', 23, 24, 'b-kurang', 'KURANG 1', note='kurang 1 rim'),
        rekap_row(7, 'JOYKO HIGHLIGHTER <span class="nw">HL-20</span>', '0051203', 0, 12, 'b-belum', 'BELUM'),
        rekap_row(8, 'SNOWMAN HIGHLIGHTER <span class="nw">V-20</span>', '0051204', 0, 12, 'b-belum', 'BELUM'),
        rekap_row(9, 'MAP PLASTIK L-FOLDER', '0063310', 0, 10, 'b-belum', 'BELUM'),
    ])
    return f'''
<div class="screen">
  <div class="chrome">
    {statusbar()}
    <div class="bar">
      <div class="iconbtn">{ic('back')}</div>
      <div class="ttlblock"><div class="ttl">Rekap</div><div class="tsub">Transfer Order 0247 · 95 item · urut kertas EDP</div></div>
      <div class="iconbtn shift">{ic('kebab', mode='fill')}</div>
    </div>
  </div>
  <div class="rekbody">
    <div class="filters">
      <span class="fchip on">Semua <em>95</em></span>
      <span class="fchip">Belum <em>72</em></span>
      <span class="fchip">Kurang <em>8</em></span>
      <span class="fchip">Lebih <em>3</em></span>
      <span class="fchip">Pas <em>12</em></span>
      <span class="fchip">Tidak di List <em>2</em></span>
    </div>
    <div class="list">
      <div class="lhead"><span>CEKLIS KERTAS</span><span>SCAN / TARGET</span></div>
      {rows}
    </div>
  </div>
  <div class="dock">
    <div class="duo">
      <div class="btn outline">{ic('share')}Bagikan Ringkasan</div>
      <div class="btn primary">{ic('flag')}Tandai Selesai</div>
    </div>
    <div class="navbar"><span></span></div>
  </div>{extra}
</div>'''


# ------------------------------------------------------------------ 06 riwayat
def log_row(t, mode, meta, name, delta, sub='', unknown=False):
    mcls = {'SCAN': '', 'MANUAL': 'man', 'MULTIPLIER': 'mult'}[mode]
    name_cls = 'lname unk' if unknown else 'lname'
    subhtml = f'<em>{sub}</em>' if sub else ''
    return f'''<div class="lrow">
  <div class="ltime"><b>{t}</b><span class="{mcls}">{mode}</span></div>
  <div class="lmain"><div class="{name_cls}">{name}</div><div class="lmeta">{meta}</div></div>
  <div class="ldelta">{delta}{subhtml}</div>
  <div class="ldel">{ic('trash')}</div>
</div>'''


def screen_riwayat():
    rows = ''.join([
        log_row('08:47:12', 'MULTIPLIER', '#1 · 0012345', 'PAPER ONE FC 75 GR A4', '+20', '4×5'),
        log_row('08:46:03', 'SCAN', '#5 · 0078402', 'PULPEN STANDARD AE7', '+1'),
        log_row('08:45:31', 'SCAN', '#5 · 0078402', 'PULPEN STANDARD AE7', '+1'),
        log_row('08:44:58', 'SCAN', '<span class="ptag">TIDAK DI LIST</span> · 0099112', 'Tidak ada di list EDP', '+1', unknown=True),
        log_row('08:43:20', 'MANUAL', '#4 · 0045211', 'BUKU TULIS SIDU 58 LBR', '+5'),
        log_row('08:42:02', 'SCAN', '#3 · 0045210', 'BUKU TULIS SIDU 38 LBR', '+1'),
        log_row('08:41:47', 'SCAN', '#3 · 0045210', 'BUKU TULIS SIDU 38 LBR', '+1'),
        log_row('08:41:12', 'SCAN', '#2 · 0012388', 'PAPER ONE FC 80 GR A4', '+1'),
    ])
    return screen_scan('c', f'''
<div class="veil">
  <div class="scrim"></div>
  <div class="sheet">
    <div class="grab"></div>
    <div class="sh-head">
      <div><h3>Riwayat Scan</h3><p>Transfer Order 0247 · 24 log · terbaru di atas</p></div>
      <div class="iconbtn">{ic('x')}</div>
    </div>
    <div class="rlog">{rows}</div>
    <div class="rfoot">Hapus satu log = kurangi qty item terkait. Tidak bisa dibatalkan.</div>
    <div class="navbar rhistNav"><span></span></div>
  </div>
</div>''')


# ------------------------------------------------------------------ 07 settings
def screen_settings():
    return f'''
<div class="screen">
  <div class="chrome">
    {statusbar()}
    <div class="bar">
      <div class="iconbtn">{ic('back')}</div>
      <div class="ttlblock"><div class="ttl">Pengaturan</div></div>
    </div>
  </div>
  <div class="setbody">
    <div class="sec"><h4>SCANNER</h4><span>Berlaku untuk semua order</span></div>
    <div class="setcard">
      <div class="setrow">
        <div class="rt">Debounce barcode</div>
        <div class="rs">Jeda minimum sebelum barcode yang sama dihitung lagi.</div>
        <div class="seg3"><span>Cepat · 800 ms</span><span class="on">Normal · 1200 ms</span><span>Aman · 2000 ms</span></div>
      </div>
      <div class="setrow flex"><div><div class="rt">Bunyi &amp; getar</div><div class="rs">Nada berbeda untuk Kurang, PAS, Lebih, dan Tidak di List.</div></div><div class="toggle on"><i></i></div></div>
      <div class="setrow flex"><div><div class="rt">Layar tetap menyala</div><div class="rs">Berlaku hanya saat berada di layar Scan.</div></div><div class="toggle on"><i></i></div></div>
    </div>
    <div class="sec"><h4>ORDER &amp; DATA</h4></div>
    <div class="setcard">
      <div class="setrow link"><span>{ic('history')}</span><div><div class="rt">Reset order aktif</div><div class="rs">Kembalikan semua qty ter-scan ke 0.</div></div><span class="chev">{ic('arrow')}</span></div>
      <div class="setrow link danger"><span>{ic('trash')}</span><div><div class="rt">Hapus semua data order</div><div class="rs">Perlu konfirmasi 2 langkah.</div></div><span class="chev">{ic('arrow')}</span></div>
    </div>
    <div class="sec"><h4>TENTANG</h4></div>
    <div class="setcard">
      <div class="setrow"><div class="rt">Format file EDP</div><div class="rs">Excel (.xlsx), CSV, dan Word (.docx — tabel pertama).</div></div>
      <div class="setrow flex"><div><div class="rt">SOA Scanner 1.0.0</div><div class="rs">Offline-first · data tersimpan di perangkat ini.</div></div></div>
    </div>
    <div class="setfoot">Identitas visual: Gramedia<br>Dibuat untuk operator mutasi &amp; packing</div>
    <div class="navbar"><span></span></div>
  </div>
</div>'''


# ------------------------------------------------------------------ 08 finish
def screen_finish():
    veil = f'''
<div class="veil">
  <div class="scrim"></div>
  <div class="dialog">
    <h3>Tandai transfer order selesai?</h3>
    <div class="dsub">Transfer Order 0247 · 95 item · 24 Des 2026</div>
    <div class="dstats">
      <div><b class="g">12</b><span>PAS</span></div>
      <div><b class="a">8</b><span>KURANG</span></div>
      <div><b class="r">3</b><span>LEBIH</span></div>
      <div><b>72</b><span>BELUM</span></div>
    </div>
    <div class="dnote">{ic('info')}<span>Masih ada 11 item berselisih dan 72 item belum di-scan. Transfer order yang selesai tetap bisa dibuka kembali dari arsip.</span></div>
    <div class="dcheck"><span class="rbox on">{ic('check')}</span><div><b>Kertas EDP sudah diceklis manual</b><i>Saya sudah mencocokkan hasil scan dengan kertas continuous form.</i></div></div>
    <div class="dacts"><div class="btn outline">Batal</div><div class="btn">{ic('flag')}Tandai Selesai</div></div>
  </div>
</div>'''
    return screen_rekap(veil)



# ------------------------------------------------------------------ 09 rename
def screen_rename():
    veil = f'''
<div class="veil">
  <div class="scrim"></div>
  <div class="sheet rnsheet">
    <div class="grab"></div>
    <div class="sh-head">
      <div><h3>Ganti Nama</h3><p>Transfer Order 0247 · 95 item</p></div>
      <div class="iconbtn">{ic('x')}</div>
    </div>
    <div class="rnbody">
      <label>NAMA TRANSFER ORDER</label>
      <div class="rinput"><span>Transfer Order 0247</span><i class="caret"></i></div>
      <div class="rhint"><span>19 / 40 karakter</span><span>Contoh: TO 0247 — Gramedia Depok</span></div>
      <div class="rnote">{ic('info')}<span>Hanya nama yang berubah — item, qty, dan riwayat scan tetap.</span></div>
    </div>
    <div class="sh-foot">
      <div class="btn">{ic('check')}Simpan Nama</div>
      <div class="navbar"><span></span></div>
    </div>
  </div>
</div>'''
    return screen_home(veil)


# ------------------------------------------------------------------ board
SHOTS = [
    ('01', 'Beranda — Daftar Transfer Order', 'Start', screen_home()),
    ('02', 'Import File EDP — Pemetaan &amp; Pratinjau', 'Import', screen_import()),
    ('03', 'Layar Scan — Quick +1', 'Scan', screen_scan('a')),
    ('04', 'Input Qty — Mode Dus / Kali', 'Qty', screen_qty()),
    ('05', 'Rekap — Ceklis Kertas EDP', 'Rekap', screen_rekap()),
    ('06', 'Riwayat Scan — Undo per Baris', 'Log', screen_riwayat()),
    ('07', 'Pengaturan — Debounce &amp; Kamera', 'Setelan', screen_settings()),
    ('08', 'Konfirmasi — Tandai Order Selesai', 'Selesai', screen_finish()),
    ('09', 'Ganti Nama — Transfer Order', 'Rename', screen_rename()),
]

shots_html = ''.join(f'''
<section class="shot" data-shot="{i}">
  <div class="shot-head"><span class="shot-idx">{i}</span><span class="shot-title">{title}</span><span class="shot-tag">{tag}</span></div>
  <div class="device">{screen}</div>
</section>''' for i, title, tag, screen in SHOTS)

page = f'''<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>SOA Scanner — Prototype</title>
<style>{CSS}</style>
</head>
<body>
<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs><symbol id="glogo" viewBox="0 0 264.6 45.46">{LOGO}</symbol></defs></svg>
<div class="page">
  <div class="phead">
    <div>
      <div class="plock">
        <svg class="plogo" viewBox="0 0 264.6 45.46" fill="currentColor"><use href="#glogo"/></svg>
        <span class="psep"></span>
        <h1>SOA Scanner <em>· Prototype</em></h1>
      </div>
      <p>Alur operator: Beranda → Import EDP → Scan → Rekap &amp; ceklis → Selesai. Sembilan layar, 360 × 800 dp, offline-first.</p>
    </div>
    <div class="pspec"><b>Kotlin · Jetpack Compose · Material 3</b><br>CameraX + ML Kit (bundled) · Room<br>Tanpa login · data lokal</div>
  </div>
  <div class="board">{shots_html}</div>
  <div class="pfoot"><b>Catatan prototipe.</b> Data yang tampil adalah contoh (Transfer Order 0247 · TO_0247_EDP.xlsx · 95 item, 12 PAS · 8 KURANG · 3 LEBIH · 2 TIDAK DI LIST). Layar 08 adalah konfirmasi 2 langkah sebelum order diarsipkan; layar 09 adalah ganti nama per transfer order. Warna badge mengikuti PRD §3.4; aksi utama 48–54 dp; angka memakai tabular figures. Layar kamera memakai mock adegan, bukan foto asli.</div>
</div>
<script>
(function(){{
  var p = new URLSearchParams(location.search), s = p.get('shot');
  if (!s) return;
  document.documentElement.classList.add('single');
  document.querySelectorAll('.shot').forEach(function(el){{ if (el.dataset.shot !== s) el.remove(); }});
}})();
</script>
</body>
</html>'''

(ROOT / 'prototype.html').write_text(page)
print('prototype.html written:', len(page), 'bytes,', len(SHOTS), 'screens')
