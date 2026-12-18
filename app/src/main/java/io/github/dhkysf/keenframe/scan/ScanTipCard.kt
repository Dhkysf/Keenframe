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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.camera.FlashOption
import io.github.dhkysf.keenframe.core.scan.ScanOutcome
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import io.github.dhkysf.keenframe.core.util.formatEv
import io.github.dhkysf.keenframe.core.util.formatScanTitle
import io.github.dhkysf.keenframe.ui.glass.GlassAccent
import io.github.dhkysf.keenframe.ui.glass.GlassCardShape
import io.github.dhkysf.keenframe.ui.glass.GlassOnAccent
import io.github.dhkysf.keenframe.ui.glass.GlassSecondaryText
import io.github.dhkysf.keenframe.ui.glass.glass
import java.util.Locale

enum class ScanTipCardMode {
    BELOW,
    COMPACT
}

@Composable
fun ScanTipCard(
    result: ScanOutcome.Ok,
    currentFlash: FlashOption,
    showFlashSuggestion: Boolean,
    showEvSuggestion: Boolean,
    canApply: Boolean,
    mode: ScanTipCardMode,
    expanded: Boolean,
    showApplyInBelow: Boolean,
    hazeState: HazeState?,
    onToggleExpanded: () -> Unit,
    onApply: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .glass(GlassCardShape, hazeState)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatScanTitle(
                    result.subject,
                    stringResource(R.string.scan_card_fallback_title),
                    androidx.compose.ui.text.intl.Locale.current.platformLocale
                ),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = if (expanded) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onToggleExpanded,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.scan_less else R.string.scan_more),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(
                onClick = onClear,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(R.string.scan_clear), color = Color.White)
            }
        }

        if (!expanded && mode == ScanTipCardMode.COMPACT) {
            val firstTip = result.tips.firstOrNull()
            if (firstTip != null) {
                Text(
                    text = "• $firstTip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            } else if ("KEEP_FRAMING" in result.warnings) {
                Text(
                    text = stringResource(R.string.scan_keep_framing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (!expanded && mode == ScanTipCardMode.BELOW) {
            result.tips.take(2).forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
            if (canApply && showApplyInBelow) {
                ScanApplyRow(
                    result = result,
                    showEvSuggestion = showEvSuggestion,
                    canApply = true,
                    onApply = onApply
                )
            }
        } else {
            if ("LOW_CONFIDENCE" in result.warnings) {
                Text(
                    text = stringResource(R.string.scan_low_confidence),
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassSecondaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            if ("KEEP_FRAMING" in result.warnings) {
                Text(
                    text = stringResource(R.string.scan_keep_framing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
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
                color = GlassSecondaryText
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
                    color = GlassSecondaryText,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if ((showEvSuggestion && result.ev != 0.0) || canApply) {
                ScanApplyRow(
                    result = result,
                    showEvSuggestion = showEvSuggestion,
                    canApply = canApply,
                    onApply = onApply
                )
            }
        }
    }
}

@Composable
private fun ScanApplyRow(
    result: ScanOutcome.Ok,
    showEvSuggestion: Boolean,
    canApply: Boolean,
    onApply: () -> Unit
) {
    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showEvSuggestion && result.ev != 0.0) {
            Text(
                text = stringResource(
                    R.string.scan_ev_suggestion,
                    formatEv(result.ev, androidx.compose.ui.text.intl.Locale.current.platformLocale)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        if (canApply) {
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassAccent,
                    contentColor = GlassOnAccent
                ),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(R.string.scan_apply))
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

@Composable
fun scanErrorMessage(provider: ScanProvider, code: String): String = when (code) {
    "OFFLINE" -> stringResource(R.string.scan_error_offline)
    "TIMEOUT" -> stringResource(R.string.scan_error_timeout, provider.displayName)
    "KEY_INVALID" -> stringResource(R.string.scan_error_key_invalid)
    "BAD_REQUEST" -> stringResource(R.string.scan_error_bad_request)
    "KEY_REJECTED" -> stringResource(R.string.scan_error_key_rejected, provider.displayName)
    "MODEL_NOT_FOUND" -> stringResource(R.string.scan_error_model_not_found)
    "QUOTA" -> when (provider) {
        ScanProvider.GEMINI -> stringResource(R.string.scan_error_quota)
        ScanProvider.OPENROUTER -> stringResource(R.string.scan_error_quota_openrouter)
        ScanProvider.OPENAI, ScanProvider.ANTHROPIC ->
            stringResource(R.string.scan_error_quota_provider, provider.displayName)
    }
    "SERVER" -> stringResource(R.string.scan_error_server, provider.displayName)
    "BLOCKED", "EMPTY", "BAD_JSON" -> stringResource(R.string.scan_error_unreadable)
    else -> stringResource(R.string.scan_error_unknown)
}

@Composable
fun scanPrivacyNotice(provider: ScanProvider): String = when (provider) {
    ScanProvider.GEMINI -> stringResource(R.string.scan_privacy_notice)
    ScanProvider.OPENROUTER -> stringResource(R.string.scan_privacy_notice_openrouter)
    ScanProvider.OPENAI, ScanProvider.ANTHROPIC ->
        stringResource(R.string.scan_privacy_notice_provider, provider.displayName)
}
