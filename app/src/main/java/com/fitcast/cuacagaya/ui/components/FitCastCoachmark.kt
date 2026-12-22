package com.fitcast.cuacagaya.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme

enum class CoachmarkTarget {
    LOCATION_PILL,
    TOPBAR_ACTIONS,
    NAV_HOME,
    NAV_STUDIO,
    NAV_WARDROBE,
    NAV_LAUNDRY
}

data class CoachmarkStep(
    val target: CoachmarkTarget,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int
)

val DefaultFitCastCoachmarkSteps: List<CoachmarkStep> = listOf(
    CoachmarkStep(
        target = CoachmarkTarget.LOCATION_PILL,
        titleRes = R.string.tour_step_location_title,
        descriptionRes = R.string.tour_step_location_desc
    ),
    CoachmarkStep(
        target = CoachmarkTarget.TOPBAR_ACTIONS,
        titleRes = R.string.tour_step_topbar_title,
        descriptionRes = R.string.tour_step_topbar_desc
    ),
    CoachmarkStep(
        target = CoachmarkTarget.NAV_HOME,
        titleRes = R.string.tour_step_home_title,
        descriptionRes = R.string.tour_step_home_desc
    ),
    CoachmarkStep(
        target = CoachmarkTarget.NAV_STUDIO,
        titleRes = R.string.tour_step_studio_title,
        descriptionRes = R.string.tour_step_studio_desc
    ),
    CoachmarkStep(
        target = CoachmarkTarget.NAV_WARDROBE,
        titleRes = R.string.tour_step_wardrobe_title,
        descriptionRes = R.string.tour_step_wardrobe_desc
    ),
    CoachmarkStep(
        target = CoachmarkTarget.NAV_LAUNDRY,
        titleRes = R.string.tour_step_laundry_title,
        descriptionRes = R.string.tour_step_laundry_desc
    )
)

val LocalCoachmarkRegistry = compositionLocalOf<SnapshotStateMap<CoachmarkTarget, Rect>?> { null }

fun Modifier.coachmarkTarget(target: CoachmarkTarget): Modifier = composed {
    val registry = LocalCoachmarkRegistry.current
    if (registry == null) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            val bounds = coords.boundsInRoot()
            if (bounds.width > 0f && bounds.height > 0f) {
                registry[target] = bounds
            }
        }
    }
}

/**
 * Interactive spotlight walkthrough overlay (Gojek-style coachmark) that highlights
 * real buttons and navigation tabs on screen after sign-in.
 */
@Composable
fun FitCastCoachmarkOverlay(
    steps: List<CoachmarkStep>,
    currentStepIndex: Int,
    targets: Map<CoachmarkTarget, Rect>,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    if (steps.isEmpty()) return
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val highlightRect = targets[step.target]
    val colors = FitCastTheme.colors
    val density = LocalDensity.current
    val spotlightPaddingPx = with(density) { 8.dp.toPx() }
    val spotlightRadiusPx = with(density) { 18.dp.toPx() }
    val strokeWidthPx = with(density) { 2.dp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val isTargetNearTop = highlightRect != null && highlightRect.center.y < screenHeightPx * 0.45f

        // Dimmed scrim with transparent spotlight hole + Volt Lime border
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.78f))
            if (highlightRect != null) {
                val left = (highlightRect.left - spotlightPaddingPx).coerceAtLeast(0f)
                val top = (highlightRect.top - spotlightPaddingPx).coerceAtLeast(0f)
                val width = (highlightRect.width + spotlightPaddingPx * 2f).coerceAtMost(size.width - left)
                val height = (highlightRect.height + spotlightPaddingPx * 2f).coerceAtMost(size.height - top)

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(spotlightRadiusPx, spotlightRadiusPx),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = colors.voltLime,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(spotlightRadiusPx, spotlightRadiusPx),
                    style = Stroke(width = strokeWidthPx)
                )
            }
        }

        // Tooltip Card positioned cleanly away from the spotlighted control
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 104.dp),
            contentAlignment = if (isTargetNearTop) Alignment.TopCenter else Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(FitCastDimens.RadiusHero),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, colors.voltLime.copy(alpha = 0.75f)),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.voltLime.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.tour_step_counter, safeIndex + 1, steps.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.voltLime,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.mutedText
                            )
                        }
                    }

                    Text(
                        text = stringResource(step.titleRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(step.descriptionRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (safeIndex > 0) {
                            FitCastSecondaryButton(
                                text = stringResource(R.string.tour_prev),
                                onClick = onPrevious
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(0.2f))
                        }
                        val isLast = safeIndex == steps.lastIndex
                        FitCastPrimaryButton(
                            text = stringResource(if (isLast) R.string.tour_finish else R.string.onboarding_next),
                            onClick = if (isLast) onFinish else onNext,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
