package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign

const val LEVEL_MIN_GRAVITY = 1.0
const val LEVEL_FLAT_PITCH_DEG = 60.0
const val LEVEL_ENTER_DEG = 1.5
const val LEVEL_EXIT_DEG = 2.0
const val LEVEL_ALMOST_DEG = 4.0
const val LOWPASS_ALPHA = 0.15

const val PLACEMENT_EDGE_MARGIN = 0.01
const val PLACEMENT_CUT_OFF_AREA = 0.15
const val PLACEMENT_TOO_BIG_AREA = 0.55
const val PLACEMENT_TOO_SMALL_AREA = 0.03
const val PLACEMENT_WIDE_WIDTH = 0.5
const val PLACEMENT_TALL_HEIGHT = 0.6
const val PLACEMENT_ON_POINT_TOL = 0.05

const val EXPOSURE_HISTOGRAM_BINS = 256
const val EXPOSURE_CLIP_BIN_START = 250
const val EXPOSURE_CRUSH_BIN_END = 5
const val EXPOSURE_CLIP_WARN = 0.02
const val EXPOSURE_CLIP_SEVERE = 0.08
const val EXPOSURE_CRUSH_WARN = 0.25
const val EXPOSURE_CRUSH_SEVERE = 0.45
const val EXPOSURE_CLIP_GUARD = 0.005
const val EXPOSURE_DARK_MEAN = 60.0
const val EXPOSURE_BRIGHT_MEAN = 195.0
const val EXPOSURE_EV_MILD = 0.7
const val EXPOSURE_EV_STRONG = 1.3

const val READY_HOLD_MS = 300L

const val SUBJECT_FACE_MIN_AREA = 0.02
const val SUBJECT_OBJECT_MIN_AREA = 0.01
const val SUBJECT_SMOOTH_ALPHA = 0.4
const val SUBJECT_HOLD_MS = 300L
const val SUBJECT_JUMP_THRESHOLD = 0.25

const val TARGET_MIN_BOX = 0.1
const val TARGET_MAX_BOX = 1.0
const val TARGET_POS_TOL = 0.03
const val TARGET_ZOOM_TOL = 0.05
const val TARGET_MOVE_CLOSER_FACTOR = 1.05
const val TARGET_EXPIRY_MS = 20_000L
const val TARGET_MAX_ANGLE_DEG = 45.0
const val TARGET_DIGITAL_ZOOM_NOTE = 2.0
const val SUBJECT_FILL = 0.4
const val GYRO_MAX_DT_SEC = 0.1

enum class Hint {
    PAN_LEFT,
    PAN_RIGHT,
    TILT_UP,
    TILT_DOWN,
    ROTATE_CW,
    ROTATE_CCW,
    MOVE_CLOSER,
    STEP_BACK,
    ZOOM_IN,
    ZOOM_OUT,
    EV_UP,
    EV_DOWN
}

internal fun roundHalfAwayFromZero(x: Double): Double {
    val rounded = sign(x) * floor(abs(x) + 0.5)
    return if (rounded == 0.0) 0.0 else rounded
}
