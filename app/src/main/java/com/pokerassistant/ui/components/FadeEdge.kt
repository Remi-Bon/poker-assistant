package com.pokerassistant.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val FadeHeight = 24.dp

/** Fades the bottom [height] of this area to transparent, so scrolled content melts away instead of being cut. */
fun Modifier.fadeBottomEdge(height: Dp = FadeHeight): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val h = height.toPx().coerceAtMost(size.height)
        drawRect(
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - h, endY = size.height),
            topLeft = Offset(0f, size.height - h),
            size = Size(size.width, h),
            blendMode = BlendMode.DstIn,
        )
    }

/** Vertical scroll with a faded bottom edge; the matching end padding lets the last item scroll fully clear of the fade. */
fun Modifier.fadingVerticalScroll(state: ScrollState, height: Dp = FadeHeight): Modifier =
    fadeBottomEdge(height).verticalScroll(state).padding(bottom = height)
