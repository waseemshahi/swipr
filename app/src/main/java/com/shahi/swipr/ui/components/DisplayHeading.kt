package com.shahi.swipr.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.ui.theme.SwiprTheme

/**
 * Renders headings and prominent labels using the user's selected DisplayFont.
 * Script fonts (Cookie, Caveat, Patrick Hand) scale up slightly so visual weight matches NType82.
 */
@Composable
fun DisplayHeading(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SwiprTheme.colors.textPrimary,
    baseSize: TextUnit = 22.sp,
    maxLines: Int = 1,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val displayStyle = SwiprTheme.displayStyle
    val adjustedSize = when (displayStyle.displayFont) {
        DisplayFont.COOKIE -> (baseSize.value * 1.28f).sp
        DisplayFont.CAVEAT -> (baseSize.value * 1.20f).sp
        DisplayFont.PATRICK_HAND -> (baseSize.value * 1.10f).sp
        DisplayFont.NTYPE82_HEADLINE,
        DisplayFont.NTYPE82_REGULAR -> baseSize
    }
    val letterSpacing = when (displayStyle.displayFont) {
        DisplayFont.NTYPE82_HEADLINE, DisplayFont.NTYPE82_REGULAR -> 0.8.sp
        else -> 0.2.sp
    }

    AnimatedContent(
        targetState = displayStyle.displayFont to text,
        transitionSpec = {
            if (displayStyle.reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            }
        },
        label = "displayHeading"
    ) { (_, currentText) ->
        Text(
            text = currentText,
            modifier = modifier,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = displayStyle.displayFontFamily,
                fontWeight = fontWeight,
                fontSize = adjustedSize,
                lineHeight = (adjustedSize.value * 1.2f).sp,
                letterSpacing = letterSpacing
            )
        )
    }
}

fun Modifier.pressBounce(
    interactionSource: MutableInteractionSource? = null,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val reducedMotion = SwiprTheme.displayStyle.reducedMotion
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressBounce"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
