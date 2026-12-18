package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs

enum class Composition {
    THIRDS,
    CENTER
}

data class Box(
    val l: Double,
    val t: Double,
    val r: Double,
    val b: Double
)

enum class PlacementStatus {
    NO_SUBJECT,
    CUT_OFF,
    TOO_BIG,
    TOO_SMALL,
    ON_POINT,
    OFF_POINT
}

data class PlacementResult(
    val status: PlacementStatus,
    val hint: Hint? = null,
    val area: Double? = null,
    val cx: Double? = null,
    val cy: Double? = null,
    val tx: Double? = null,
    val ty: Double? = null,
    val dx: Double? = null,
    val dy: Double? = null
)

fun placement(box: Box?, mode: Composition = Composition.THIRDS): PlacementResult {
    if (box == null) return PlacementResult(status = PlacementStatus.NO_SUBJECT)

    val w = box.r - box.l
    val h = box.b - box.t
    val area = w * h
    val cx = (box.l + box.r) / 2.0
    val cy = (box.t + box.b) / 2.0

    val touchesEdge = box.l <= PLACEMENT_EDGE_MARGIN ||
        box.t <= PLACEMENT_EDGE_MARGIN ||
        box.r >= 1.0 - PLACEMENT_EDGE_MARGIN ||
        box.b >= 1.0 - PLACEMENT_EDGE_MARGIN
    if (touchesEdge && area > PLACEMENT_CUT_OFF_AREA) {
        return PlacementResult(
            status = PlacementStatus.CUT_OFF,
            hint = Hint.STEP_BACK,
            area = area,
            cx = cx,
            cy = cy
        )
    }
    if (area > PLACEMENT_TOO_BIG_AREA) {
        return PlacementResult(
            status = PlacementStatus.TOO_BIG,
            hint = Hint.STEP_BACK,
            area = area,
            cx = cx,
            cy = cy
        )
    }
    if (area < PLACEMENT_TOO_SMALL_AREA) {
        return PlacementResult(
            status = PlacementStatus.TOO_SMALL,
            hint = Hint.MOVE_CLOSER,
            area = area,
            cx = cx,
            cy = cy
        )
    }

    val tx: Double
    val ty: Double
    if (mode == Composition.CENTER) {
        tx = 0.5
        ty = 0.5
    } else {
        tx = if (w >= PLACEMENT_WIDE_WIDTH) 0.5 else if (cx <= 0.5) 1.0 / 3.0 else 2.0 / 3.0
        ty = if (h >= PLACEMENT_TALL_HEIGHT) 0.5 else if (cy <= 0.5) 1.0 / 3.0 else 2.0 / 3.0
    }

    val dx = tx - cx
    val dy = ty - cy
    if (abs(dx) <= PLACEMENT_ON_POINT_TOL && abs(dy) <= PLACEMENT_ON_POINT_TOL) {
        return PlacementResult(
            status = PlacementStatus.ON_POINT,
            hint = null,
            area = area,
            cx = cx,
            cy = cy,
            tx = tx,
            ty = ty,
            dx = dx,
            dy = dy
        )
    }

    val hint = if (abs(dx) >= abs(dy)) {
        if (dx > 0.0) Hint.PAN_LEFT else Hint.PAN_RIGHT
    } else {
        if (dy > 0.0) Hint.TILT_UP else Hint.TILT_DOWN
    }

    return PlacementResult(
        status = PlacementStatus.OFF_POINT,
        hint = hint,
        area = area,
        cx = cx,
        cy = cy,
        tx = tx,
        ty = ty,
        dx = dx,
        dy = dy
    )
}
