package com.agentsdeck.soascanner.ui.outbound

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import com.agentsdeck.soascanner.ui.components.Dot
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.KeepScreenOn
import com.agentsdeck.soascanner.ui.components.OutlineButton
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.SoaButton
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.scan.CameraPreview
import com.agentsdeck.soascanner.ui.scan.ScanFeedback
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.Formats

@Composable
fun OutboundScanScreen(
    sessionId: Long,
    onBack: () -> Unit,
    onOpenRekap: () -> Unit
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as SoaApp }
    val vm: OutboundScanViewModel = viewModel()
    LaunchedEffect(sessionId) {
        vm.bind(sessionId)
        vm.resumeLookups()
    }

    val state by vm.uiState.collectAsStateWithLifecycle()
    val debounceMs by app.container.settings.debounceMs.collectAsStateWithLifecycle()
    val soundEnabled by app.container.settings.soundEnabled.collectAsStateWithLifecycle()
    val keepScreenOn by app.container.settings.keepScreenOn.collectAsStateWithLifecycle()
    val soundState = rememberUpdatedState(soundEnabled)

    SystemBars(darkStatusIcons = false)
    KeepScreenOn(keepScreenOn)

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var showQty by remember { mutableStateOf(false) }
    var qtySku by remember { mutableStateOf<String?>(null) }
    var qtyName by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        askedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !askedOnce) {
            askedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val feedback = remember { ScanFeedback(context) }
    DisposableEffect(Unit) {
        onDispose { feedback.release() }
    }
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is OutboundScanEvent.Feedback -> if (soundState.value) feedback.playOutbound(event.newSku)
                is OutboundScanEvent.Message -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Soa.Bg)) {
        val cameraHeight = maxHeight * 0.475f

        // ------------------------------ camera viewport
        Box(Modifier.fillMaxWidth().height(cameraHeight).background(Soa.CamBg)) {
            if (hasPermission && cameraError == null) {
                CameraPreview(
                    onBarcode = { vm.onBarcode(it) },
                    debounceMs = debounceMs,
                    paused = paused,
                    torchOn = torchOn,
                    modifier = Modifier.matchParentSize(),
                    onError = { cameraError = it }
                )
            }
            Box(Modifier.matchParentSize().background(Color(0x22000000)))
            Box(
                Modifier.fillMaxWidth().height(122.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xB8060A11), Color.Transparent)))
            )

            if (!hasPermission) {
                Column(
                    Modifier.matchParentSize().statusBarsPadding()
                        .padding(top = 64.dp, start = 24.dp, end = 24.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Izin kamera diperlukan", color = Soa.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Aktifkan kamera untuk scan barcode. Kamu tetap bisa memakai Input SKU dan Input Qty.",
                        color = Color(0xCCFFFFFF), fontSize = 11.5.sp, lineHeight = 16.sp, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoaButton(
                            text = "Izinkan Kamera",
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.weight(1f), height = 48.dp, fontSize = 12.5.sp
                        )
                        SoaButton(
                            text = "Buka Pengaturan",
                            onClick = { openAppSettings(context) },
                            modifier = Modifier.weight(1f), height = 48.dp, fontSize = 12.5.sp,
                            bg = Color(0x33000000), fg = Soa.White, borderColor = Color(0x55FFFFFF)
                        )
                    }
                }
            } else if (cameraError != null) {
                Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Kamera tidak tersedia", color = Soa.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    cameraError?.let { detail ->
                        Text(
                            detail, color = Color(0xB3FFFFFF), fontSize = 10.sp, textAlign = TextAlign.Center,
                            maxLines = 3, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Kamu tetap bisa memakai Input SKU dan Input Qty / Dus di bawah.",
                        color = Color(0xCCFFFFFF), fontSize = 11.5.sp, textAlign = TextAlign.Center
                    )
                }
            } else {
                ScanFrameOverlay(Modifier.align(Alignment.Center).offset(y = (-4).dp))
                if (cameraHeight > 330.dp) {
                    Text(
                        "Arahkan barcode ke dalam kotak",
                        color = Color(0xD9FFFFFF), fontSize = 10.5.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center).offset(y = 94.dp)
                    )
                }
            }

            // top bar
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).padding(start = 4.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBtn(R.drawable.ic_back, "Kembali", onBack, tint = Soa.White, size = 46.dp, iconSize = 22.dp)
                    Column(Modifier.weight(1f).padding(start = 2.dp)) {
                        Text(
                            state.session?.judul ?: "Transfer Order",
                            color = Soa.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.15).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Transfer Order · ${state.totalQty} pcs · ${state.uniqueSku} SKU",
                            color = Color(0xB3FFFFFF), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasPermission && cameraError == null) {
                        CamTool(
                            icon = R.drawable.ic_bolt,
                            desc = if (torchOn) "Matikan flash" else "Nyalakan flash",
                            onClick = { torchOn = !torchOn },
                            tint = if (torchOn) Color(0xFFFDE68A) else Soa.White
                        )
                        Spacer(Modifier.width(7.dp))
                        CamTool(
                            icon = if (paused) R.drawable.ic_play else R.drawable.ic_pause,
                            desc = if (paused) "Lanjutkan kamera" else "Jeda kamera",
                            onClick = { paused = !paused }
                        )
                    }
                }
            }

            if (hasPermission && cameraError == null) {
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).height(28.dp)
                        .clip(RoundedCornerShape(99.dp)).background(Color(0x94080C14))
                        .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(99.dp))
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Dot(if (paused) Soa.Amber else Color(0xFF4ADE80), 6.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (paused) "Kamera dijeda" else "Kamera aktif · Quick +1",
                        color = Soa.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp
                    )
                }
            }
        }

        // ------------------------------ bottom panel
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.545f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Soa.Bg)
        ) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
            ) {
                val session = state.session
                OutboundLookupToggle(
                    enabled = session?.autoLookupEnabled ?: true,
                    editable = session == null || session.status == OutboundSessionEntity.AKTIF,
                    onChange = { vm.setAutoLookup(it) }
                )
                if (state.lookupDegraded) {
                    Spacer(Modifier.height(8.dp))
                    OutboundLookupBanner(message = state.lookupReason.orEmpty(), onRetry = { vm.retryLookups() })
                }
                Spacer(Modifier.height(10.dp))
                OutboundLastScanCard(
                    state = state,
                    onTap = { log ->
                        qtySku = log.skuId
                        qtyName = log.namaProduk
                        showQty = true
                    }
                )
                OutboundStatsRow(state)
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineButton(
                        text = "Undo",
                        onClick = { vm.undo() },
                        modifier = Modifier.width(106.dp),
                        enabled = state.logs.isNotEmpty(),
                        iconRes = R.drawable.ic_undo,
                        height = 54.dp,
                        fontSize = 14.5.sp
                    )
                    PrimaryButton(
                        text = "Input Qty / Dus",
                        onClick = {
                            val last = state.lastLog
                            qtySku = last?.skuId
                            qtyName = last?.namaProduk
                            showQty = true
                        },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_plus,
                        height = 54.dp,
                        fontSize = 14.5.sp
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutboundGhostAction(
                        label = "Riwayat", iconRes = R.drawable.ic_history, onClick = { showHistory = true },
                        modifier = Modifier.weight(1f), count = state.logs.size
                    )
                    OutboundGhostAction(
                        label = "Input SKU", iconRes = R.drawable.ic_search,
                        onClick = {
                            qtySku = null
                            qtyName = null
                            showQty = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutboundGhostAction(
                        label = "Rekap", iconRes = null, onClick = onOpenRekap,
                        modifier = Modifier.weight(1f), accent = true, trailingIconRes = R.drawable.ic_arrow_right
                    )
                }
            }
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 4.dp)) {
                OutboundAutosaveLine(state.lastLog?.timestamp)
            }
        }
    }

    if (showQty) {
        OutboundQtySheet(
            targetSku = qtySku,
            targetName = qtyName,
            onDismiss = { showQty = false },
            onSave = { sku, delta, mode, detail ->
                vm.addManual(sku, delta, mode, detail)
                showQty = false
                Toast.makeText(context, "Ditambahkan +$delta pcs", Toast.LENGTH_SHORT).show()
            }
        )
    }
    if (showHistory) {
        OutboundHistorySheet(
            sessionName = state.session?.judul ?: "",
            logs = state.logs,
            onDismiss = { showHistory = false },
            onDelete = { vm.deleteLog(it) }
        )
    }
}

private fun openAppSettings(context: Context) {
    try {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

@Composable
private fun CamTool(@DrawableRes icon: Int, desc: String, onClick: () -> Unit, tint: Color = Soa.White) {
    IconBtn(
        icon = icon,
        contentDescription = desc,
        onClick = onClick,
        tint = tint,
        size = 46.dp,
        iconSize = 19.dp,
        container = Color(0x800A0F18),
        borderColor = Color(0x30FFFFFF),
        shape = RoundedCornerShape(99.dp)
    )
}

@Composable
private fun ScanFrameOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(292.dp, 148.dp).border(1.dp, Color(0x2BFFFFFF), RoundedCornerShape(12.dp))
    ) {
        FrameCorner(Modifier.align(Alignment.TopStart), top = true, start = true)
        FrameCorner(Modifier.align(Alignment.TopEnd), top = true, start = false)
        FrameCorner(Modifier.align(Alignment.BottomStart), top = false, start = true)
        FrameCorner(Modifier.align(Alignment.BottomEnd), top = false, start = false)
    }
}

@Composable
private fun FrameCorner(modifier: Modifier, top: Boolean, start: Boolean) {
    Canvas(modifier.size(26.dp)) {
        val stroke = 3.dp.toPx()
        val len = size.width
        val x0 = if (start) 0f else len
        val x1 = if (start) len else 0f
        val y0 = if (top) 0f else len
        val y1 = if (top) len else 0f
        drawLine(Soa.White, Offset(x0, y0), Offset(x1, y0), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Soa.White, Offset(x0, y0), Offset(x0, y1), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}


@Composable
private fun OutboundLastScanCard(state: OutboundScanUiState, onTap: (OutboundLogEntity) -> Unit) {
    val log = state.lastLog
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .then(if (log != null) Modifier.clickable { onTap(log) } else Modifier)
            .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 11.dp)
    ) {
        if (log == null) {
            Text("Belum ada scan", color = Soa.Ink, fontSize = 17.5.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
            Spacer(Modifier.height(3.dp))
            Text("Arahkan kamera ke barcode barang yang dikirim ke EDP.", color = Soa.Muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text("0 pcs · 0 SKU", color = Soa.Muted, fontSize = 11.sp)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    log.skuId, modifier = Modifier.weight(1f),
                    color = Soa.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                LookupStatusPill(log.lookupStatus)
            }
            Spacer(Modifier.height(3.dp))
            val hasName = !log.namaProduk.isNullOrBlank() && log.namaProduk != "-"
            if (hasName) {
                Text(
                    log.namaProduk!!, color = Soa.Ink, fontSize = 16.5.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    if (state.lookupDegraded) "Nama belum ada — isi manual di Rekap"
                    else "Mencari nama produk…",
                    color = Soa.Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(
                    "+${log.qty}", color = Soa.Ink, fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.9).sp
                )
                Spacer(Modifier.width(7.dp))
                val modeLabel = when (log.inputMode) {
                    OutboundLogEntity.MODE_MULTIPLIER -> "Dus" + (if (!log.multiplierDetail.isNullOrBlank()) " ${log.multiplierDetail}" else "")
                    OutboundLogEntity.MODE_MANUAL -> "Manual"
                    else -> "Scan"
                }
                Text(
                    modeLabel, modifier = Modifier.padding(bottom = 5.dp),
                    color = Soa.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "Ketuk untuk ubah qty", modifier = Modifier.padding(bottom = 5.dp),
                    color = Soa.Faint, fontSize = 9.5.sp
                )
            }
        }
    }
}

@Composable
private fun OutboundStatsRow(state: OutboundScanUiState) {
    Column(Modifier.padding(top = 13.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Soa.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)) { append(state.totalQty.toString()) }
                    withStyle(SpanStyle(color = Soa.Muted, fontSize = 12.sp)) { append(" pcs · ") }
                    withStyle(SpanStyle(color = Soa.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)) { append(state.uniqueSku.toString()) }
                    withStyle(SpanStyle(color = Soa.Muted, fontSize = 12.sp)) { append(" SKU unik") }
                },
                modifier = Modifier.weight(1f), fontSize = 12.sp, color = Soa.Muted
            )
            when {
                state.pendingLookups > 0 -> Text(
                    "Mencari nama · ${state.pendingLookups}",
                    color = Soa.Accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold
                )
                state.missingNames > 0 -> Text(
                    "${state.missingNames} tanpa nama",
                    color = Soa.Amber, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE4EAF1)))
        Row(Modifier.fillMaxWidth().padding(top = 9.dp)) {
            OutboundStatCell("TRANSAKSI", state.logs.size, Soa.Ink, Modifier.weight(1f))
            OutboundStatCell("SKU UNIK", state.uniqueSku, Soa.Accent, Modifier.weight(1f))
            OutboundStatCell("BELUM BERNAMA", state.missingNames, if (state.missingNames > 0) Soa.Amber else Soa.Muted, Modifier.weight(1f))
            OutboundStatCell("TOTAL PCS", state.totalQty, Soa.Green, Modifier.weight(1f))
        }
    }
}

@Composable
private fun OutboundStatCell(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value.toString(), color = color, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = Soa.Muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, maxLines = 1)
    }
}

@Composable
private fun OutboundGhostAction(
    label: String,
    @DrawableRes iconRes: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    accent: Boolean = false,
    trailingIconRes: Int? = null
) {
    Row(
        modifier.height(48.dp).clip(RoundedCornerShape(10.dp))
            .then(if (accent) Modifier.background(Soa.AccentSoft) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            Icon(painterResource(iconRes), null, Modifier.size(17.dp), tint = if (accent) Soa.Accent else Soa.Muted)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label, color = if (accent) Soa.Accent else Soa.Ink2, fontSize = 12.5.sp,
            fontWeight = if (accent) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, softWrap = false
        )
        if (count != null) {
            Spacer(Modifier.width(5.dp))
            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFFE6ECF3)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                Text(count.toString(), color = Soa.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (trailingIconRes != null) {
            Spacer(Modifier.width(5.dp))
            Icon(painterResource(trailingIconRes), null, Modifier.size(15.dp), tint = if (accent) Soa.Accent else Soa.Muted)
        }
    }
}

@Composable
private fun OutboundAutosaveLine(time: Long?) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(12.dp), tint = Soa.Green)
        Spacer(Modifier.width(5.dp))
        Text(
            "Tersimpan otomatis di perangkat" + if (time != null) " · ${Formats.timeHms(time)}" else "",
            color = Soa.Muted, fontSize = 10.sp
        )
    }
}
