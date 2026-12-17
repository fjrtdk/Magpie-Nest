package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExportFormat
import com.example.data.ExportScope
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonHairlineStrong
import com.example.ui.theme.CarbonSurfaceModal
import com.example.ui.theme.CarbonSurfaceRaised
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalMint
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TelemetryExportSheet(
    selectedFormat: ExportFormat,
    selectedScope: ExportScope,
    previewPayload: String,
    onSelectFormat: (ExportFormat) -> Unit,
    onSelectScope: (ExportScope) -> Unit,
    onExportSuccess: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType)
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(previewPayload.toByteArray(Charsets.UTF_8))
                    outputStream.flush()
                }
            }.onSuccess {
                onExportSuccess("Exported ${selectedFormat.label} (.${selectedFormat.extension}) to device storage")
                Toast.makeText(context, "Saved ${selectedFormat.label} file!", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "Save failed: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CarbonSurfaceModal,
        contentColor = InkPrimary,
        modifier = Modifier.testTag("telemetry_export_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Export & Share Telemetry",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Share formatted Markdown reports or export JSON / CSV datasets",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_export_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close export sheet",
                            tint = InkSecondary
                        )
                    }
                }
            }

            // Segmented Format Switcher: MD / JSON / CSV
            item {
                StudioSegmentedControl(
                    options = ExportFormat.entries,
                    selectedOption = selectedFormat,
                    labelProvider = { ".${it.extension.uppercase()} ${it.name.lowercase().replaceFirstChar(Char::uppercase)}" },
                    onSelect = onSelectFormat,
                    testTagPrefix = "export_format"
                )
            }

            // Scope Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionEyebrow(title = "Included Dataset")

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExportScope.entries.forEach { scope ->
                            val isSelected = scope == selectedScope
                            Surface(
                                onClick = { onSelectScope(scope) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) VoltContainer else CarbonSurfaceRaised,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) VoltPrimary else CarbonHairline
                                ),
                                modifier = Modifier.testTag("export_scope_${scope.name.lowercase()}")
                            ) {
                                Text(
                                    text = scope.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) VoltPrimary else InkSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Matte Terminal Preview Box
            item {
                val lineCount = previewPayload.lines().size
                val byteCount = previewPayload.toByteArray(Charsets.UTF_8).size

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionEyebrow(
                        title = "Payload Preview (.${selectedFormat.extension.uppercase()})",
                        trailing = "$lineCount lines • $byteCount B"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 230.dp)
                            .testTag("export_payload_preview"),
                        color = CarbonBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CarbonHairline)
                    ) {
                        val vScroll = rememberScrollState()
                        val hScroll = rememberScrollState()
                        Text(
                            text = previewPayload,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = SignalMint,
                            modifier = Modifier
                                .padding(12.dp)
                                .verticalScroll(vScroll)
                                .horizontalScroll(hScroll)
                        )
                    }
                }
            }

            // Share / Save / Copy Action Cluster
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            shareReportWithTeam(context, selectedFormat, previewPayload)
                            onExportSuccess("Opened team share sheet with ${selectedFormat.label}")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("share_with_team_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltPrimary,
                            contentColor = VoltInk
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share with Team"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share ${selectedFormat.label} with Team",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                val fileName = "magpie-pulse-$stamp.${selectedFormat.extension}"
                                createDocumentLauncher.launch(fileName)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_export_file_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CarbonHairlineStrong)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Save File",
                                tint = InkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save .${selectedFormat.extension.uppercase()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                copyReportToClipboard(context, "Magpie Pulse ${selectedFormat.label}", previewPayload)
                                onExportSuccess("Copied ${selectedFormat.label} (${previewPayload.lines().size} lines) to clipboard")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("copy_export_payload_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CarbonHairlineStrong)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy to Clipboard",
                                tint = VoltPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelLarge,
                                color = VoltPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shareReportWithTeam(context: Context, format: ExportFormat, payload: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Magpie Pulse Telemetry Report (${format.label})")
        putExtra(Intent.EXTRA_TITLE, "Magpie Pulse — ${format.label}")
        putExtra(Intent.EXTRA_TEXT, payload)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Magpie Pulse Telemetry"))
}

private fun copyReportToClipboard(context: Context, label: String, payload: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, payload))
    Toast.makeText(context, "Copied $label to clipboard!", Toast.LENGTH_SHORT).show()
}
