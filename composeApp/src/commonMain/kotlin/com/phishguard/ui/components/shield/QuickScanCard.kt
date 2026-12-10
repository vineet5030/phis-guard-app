package com.phishguard.ui.components.shield

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Paste an SMS, link or number and scan it on the spot. Sample chips fill the box. */
@Composable
fun QuickScanCard(
    input: String,
    onInputChange: (String) -> Unit,
    samples: Map<String, String>,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null hides the QR-from-picture button (platform can't read QR codes). */
    onQrImage: (() -> Unit)? = null,
    qrImageLabel: String = "Choose QR image",
    /** Null hides the camera button (no camera scanner on this device). */
    onQrCamera: (() -> Unit)? = null,
    /** Short result line under the buttons, e.g. "No QR code found in that picture". */
    note: String? = null,
) {
    GlassCard(modifier, tint = PgColors.Cyan) {
        Text(Strings.QuickScan, style = PgType.Section.copy(color = PgColors.TextPrimary))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            samples.forEach { (label, text) ->
                AssistChip(
                    onClick = { onInputChange(text) },
                    label = { Text(label) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = PgColors.Cyan),
                    border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = PgColors.Cyan.copy(alpha = 0.5f)),
                )
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(Strings.QuickScanHint, style = PgType.Body.copy(color = PgColors.TextMuted)) },
            minLines = 2,
            maxLines = 5,
            textStyle = PgType.Body.copy(color = PgColors.TextPrimary),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PgColors.Cyan,
                unfocusedBorderColor = PgColors.Outline,
                focusedContainerColor = PgColors.Background.copy(alpha = 0.5f),
                unfocusedContainerColor = PgColors.Background.copy(alpha = 0.5f),
                cursorColor = PgColors.Cyan,
            ),
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onScan,
            enabled = input.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PgColors.Cyan,
                contentColor = PgColors.OnAccent,
                disabledContainerColor = PgColors.SurfaceHigh,
                disabledContentColor = PgColors.TextSecondary,
            ),
        ) {
            Icon(Icons.Outlined.DocumentScanner, null)
            Spacer(Modifier.padding(4.dp))
            Text(Strings.ScanNow, style = PgType.Subtitle.copy(color = LocalContentColor.current))
        }
        if (onQrImage != null || onQrCamera != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                onQrImage?.let { QrButton(qrImageLabel, Icons.Outlined.Image, it, Modifier.weight(1f)) }
                onQrCamera?.let { QrButton("Scan with camera", Icons.Outlined.QrCodeScanner, it, Modifier.weight(1f)) }
            }
            Text(
                "QR: pick a screenshot or photo of a QR code${if (onQrCamera != null) ", or use the camera" else ""}. " +
                    "You'll see what it contains and its risk first. Nothing is opened.",
                style = PgType.Caption,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (note != null) {
            Text(
                note,
                style = PgType.Body.copy(color = if (note.startsWith("⚠")) PgColors.Warn else PgColors.TextPrimary),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun QrButton(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PgColors.Cyan.copy(alpha = 0.6f)),
    ) {
        Icon(icon, null, tint = PgColors.Cyan)
        Spacer(Modifier.padding(3.dp))
        Text(label, style = PgType.Label.copy(color = PgColors.Cyan), maxLines = 1)
    }
}
