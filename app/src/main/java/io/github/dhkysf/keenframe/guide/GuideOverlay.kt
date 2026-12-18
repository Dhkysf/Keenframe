package io.github.dhkysf.keenframe.guide

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.camera.CameraAspectRatio
import io.github.dhkysf.keenframe.core.guide.Box
import io.github.dhkysf.keenframe.core.guide.Hint
import io.github.dhkysf.keenframe.core.guide.LevelState
import io.github.dhkysf.keenframe.core.guide.PlacementStatus
import io.github.dhkysf.keenframe.core.guide.TARGET_DIGITAL_ZOOM_NOTE
import io.github.dhkysf.keenframe.core.guide.levelRaw
import io.github.dhkysf.keenframe.ui.glass.GlassChip
import io.github.dhkysf.keenframe.ui.glass.GlassSecondaryText
import kotlinx.coroutines.delay
import java.util.Locale
import io.github.dhkysf.keenframe.core.util.formatEv
import io.github.dhkysf.keenframe.core.util.formatZoom
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private sealed interface ChipContent {
    data class HintChip(
        val hint: Hint,
        val ev: Double?,
        val zoomTarget: Double? = null,
        val isTargetHint: Boolean = false
    ) : ChipContent
    data object ReadyChip : ChipContent
}

@Composable
fun GuideOverlay(
    guideEnabled: Boolean,
    gridEnabled: Boolean,
    levelEnabled: Boolean,
    subjectEnabled: Boolean,
    aspectRatio: CameraAspectRatio,
    guideState: GuideState,
    liveGravityState: State<GravityReading?>,
    currentZoom: Float,
    hasActiveTarget: Boolean,
    targetLostSource: TargetSource?,
    draftBox: Box?,
    hazeState: HazeState?,
    onApplyEv: (Double) -> Unit,
    onApplyZoom: (Double) -> Unit,
    onClearTarget: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!guideEnabled) return

    val accentColor = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (gridEnabled) {
                val strokeWidth = 1.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.4f)
                val x1 = size.width / 3f
                val x2 = size.width * 2f / 3f
                val y1 = size.height / 3f
                val y2 = size.height * 2f / 3f
                drawLine(gridColor, Offset(x1, 0f), Offset(x1, size.height), strokeWidth)
                drawLine(gridColor, Offset(x2, 0f), Offset(x2, size.height), strokeWidth)
                drawLine(gridColor, Offset(0f, y1), Offset(size.width, y1), strokeWidth)
                drawLine(gridColor, Offset(0f, y2), Offset(size.width, y2), strokeWidth)
            }

            val levelState = guideState.level?.state
            if (levelEnabled &&
                (levelState == LevelState.LEVEL || levelState == LevelState.ALMOST || levelState == LevelState.TILTED)
            ) {
                // Use live sensor geometry for smooth drawing; state/color still come from engine
                val live = liveGravityState.value?.let { levelRaw(it.ax, it.ay, it.az) }
                val roll = live?.roll ?: guideState.rollDeg
                val orientation = live?.orientation ?: guideState.orientationDeg
                if (roll != null && orientation != null) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val halfLine = size.width * 0.20f
                    val tickLen = 10.dp.toPx()
                    val tickGap = 6.dp.toPx()
                    val strokeWidth = 2.dp.toPx()

                    rotate(degrees = -orientation.toFloat(), pivot = center) {
                        val tickColor = Color.White.copy(alpha = 0.7f)
                        drawLine(
                            color = tickColor,
                            start = Offset(center.x - halfLine - tickGap - tickLen, center.y),
                            end = Offset(center.x - halfLine - tickGap, center.y),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = tickColor,
                            start = Offset(center.x + halfLine + tickGap, center.y),
                            end = Offset(center.x + halfLine + tickGap + tickLen, center.y),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }

                    val lineColor = if (levelState == LevelState.LEVEL) accentColor else Color.White
                    rotate(degrees = -roll.toFloat(), pivot = center) {
                        drawLine(
                            color = lineColor,
                            start = Offset(center.x - halfLine, center.y),
                            end = Offset(center.x + halfLine, center.y),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            val box = guideState.subjectBox
            if (subjectEnabled && box != null) {
                val place = guideState.placement
                val boxColor = if (place.status == PlacementStatus.ON_POINT) {
                    accentColor
                } else {
                    Color.White.copy(alpha = 0.7f)
                }
                val l = (box.l * size.width).toFloat()
                val t = (box.t * size.height).toFloat()
                val r = (box.r * size.width).toFloat()
                val b = (box.b * size.height).toFloat()
                val radius = 8.dp.toPx()
                drawRoundRect(
                    color = boxColor,
                    topLeft = Offset(l, t),
                    size = Size(r - l, b - t),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = 2.dp.toPx())
                )

                val cx = place.cx
                val cy = place.cy
                val tx = place.tx
                val ty = place.ty
                if (place.status == PlacementStatus.OFF_POINT &&
                    cx != null && cy != null && tx != null && ty != null
                ) {
                    val start = Offset((cx * size.width).toFloat(), (cy * size.height).toFloat())
                    val target = Offset((tx * size.width).toFloat(), (ty * size.height).toFloat())
                    drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = start,
                        end = target,
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 4.dp.toPx(),
                        center = target
                    )
                }
            }

            if (draftBox != null) {
                val l = (draftBox.l * size.width).toFloat()
                val t = (draftBox.t * size.height).toFloat()
                val r = (draftBox.r * size.width).toFloat()
                val b = (draftBox.b * size.height).toFloat()
                drawRect(
                    color = accentColor,
                    topLeft = Offset(l, t),
                    size = Size(r - l, b - t),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            val targetGuide = guideState.targetGuide
            if (targetGuide != null) {
                val cxPx = (targetGuide.cx * size.width).toFloat()
                val cyPx = (targetGuide.cy * size.height).toFloat()
                val wPx = (targetGuide.size * size.width).toFloat()
                val hPx = (targetGuide.size * size.height).toFloat()
                val left = cxPx - wPx / 2f
                val top = cyPx - hPx / 2f
                val right = cxPx + wPx / 2f
                val bottom = cyPx + hPx / 2f
                val offScreen = right <= 0f || left >= size.width || bottom <= 0f || top >= size.height
                if (!offScreen) {
                    val stroke = if (targetGuide.aligned) {
                        Stroke(width = 3.5.dp.toPx())
                    } else {
                        Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(10.dp.toPx(), 6.dp.toPx()),
                                0f
                            )
                        )
                    }
                    clipRect {
                        drawRect(
                            color = accentColor,
                            topLeft = Offset(left, top),
                            size = Size(wPx, hPx),
                            style = stroke
                        )
                    }
                } else {
                    val margin = 24.dp.toPx()
                    val halfW = (size.width / 2f - margin).coerceAtLeast(1f)
                    val halfH = (size.height / 2f - margin).coerceAtLeast(1f)
                    val dx = cxPx - size.width / 2f
                    val dy = cyPx - size.height / 2f
                    val scale = maxOf(abs(dx) / halfW, abs(dy) / halfH).coerceAtLeast(1f)
                    val tipX = size.width / 2f + dx / scale
                    val tipY = size.height / 2f + dy / scale
                    val angle = atan2(dy, dx)
                    val arrowLen = 14.dp.toPx()
                    val arrowHalf = 7.dp.toPx()
                    val backX = tipX - arrowLen * cos(angle)
                    val backY = tipY - arrowLen * sin(angle)
                    val perpX = -sin(angle) * arrowHalf
                    val perpY = cos(angle) * arrowHalf
                    val arrowPath = Path().apply {
                        moveTo(tipX, tipY)
                        lineTo(backX + perpX, backY + perpY)
                        lineTo(backX - perpX, backY - perpY)
                        close()
                    }
                    drawPath(arrowPath, color = accentColor)
                }
                val sx = guideState.targetSubjectX
                val sy = guideState.targetSubjectY
                if (sx != null && sy != null) {
                    val sxPx = (sx * size.width).toFloat()
                    val syPx = (sy * size.height).toFloat()
                    if (sxPx.isFinite() && syPx.isFinite()) {
                        clipRect {
                            drawCircle(
                                color = accentColor,
                                radius = 5.dp.toPx(),
                                center = Offset(sxPx, syPx)
                            )
                        }
                    }
                }
            }
        }

        val desiredChip = remember(
            guideState.decision.primary,
            guideState.exposure?.ev,
            guideState.ready,
            guideState.targetGuide?.zoomTarget,
            hasActiveTarget
        ) {
            val primary = guideState.decision.primary
            when {
                primary != null -> ChipContent.HintChip(
                    hint = primary,
                    ev = guideState.exposure?.ev,
                    zoomTarget = guideState.targetGuide?.zoomTarget?.takeIf {
                        primary == Hint.ZOOM_IN || primary == Hint.ZOOM_OUT
                    },
                    isTargetHint = hasActiveTarget && primary == Hint.MOVE_CLOSER
                )
                guideState.ready -> ChipContent.ReadyChip
                else -> null
            }
        }

        val hintThrottle = remember { HintThrottle<ChipContent>(windowMs = 400L) }
        var shownChip by remember { mutableStateOf<ChipContent?>(null) }
        var throttleFlushAtMs by remember { mutableLongStateOf(0L) }
        val announcementLimiter = remember { HintAnnouncementLimiter() }
        var announcedChipText by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(desiredChip) {
            val now = SystemClock.elapsedRealtime()
            shownChip = hintThrottle.offer(desiredChip, now)
            throttleFlushAtMs = hintThrottle.nextFlushAtMs() ?: 0L
        }

        LaunchedEffect(throttleFlushAtMs) {
            val dueAt = throttleFlushAtMs
            if (dueAt <= 0L) return@LaunchedEffect
            while (true) {
                val wait = dueAt - SystemClock.elapsedRealtime()
                if (wait <= 0L) break
                delay(wait)
            }
            val now = SystemClock.elapsedRealtime()
            shownChip = hintThrottle.flushIfDue(now)
            throttleFlushAtMs = hintThrottle.nextFlushAtMs() ?: 0L
        }

        val currentChipText = if (targetLostSource == null) {
            when (val chip = shownChip) {
                is ChipContent.ReadyChip -> stringResource(R.string.hint_ready)
                is ChipContent.HintChip -> hintText(chip.hint, chip.ev, chip.zoomTarget, chip.isTargetHint)
                null -> null
            }
        } else {
            null
        }

        LaunchedEffect(currentChipText) {
            if (currentChipText.isNullOrBlank()) {
                announcementLimiter.nextAnnouncement(null, SystemClock.elapsedRealtime())
                announcedChipText = null
                return@LaunchedEffect
            }
            val immediate = announcementLimiter.nextAnnouncement(
                currentChipText,
                SystemClock.elapsedRealtime()
            )
            if (immediate != null) {
                announcedChipText = immediate
            } else {
                val wait = announcementLimiter.remainingDelayMs(SystemClock.elapsedRealtime())
                if (wait > 0L) {
                    delay(wait)
                    announcementLimiter.nextAnnouncement(
                        currentChipText,
                        SystemClock.elapsedRealtime()
                    )?.let { announcedChipText = it }
                }
            }
        }

        val topAreaModifier = if (aspectRatio == CameraAspectRatio.RATIO_9_16) {
            Modifier
                .statusBarsPadding()
                .padding(top = 64.dp)
        } else {
            Modifier.padding(top = 16.dp)
        }

        Column(
            modifier = topAreaModifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (targetLostSource != null) {
                val lostText = stringResource(
                    if (targetLostSource == TargetSource.USER) R.string.target_lost_user else R.string.target_lost_scan
                )
                GlassChip(text = lostText, hazeState = hazeState)
            } else {
                val chip = shownChip
                if (chip != null) {
                    val chipText = when (chip) {
                        is ChipContent.ReadyChip -> stringResource(R.string.hint_ready)
                        is ChipContent.HintChip -> hintText(chip.hint, chip.ev, chip.zoomTarget, chip.isTargetHint)
                    }

                    val evValue = (chip as? ChipContent.HintChip)?.ev
                    val isEvAction = chip is ChipContent.HintChip &&
                        (chip.hint == Hint.EV_UP || chip.hint == Hint.EV_DOWN) &&
                        evValue != null && evValue != 0.0
                    val zoomTarget = (chip as? ChipContent.HintChip)?.zoomTarget
                    val isZoomAction = chip is ChipContent.HintChip &&
                        (chip.hint == Hint.ZOOM_IN || chip.hint == Hint.ZOOM_OUT) &&
                        zoomTarget != null

                    GlassChip(
                        text = chipText,
                        hazeState = hazeState,
                        modifier = Modifier.semantics {
                            contentDescription = chipText
                        },
                        onClick = when {
                            isEvAction -> ({ onApplyEv(evValue!!) })
                            isZoomAction -> ({ onApplyZoom(zoomTarget!!) })
                            else -> null
                        }
                    )
                }
            }

            if (hasActiveTarget && currentZoom.toDouble() > TARGET_DIGITAL_ZOOM_NOTE) {
                Spacer(modifier = Modifier.height(6.dp))
                GlassChip(
                    text = stringResource(R.string.target_digital_zoom_note),
                    hazeState = hazeState,
                    textColor = GlassSecondaryText
                )
            }
        }

        if (hasActiveTarget) {
            val clearCd = stringResource(R.string.target_clear_frame)
            GlassChip(
                text = "✕",
                hazeState = hazeState,
                contentDescription = clearCd,
                onClick = onClearTarget,
                modifier = topAreaModifier
                    .align(Alignment.TopEnd)
                    .padding(end = 12.dp)
            )
        }

        val liveAnnouncement = announcedChipText.orEmpty()
        Box(
            modifier = Modifier
                .size(1.dp)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    if (liveAnnouncement.isNotEmpty()) {
                        contentDescription = liveAnnouncement
                    }
                }
        )
    }
}

@Composable
private fun hintText(
    hint: Hint,
    ev: Double?,
    zoomTarget: Double?,
    isTargetHint: Boolean
): String = when (hint) {
    Hint.PAN_LEFT -> stringResource(R.string.hint_pan_left)
    Hint.PAN_RIGHT -> stringResource(R.string.hint_pan_right)
    Hint.TILT_UP -> stringResource(R.string.hint_tilt_up)
    Hint.TILT_DOWN -> stringResource(R.string.hint_tilt_down)
    Hint.ROTATE_CW -> stringResource(R.string.hint_rotate_cw)
    Hint.ROTATE_CCW -> stringResource(R.string.hint_rotate_ccw)
    Hint.MOVE_CLOSER -> if (isTargetHint) {
        stringResource(R.string.hint_move_closer_max_zoom)
    } else {
        stringResource(R.string.hint_move_closer)
    }
    Hint.STEP_BACK -> stringResource(R.string.hint_step_back)
    Hint.ZOOM_IN -> if (zoomTarget != null) {
        stringResource(
            R.string.hint_zoom_in_to,
            formatZoom(zoomTarget, androidx.compose.ui.text.intl.Locale.current.platformLocale)
        )
    } else {
        stringResource(R.string.hint_zoom_in)
    }
    Hint.ZOOM_OUT -> if (zoomTarget != null) {
        stringResource(
            R.string.hint_zoom_out_to,
            formatZoom(zoomTarget, androidx.compose.ui.text.intl.Locale.current.platformLocale)
        )
    } else {
        stringResource(R.string.hint_zoom_out)
    }
    Hint.EV_UP -> stringResource(
        R.string.hint_ev_up,
        formatEv(ev ?: 0.0, androidx.compose.ui.text.intl.Locale.current.platformLocale)
    )
    Hint.EV_DOWN -> stringResource(
        R.string.hint_ev_down,
        formatEv(ev ?: 0.0, androidx.compose.ui.text.intl.Locale.current.platformLocale)
    )
}
