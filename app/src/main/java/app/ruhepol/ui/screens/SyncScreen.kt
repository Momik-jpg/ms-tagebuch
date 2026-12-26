package app.ruhepol.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ruhepol.R
import app.ruhepol.sync.SyncService
import app.ruhepol.ui.AppViewModel
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.components.SettingRow
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Zwei Geräte einmal per QR-Code koppeln; danach gleichen sie sich im selben WLAN selbst ab. */
@Composable
fun SyncScreen(vm: AppViewModel, onBack: () -> Unit) {
    val paired by vm.paired.collectAsState()
    val last by SyncService.lastSync.collectAsState()
    var qr by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmUnpair by remember { mutableStateOf(false) }
    val msgOk = stringResource(R.string.sync_paired_ok)
    val msgBad = stringResource(R.string.sync_paired_bad)
    val scanPrompt = stringResource(R.string.sync_scan_prompt)

    val scanner = rememberLauncherForActivityResult(ScanContract()) { r ->
        val c = r.contents ?: return@rememberLauncherForActivityResult
        busy = true
        vm.joinPairing(c) { ok -> busy = false; message = if (ok) msgOk else msgBad }
    }

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.sync_title), style = MaterialTheme.typography.headlineSmall)
        }
        Text(stringResource(R.string.sync_intro), style = MaterialTheme.typography.bodyLarge)

        if (paired) SectionCard {
            val lastText = if (last == 0L) stringResource(R.string.sync_never) else stringResource(
                R.string.sync_last,
                Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)),
            )
            SettingRow(stringResource(R.string.sync_now), lastText, Icons.Outlined.Sync, onClick = { vm.syncNow() })
            SettingRow(stringResource(R.string.sync_unpair), stringResource(R.string.sync_unpair_sub), Icons.Outlined.LinkOff, onClick = { confirmUnpair = true })
        }

        SectionCard(title = stringResource(if (paired) R.string.sync_repair_title else R.string.sync_pair_title)) {
            SettingRow(stringResource(R.string.sync_show_qr), stringResource(R.string.sync_show_qr_sub), Icons.Outlined.QrCode2, onClick = {
                busy = true
                vm.startPairing { c -> busy = false; qr = c }
            })
            SettingRow(stringResource(R.string.sync_scan), stringResource(R.string.sync_scan_sub), Icons.Outlined.QrCodeScanner, onClick = {
                scanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt(scanPrompt).setBeepEnabled(false).setOrientationLocked(false))
            })
        }
        if (busy) Text(stringResource(R.string.sync_busy), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        qr?.let { content ->
            val bmp = remember(content) { qrBitmap(content, 720) }
            SectionCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(16.dp)) {
                        Image(bmp.asImageBitmap(), stringResource(R.string.sync_qr_desc), Modifier.size(240.dp))
                    }
                    Text(stringResource(R.string.sync_qr_hint), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 420.dp))
                }
            }
        }
        Text(stringResource(R.string.sync_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
    }

    message?.let { m ->
        AlertDialog(onDismissRequest = { message = null }, text = { Text(m) },
            confirmButton = { TextButton({ message = null }) { Text(stringResource(R.string.ok)) } })
    }
    if (confirmUnpair) AlertDialog(
        onDismissRequest = { confirmUnpair = false },
        text = { Text(stringResource(R.string.sync_unpair_q)) },
        confirmButton = { TextButton({ confirmUnpair = false; qr = null; vm.unpair() }) { Text(stringResource(R.string.sync_unpair)) } },
        dismissButton = { TextButton({ confirmUnpair = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun qrBitmap(content: String, size: Int): Bitmap {
    val m = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val px = IntArray(size * size) { i -> if (m[i % size, i / size]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
}
