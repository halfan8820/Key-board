package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomKeyEntity
import com.example.hid.HidModifiers
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.accentForKey

/**
 * Full-bleed tactile mechanical keycap surface.
 * Sends keyDown immediately on press and guarantees keyUp on release, cancel, or disposal.
 */
@Composable
fun GiantKeyButton(
    keyItem: CustomKeyEntity,
    isConnected: Boolean,
    isFocusMode: Boolean,
    onPressDown: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(keyItem.colorKey) { accentForKey(keyItem.colorKey) }
    val haptic = LocalHapticFeedback.current
    var isPressed by remember(keyItem.id) { mutableStateOf(false) }

    val latestOnPressDown by rememberUpdatedState(onPressDown)
    val latestOnRelease by rememberUpdatedState(onRelease)

    // Safety net: never leave a key stuck held down if this page leaves composition
    DisposableEffect(keyItem.id) {
        onDispose {
            if (isPressed) {
                isPressed = false
                latestOnRelease()
            }
        }
    }

    val pressOffset: Dp by animateDpAsState(
        targetValue = if (isPressed) 10.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isPressed) Spring.StiffnessHigh else Spring.StiffnessMedium
        ),
        label = "key_offset"
    )
    val scale: Float by animateFloatAsState(
        targetValue = if (isPressed) 0.988f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "key_scale"
    )
    val borderColor: Color by animateColorAsState(
        targetValue = if (isPressed) accent.glow else accent.primary.copy(alpha = 0.58f),
        animationSpec = tween(durationMillis = if (isPressed) 40 else 160),
        label = "key_border"
    )
    val ledAlpha: Float by animateFloatAsState(
        targetValue = if (isPressed) 1f else if (isConnected) 0.85f else 0.4f,
        animationSpec = tween(durationMillis = 80),
        label = "key_led_alpha"
    )

    val cornerRadius = if (isFocusMode) 36.dp else 32.dp
    val modifierTokens = remember(keyItem.modifiers) { HidModifiers.format(keyItem.modifiers) }
    val cdText = "${keyItem.label}, ${keyItem.comboText}"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = cdText
            }
            .testTag("giant_key_button_${keyItem.id}")
            .pointerInput(keyItem.id) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnPressDown()
                        try {
                            tryAwaitRelease()
                        } finally {
                            isPressed = false
                            latestOnRelease()
                        }
                    }
                )
            }
    ) {
        val shortestSide = min(maxWidth, maxHeight)
        val labelLen = keyItem.label.length.coerceAtLeast(1)
        val computedFontSize = when {
            labelLen == 1 -> (shortestSide.value * 0.42f).coerceIn(88f, 210f)
            labelLen <= 3 -> (shortestSide.value * 0.28f).coerceIn(64f, 150f)
            labelLen <= 5 -> (shortestSide.value * 0.19f).coerceIn(46f, 110f)
            else -> (shortestSide.value * 0.14f).coerceIn(34f, 76f)
        }.sp

        // 3D Keycap Skirt / Base Well
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(accent.skirt)
                .border(
                    width = 1.dp,
                    color = accent.primary.copy(alpha = if (isPressed) 0.45f else 0.22f),
                    shape = RoundedCornerShape(cornerRadius)
                )
        )

        // Raised Keycap Top Cap (depresses physically on tap)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 12.dp)
                .offset(y = pressOffset)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            if (isPressed) accent.primary.copy(alpha = 0.28f) else accent.surfaceTop,
                            accent.surfaceBottom
                        )
                    )
                )
                .drawBehind {
                    // Radial studio backlight flash when pressed
                    val glowRadius = size.maxDimension * if (isPressed) 0.72f else 0.56f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.primary.copy(alpha = if (isPressed) 0.34f else 0.11f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.46f),
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = Offset(size.width * 0.5f, size.height * 0.46f)
                    )

                    // Subtle recessed inner keycap dish outline
                    val inset = 14.dp.toPx()
                    val r = (cornerRadius - 10.dp).toPx().coerceAtLeast(8f)
                    drawRoundRect(
                        color = if (isPressed) {
                            accent.glow.copy(alpha = 0.30f)
                        } else {
                            Color.White.copy(alpha = 0.045f)
                        },
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Top subtle specular rim highlight
                    drawLine(
                        color = accent.glow.copy(alpha = if (isPressed) 0.9f else 0.38f),
                        start = Offset(size.width * 0.18f, 1.5.dp.toPx()),
                        end = Offset(size.width * 0.82f, 1.5.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                .border(
                    width = if (isPressed) 2.5.dp else 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Keycap LED Strip & Modifiers Row
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isPressed) 84.dp else 56.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                color = if (isPressed) accent.glow else accent.primary.copy(alpha = ledAlpha)
                            )
                    )

                    if (modifierTokens.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            modifierTokens.forEach { mod ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.primary.copy(alpha = if (isPressed) 0.38f else 0.18f),
                                    border = BorderStroke(
                                        1.dp,
                                        accent.primary.copy(alpha = if (isPressed) 0.95f else 0.55f)
                                    )
                                ) {
                                    Text(
                                        text = mod,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isPressed) StudioTextPrimary else accent.glow,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(26.dp))
                    }
                }

                // Monumental Center Key Legend
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = keyItem.label,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = computedFontSize,
                        lineHeight = computedFontSize * 1.02f,
                        letterSpacing = if (labelLen == 1) (-2).sp else (-0.8).sp,
                        color = if (isPressed) Color.White else StudioTextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Text(
                            text = keyItem.comboText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            letterSpacing = 1.2.sp,
                            color = if (isPressed) accent.glow else StudioTextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    if (keyItem.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = keyItem.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = StudioTextSecondary.copy(alpha = if (isPressed) 0.95f else 0.72f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom Telemetry Stamp inside Keycap
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPressed) {
                            stringResource(R.string.hint_key_active)
                        } else {
                            stringResource(R.string.hint_tap_anywhere)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPressed) accent.glow else StudioTextMuted
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (keyItem.pressCount > 0) {
                            Text(
                                text = "×${keyItem.pressCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.primary.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = keyItem.hexSignature,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextMuted
                        )
                    }
                }
            }
        }
    }
}
