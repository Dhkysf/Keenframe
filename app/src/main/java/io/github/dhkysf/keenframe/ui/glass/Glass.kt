package io.github.dhkysf.keenframe.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

val GlassAccent = Color(0xFFFFC94D)
val GlassOnAccent = Color(0xFF141414)
val GlassTint = Color(0x990C0C10)
val GlassFallbackTint = Color(0xB30C0C10)
val GlassBorder = Color.White.copy(alpha = 0.18f)
val GlassHighlightTop = Color.White.copy(alpha = 0.08f)
val GlassSecondaryText = Color.White.copy(alpha = 0.92f)

val GlassCardShape = RoundedCornerShape(24.dp)
val GlassControlHeight = 44.dp
val GlassChipHeight = 32.dp
val GlassTouchMinSize = 48.dp

val GlassStyle = HazeStyle(
    backgroundColor = Color.Black,
    tint = HazeTint(GlassTint),
    blurRadius = 20.dp,
    noiseFactor = 0.05f,
    fallbackTint = HazeTint(GlassFallbackTint)
)

fun Modifier.glass(
    shape: Shape,
    hazeState: HazeState?,
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp
): Modifier = this
    .clip(shape)
    .then(
        if (hazeState != null) {
            Modifier.hazeEffect(state = hazeState, style = GlassStyle)
        } else {
            Modifier.background(GlassFallbackTint)
        }
    )
    .background(Brush.verticalGradient(0f to GlassHighlightTop, 0.5f to Color.Transparent))
    .border(borderWidth, borderColor, shape)

@Composable
fun GlassPill(
    text: String,
    contentDescription: String,
    hazeState: HazeState?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textColor: Color = Color.White,
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = GlassTouchMinSize, minHeight = GlassTouchMinSize)
            .semantics { this.contentDescription = contentDescription }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(GlassControlHeight)
                .glass(CircleShape, hazeState, borderColor, borderWidth)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun GlassIconButton(
    contentDescription: String,
    hazeState: HazeState?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = GlassTouchMinSize, minHeight = GlassTouchMinSize)
            .semantics { this.contentDescription = contentDescription }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(GlassControlHeight)
                .glass(CircleShape, hazeState),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun GlassChip(
    text: String,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    textColor: Color = Color.White,
    onClick: (() -> Unit)? = null
) {
    GlassChip(
        hazeState = hazeState,
        modifier = modifier,
        contentDescription = contentDescription,
        onClick = onClick
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun GlassChip(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val visual: @Composable (Modifier) -> Unit = { m ->
        Box(
            modifier = m
                .heightIn(min = GlassChipHeight)
                .glass(CircleShape, hazeState)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
    if (onClick != null) {
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = GlassTouchMinSize, minHeight = GlassTouchMinSize)
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    }
                )
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            visual(Modifier)
        }
    } else {
        visual(modifier)
    }
}

@Composable
fun GlassCapsule(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Box(
        modifier = modifier.height(GlassTouchMinSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = 2.dp)
                .glass(CircleShape, hazeState)
        )
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun GlassSnackbar(
    data: SnackbarData,
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), hazeState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = data.visuals.message,
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        val actionLabel = data.visuals.actionLabel
        if (actionLabel != null) {
            TextButton(
                onClick = { data.performAction() },
                modifier = Modifier.defaultMinSize(minWidth = GlassTouchMinSize, minHeight = GlassTouchMinSize)
            ) {
                Text(
                    text = actionLabel,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
