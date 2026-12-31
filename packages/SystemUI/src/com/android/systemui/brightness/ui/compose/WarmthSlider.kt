/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.brightness.ui.compose

import android.os.SystemProperties
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.android.systemui.common.shared.colors.SystemUISliderColors
import com.android.systemui.compose.modifiers.sysuiResTag
import com.android.systemui.res.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val WARMTH_PROP = "persist.vendor.go7fl.ct"
private const val WARMTH_MAX = 32

private val SliderTrackRoundedCorner = 12.dp
private val IconPadding = 6.dp
private val ThumbTrackGapSize = 6.dp

private val IconAppearSpec = tween<Float>(durationMillis = 100, delayMillis = 33)
private val IconDisappearSpec = tween<Float>(durationMillis = 50)

private suspend fun Animatable<Float, AnimationVector1D>.appear() =
    animateTo(targetValue = 1f, animationSpec = IconAppearSpec)

private suspend fun Animatable<Float, AnimationVector1D>.disappear() =
    animateTo(targetValue = 0f, animationSpec = IconDisappearSpec)

private fun readWarmth() = SystemProperties.getInt(WARMTH_PROP, 0).coerceIn(0, WARMTH_MAX)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WarmthSliderContainer(visible: Boolean, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.accessibility_warmth)
    var value by remember { mutableIntStateOf(readWarmth()) }
    LaunchedEffect(visible) { if (visible) value = readWarmth() }
    LaunchedEffect(Unit) {
        snapshotFlow { value }
            .drop(1)
            .collect { v ->
                withContext(Dispatchers.IO) {
                    kotlin.runCatching {
                        if (SystemProperties.getInt(WARMTH_PROP, -1) != v) {
                            SystemProperties.set(WARMTH_PROP, v.toString())
                        }
                    }
                }
            }
    }
    val dims = BrightnessSliderDimensions.Default
    val colors = SystemUISliderColors.Defaults
    val interactionSource = remember { MutableInteractionSource() }
    val painter = painterResource(R.drawable.ic_device_thermostat_24)
    val iconSize = dims.iconSize
    val trackIcon: DrawScope.(Offset, Color, Float) -> Unit = { offset, color, alpha ->
        val rtl = layoutDirection == LayoutDirection.Rtl
        scale(if (rtl) -1f else 1f, 1f) {
            translate(offset.x - IconPadding.toPx() - iconSize.toSize().width, offset.y) {
                with(painter) {
                    draw(iconSize.toSize(), alpha = alpha, colorFilter = ColorFilter.tint(color))
                }
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .sysuiResTag("warmth_slider")
            .clip(RoundedCornerShape(dims.backgroundRoundedCorner))
            .background(ContainerColors.defaultContainerColor)
            .padding(
                horizontal = dims.backgroundFrameWidth,
                vertical = dims.backgroundFrameHeight,
            )
    ) {
        Slider(
            value = value.toFloat(),
            onValueChange = { value = it.toInt() },
            valueRange = 0f..WARMTH_MAX.toFloat(),
            colors = colors,
            interactionSource = interactionSource,
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = interactionSource,
                    thumbSize = DpSize(dims.thumbWidth, dims.thumbHeight),
                    colors = colors,
                )
            },
            track = { sliderState ->
                var showIconActive by remember { mutableStateOf(true) }
                val iconActiveAlpha = remember { Animatable(1f, Float.VectorConverter) }
                val iconInactiveAlpha = remember { Animatable(0f, Float.VectorConverter) }

                LaunchedEffect(showIconActive) {
                    if (showIconActive) {
                        launch { iconActiveAlpha.appear() }
                        launch { iconInactiveAlpha.disappear() }
                    } else {
                        launch { iconActiveAlpha.disappear() }
                        launch { iconInactiveAlpha.appear() }
                    }
                }

                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier =
                        Modifier.height(dims.trackHeight).drawWithContent {
                            drawContent()
                            val yOffset = size.height / 2 - iconSize.toSize().height / 2
                            val activeTrackEnd =
                                size.width * sliderState.coercedValueAsFraction -
                                    ThumbTrackGapSize.toPx()
                            val inactiveTrackStart = activeTrackEnd + ThumbTrackGapSize.toPx() * 2
                            val inactiveTrackEnd = size.width
                            val inactiveTrackWidth = inactiveTrackEnd - inactiveTrackStart
                            val fitWidth = iconSize.toSize().width + IconPadding.toPx() * 2

                            if (fitWidth < inactiveTrackWidth) {
                                showIconActive = false
                                trackIcon(
                                    Offset(inactiveTrackEnd, yOffset),
                                    colors.inactiveTickColor,
                                    iconInactiveAlpha.value,
                                )
                            } else if (fitWidth < activeTrackEnd) {
                                showIconActive = true
                                trackIcon(
                                    Offset(activeTrackEnd, yOffset),
                                    colors.activeTickColor,
                                    iconActiveAlpha.value,
                                )
                            }
                        },
                    trackCornerSize = SliderTrackRoundedCorner,
                    trackInsideCornerSize = 2.dp,
                    drawStopIndicator = null,
                    thumbTrackGapSize = ThumbTrackGapSize,
                    colors = colors,
                )
            },
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = description
                },
        )
    }
}
