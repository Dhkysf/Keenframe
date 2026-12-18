package io.github.dhkysf.keenframe.camera

import android.hardware.camera2.CameraMetadata
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.core.manual.formatShutter
import io.github.dhkysf.keenframe.ui.glass.GlassAccent
import io.github.dhkysf.keenframe.ui.glass.GlassCardShape
import io.github.dhkysf.keenframe.ui.glass.GlassOnAccent
import io.github.dhkysf.keenframe.ui.glass.glass
import kotlin.math.roundToInt

enum class WbPreset(
    val camera2Mode: Int,
    @StringRes val labelRes: Int,
    @StringRes val badgeRes: Int
) {
    AUTO(CameraMetadata.CONTROL_AWB_MODE_AUTO, R.string.wb_auto, R.string.wb_badge_auto),
    DAYLIGHT(CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT, R.string.wb_daylight, R.string.wb_badge_daylight),
    CLOUDY(CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, R.string.wb_cloudy, R.string.wb_badge_cloudy),
    SHADE(CameraMetadata.CONTROL_AWB_MODE_SHADE, R.string.wb_shade, R.string.wb_badge_shade),
    INCANDESCENT(CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT, R.string.wb_incandescent, R.string.wb_badge_incandescent),
    FLUORESCENT(CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT, R.string.wb_fluorescent, R.string.wb_badge_fluorescent),
    TWILIGHT(CameraMetadata.CONTROL_AWB_MODE_TWILIGHT, R.string.wb_twilight, R.string.wb_badge_twilight);

    companion object {
        fun fromCamera2Mode(mode: Int?): WbPreset? = entries.firstOrNull { it.camera2Mode == mode }
    }
}

enum class ManualTab(@StringRes val labelRes: Int) {
    ISO(R.string.manual_tab_iso),
    SHUTTER(R.string.manual_tab_shutter),
    WB(R.string.manual_tab_wb)
}

@Composable
fun ManualPanel(
    uiState: CameraUiState,
    selectedTab: ManualTab,
    hazeState: HazeState?,
    onSelectTab: (ManualTab) -> Unit,
    onSelectIso: (Int) -> Unit,
    onSelectShutter: (Long) -> Unit,
    onSelectWb: (WbPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = if (selectedTab == ManualTab.WB && uiState.wbPresets.isEmpty()) {
        ManualTab.ISO
    } else {
        selectedTab
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .glass(GlassCardShape, hazeState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ManualTab.entries.forEach { tab ->
                if (tab == ManualTab.WB && uiState.wbPresets.isEmpty()) return@forEach
                val isSelected = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            else Color.Transparent
                        )
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        when (activeTab) {
            ManualTab.ISO -> {
                val stops = uiState.isoStops
                if (stops.isNotEmpty()) {
                    val idx = stops.indexOf(uiState.manualIso).coerceAtLeast(0)
                    Text(
                        text = stringResource(R.string.manual_iso_value, stops[idx]),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (stops.size > 1) {
                        val isoSliderCd = stringResource(R.string.manual_iso_slider_cd)
                        Slider(
                            value = idx.toFloat(),
                            onValueChange = { raw ->
                                val next = raw.roundToInt().coerceIn(0, stops.lastIndex)
                                if (stops[next] != uiState.manualIso) {
                                    onSelectIso(stops[next])
                                }
                            },
                            valueRange = 0f..stops.lastIndex.toFloat(),
                            steps = stops.size - 2,
                            modifier = Modifier.semantics { contentDescription = isoSliderCd }
                        )
                    }
                    Text(
                        text = stringResource(R.string.manual_iso_help),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                }
            }

            ManualTab.SHUTTER -> {
                val stops = uiState.shutterStopsNs
                if (stops.isNotEmpty()) {
                    val idx = stops.indexOf(uiState.manualExposureNs).coerceAtLeast(0)
                    Text(
                        text = formatShutter(stops[idx]),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (stops.size > 1) {
                        val shutterSliderCd = stringResource(R.string.manual_shutter_slider_cd)
                        Slider(
                            value = idx.toFloat(),
                            onValueChange = { raw ->
                                val next = raw.roundToInt().coerceIn(0, stops.lastIndex)
                                if (stops[next] != uiState.manualExposureNs) {
                                    onSelectShutter(stops[next])
                                }
                            },
                            valueRange = 0f..stops.lastIndex.toFloat(),
                            steps = stops.size - 2,
                            modifier = Modifier.semantics { contentDescription = shutterSliderCd }
                        )
                    }
                    Text(
                        text = stringResource(R.string.manual_shutter_help),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                }
            }

            ManualTab.WB -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.wbPresets.forEach { preset ->
                        val isSelected = preset == uiState.manualWb
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) GlassAccent
                                    else Color.White.copy(alpha = 0.14f)
                                )
                                .semantics { selected = isSelected }
                                .clickable(role = Role.RadioButton) { onSelectWb(preset) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(preset.labelRes),
                                color = if (isSelected) GlassOnAccent else Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.manual_wb_help),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }
        }
    }
}
