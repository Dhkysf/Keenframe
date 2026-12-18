package io.github.dhkysf.keenframe.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.camera.FlashOption
import io.github.dhkysf.keenframe.core.scan.ScanOutcome
import io.github.dhkysf.keenframe.guide.formatEv

@Composable
fun ScanTipCard(
    result: ScanOutcome.Ok,
    currentFlash: FlashOption,
    showFlashSuggestion: Boolean,
    showEvApply: Boolean,
    onApplyEv: (Double) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.80f))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = result.subject.ifBlank { stringResource(R.string.scan_card_fallback_title) },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onClear,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(R.string.scan_clear), color = Color.White)
            }
        }

        if ("LOW_CONFIDENCE" in result.warnings) {
            Text(
                text = stringResource(R.string.scan_low_confidence),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        if ("KEEP_FRAMING" in result.warnings) {
            Text(
                text = stringResource(R.string.scan_keep_framing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        result.tips.take(3).forEach { tip ->
            Text(
                text = "• $tip",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = angleText(result.angle),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f)
        )

        if (showFlashSuggestion && result.flash != currentFlash.name.lowercase()) {
            val flashLabel = when (result.flash) {
                "off" -> stringResource(R.string.flash_label_off)
                "on" -> stringResource(R.string.flash_label_on)
                else -> stringResource(R.string.flash_label_auto)
            }
            Text(
                text = stringResource(R.string.scan_flash_suggestion, flashLabel),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (showEvApply && result.ev != 0.0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.scan_ev_suggestion, formatEv(result.ev)),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
                Button(
                    onClick = { onApplyEv(result.ev) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(text = stringResource(R.string.scan_apply))
                }
            }
        }
    }
}

@Composable
private fun angleText(angle: String): String = when (angle) {
    "lower" -> stringResource(R.string.scan_angle_lower)
    "higher" -> stringResource(R.string.scan_angle_higher)
    "overhead" -> stringResource(R.string.scan_angle_overhead)
    else -> stringResource(R.string.scan_angle_eye_level)
}

fun scanErrorMessageRes(code: String): Int = when (code) {
    "OFFLINE" -> R.string.scan_error_offline
    "TIMEOUT" -> R.string.scan_error_timeout
    "KEY_INVALID" -> R.string.scan_error_key_invalid
    "BAD_REQUEST" -> R.string.scan_error_bad_request
    "KEY_REJECTED" -> R.string.scan_error_key_rejected
    "MODEL_NOT_FOUND" -> R.string.scan_error_model_not_found
    "QUOTA" -> R.string.scan_error_quota
    "SERVER" -> R.string.scan_error_server
    "BLOCKED", "EMPTY", "BAD_JSON" -> R.string.scan_error_unreadable
    else -> R.string.scan_error_unknown
}
