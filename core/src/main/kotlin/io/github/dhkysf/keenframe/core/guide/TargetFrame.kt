package io.github.dhkysf.keenframe.core.guide

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

data class AngularTarget(
    val yawDeg: Double,
    val pitchDeg: Double,
    val halfDeg: Double
)

data class TargetGuide(
    val cx: Double,
    val cy: Double,
    val size: Double,
    val zoomNeeded: Double,
    val zoomTarget: Double,
    val hint: Hint?,
    val aligned: Boolean
)

private fun degToRad(deg: Double): Double = deg * PI / 180.0
private fun radToDeg(rad: Double): Double = rad * 180.0 / PI

fun squareBox(l: Double, t: Double, r: Double, b: Double): Box {
    val s = max(r - l, b - t).coerceIn(TARGET_MIN_BOX, TARGET_MAX_BOX)
    val half = s / 2.0
    val cx = ((l + r) / 2.0).coerceIn(half, 1.0 - half)
    val cy = ((t + b) / 2.0).coerceIn(half, 1.0 - half)
    return Box(cx - half, cy - half, cx + half, cy + half)
}

fun frameFromSubject(
    subject: Box,
    mode: Composition,
    fill: Double = SUBJECT_FILL
): Box {
    val w = subject.r - subject.l
    val h = subject.b - subject.t
    val cx = (subject.l + subject.r) / 2.0
    val cy = (subject.t + subject.b) / 2.0
    val f = min(max(w, h) / fill, 1.0)
    val (tx, ty) = when (mode) {
        Composition.CENTER -> 0.5 to 0.5
        Composition.THIRDS -> (if (cx <= 0.5) 1.0 / 3.0 else 2.0 / 3.0) to
            (if (cy <= 0.5) 1.0 / 3.0 else 2.0 / 3.0)
    }
    val l = cx - tx * f
    val t = cy - ty * f
    return Box(l = l, t = t, r = l + f, b = t + f)
}

fun targetFromBox(
    box: Box,
    hfov1Deg: Double,
    vfov1Deg: Double,
    zoom: Double
): AngularTarget {
    val th = tan(degToRad(hfov1Deg) / 2.0) / zoom
    val tv = tan(degToRad(vfov1Deg) / 2.0) / zoom
    val ex = (box.l + box.r) / 2.0 - 0.5
    val ey = (box.t + box.b) / 2.0 - 0.5
    val s = max(box.r - box.l, box.b - box.t)
    return AngularTarget(
        yawDeg = radToDeg(atan(ex * 2.0 * th)),
        pitchDeg = radToDeg(atan(ey * 2.0 * tv)),
        halfDeg = radToDeg(atan(s * th))
    )
}

fun AngularTarget.track(
    turnRightDeg: Double,
    tiltDownDeg: Double
): AngularTarget = copy(
    yawDeg = yawDeg - turnRightDeg,
    pitchDeg = pitchDeg - tiltDownDeg
)

fun guideToTarget(
    target: AngularTarget,
    hfov1Deg: Double,
    vfov1Deg: Double,
    zoom: Double,
    zoomMin: Double,
    zoomMax: Double
): TargetGuide {
    val tanHalfH1 = tan(degToRad(hfov1Deg) / 2.0)
    val tanHalfV1 = tan(degToRad(vfov1Deg) / 2.0)
    val th = tanHalfH1 / zoom
    val tv = tanHalfV1 / zoom

    val cx = 0.5 + tan(degToRad(target.yawDeg)) / (2.0 * th)
    val cy = 0.5 + tan(degToRad(target.pitchDeg)) / (2.0 * tv)
    val size = tan(degToRad(target.halfDeg)) / th

    val zoomNeeded = tanHalfH1 / tan(degToRad(target.halfDeg))
    val zoomTarget = zoomNeeded.coerceIn(zoomMin, zoomMax)

    val ex = cx - 0.5
    val ey = cy - 0.5
    val posOk = abs(ex) <= TARGET_POS_TOL && abs(ey) <= TARGET_POS_TOL
    val zoomOk = abs(zoom / zoomTarget - 1.0) <= TARGET_ZOOM_TOL

    val hint = when {
        !posOk -> if (abs(ex) >= abs(ey)) {
            if (ex > 0.0) Hint.PAN_RIGHT else Hint.PAN_LEFT
        } else {
            if (ey > 0.0) Hint.TILT_DOWN else Hint.TILT_UP
        }
        !zoomOk -> if (zoomTarget > zoom) Hint.ZOOM_IN else Hint.ZOOM_OUT
        zoomNeeded > zoomMax * TARGET_MOVE_CLOSER_FACTOR -> Hint.MOVE_CLOSER
        else -> null
    }

    return TargetGuide(
        cx = cx,
        cy = cy,
        size = size,
        zoomNeeded = zoomNeeded,
        zoomTarget = zoomTarget,
        hint = hint,
        aligned = hint == null
    )
}

fun TargetGuide.asPlacement(): PlacementResult = PlacementResult(
    status = if (aligned) PlacementStatus.ON_POINT else PlacementStatus.OFF_POINT,
    hint = hint
)

fun targetExpired(ageMs: Long, target: AngularTarget): Boolean =
    ageMs > TARGET_EXPIRY_MS ||
        abs(target.yawDeg) > TARGET_MAX_ANGLE_DEG ||
        abs(target.pitchDeg) > TARGET_MAX_ANGLE_DEG
