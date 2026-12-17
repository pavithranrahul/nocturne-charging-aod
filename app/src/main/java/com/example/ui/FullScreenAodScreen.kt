package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.AodPreferences
import com.example.data.BatteryState
import com.example.data.ClockSnapshot
import com.example.data.WeatherState
import com.example.ui.components.MinimalistAodClock
import com.example.util.DisplayRefreshOptimizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FullScreenAodScreen(
    clock: ClockSnapshot,
    battery: BatteryState,
    preferences: AodPreferences,
    isNightRedActive: Boolean,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    weather: WeatherState = WeatherState(),
    isLockScreenMode: Boolean = false
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentOnExit by rememberUpdatedState(onExit)

    var controlsVisible by remember { mutableStateOf(false) }
    val swipeThresholdPx = with(density) { 72.dp.toPx() }
    val maxSwipePx = with(density) { 180.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }

    BackHandler(onBack = onExit)

    // Keep screen awake, hide system bars, and apply OLED night luminance
    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val params = window.attributes
                params.screenBrightness = originalBrightness
                window.attributes = params
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Request lowest display refresh rate & LTPO low frame-rate category when lowPowerDisplay is enabled
    DisposableEffect(activity, preferences.lowPowerDisplay) {
        val window = activity?.window
        val snapshot = if (window != null && preferences.lowPowerDisplay) {
            DisplayRefreshOptimizer.applyLowRefreshRate(window)
        } else {
            null
        }
        onDispose {
            if (window != null && snapshot != null) {
                DisplayRefreshOptimizer.restoreRefreshRate(window, snapshot)
            }
        }
    }

    LaunchedEffect(activity, preferences.luminance, isNightRedActive) {
        val window = activity?.window ?: return@LaunchedEffect
        val params = window.attributes
        val targetBrightness = if (isNightRedActive) {
            (preferences.luminance * 0.14f).coerceIn(0.05f, 0.18f)
        } else {
            (preferences.luminance * 0.65f).coerceIn(0.08f, 0.85f)
        }
        params.screenBrightness = targetBrightness
        window.attributes = params
    }

    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val swipeProgress = (-dragOffsetY.value / swipeThresholdPx).coerceIn(0f, 1f)
    val isSwipingUp = dragOffsetY.value < -6f

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(swipeThresholdPx, maxSwipePx) {
                var crossedThreshold = false
                detectVerticalDragGestures(
                    onDragStart = {
                        crossedThreshold = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val nextOffset = (dragOffsetY.value + dragAmount).coerceIn(-maxSwipePx, 0f)
                        scope.launch { dragOffsetY.snapTo(nextOffset) }
                        val pastThreshold = -nextOffset >= swipeThresholdPx
                        if (pastThreshold && !crossedThreshold) {
                            crossedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!pastThreshold && crossedThreshold) {
                            crossedThreshold = false
                        }
                    },
                    onDragEnd = {
                        val shouldExit = -dragOffsetY.value >= swipeThresholdPx
                        crossedThreshold = false
                        if (shouldExit) {
                            currentOnExit()
                        } else {
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        crossedThreshold = false
                        scope.launch {
                            dragOffsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { controlsVisible = !controlsVisible }
            )
            .testTag("aod_fullscreen_root")
    ) {
        MinimalistAodClock(
            clock = clock,
            battery = battery,
            preferences = preferences,
            weather = weather,
            isPreview = false,
            isNightRedActive = isNightRedActive,
            modifier = Modifier.graphicsLayer {
                translationY = dragOffsetY.value * 0.35f
                alpha = 1f - swipeProgress * 0.45f
            }
        )

        // Live tactile feedback pill while swiping up anywhere on the screen
        if (isSwipingUp) {
            val readyToRelease = swipeProgress >= 1f
            Surface(
                shape = CircleShape,
                color = if (readyToRelease) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.94f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                },
                border = BorderStroke(
                    1.dp,
                    if (readyToRelease) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 36.dp)
                    .graphicsLayer {
                        alpha = (swipeProgress * 1.4f).coerceIn(0f, 1f)
                        translationY = (1f - swipeProgress) * 28f
                    }
                    .testTag("swipe_up_feedback_pill")
            ) {
                val contentTint = if (readyToRelease) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (readyToRelease && isLockScreenMode) {
                            Icons.Rounded.NotificationsNone
                        } else {
                            Icons.Rounded.KeyboardArrowUp
                        },
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            when {
                                readyToRelease && isLockScreenMode -> R.string.action_release_peek_notifications
                                readyToRelease -> R.string.action_release_exit
                                isLockScreenMode -> R.string.action_peek_notifications
                                else -> R.string.action_exit_aod
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !isSwipingUp,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    onClick = onExit,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(if (isLockScreenMode) "peek_notifications_button" else "exit_aod_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isLockScreenMode) {
                                Icons.Rounded.NotificationsNone
                            } else {
                                Icons.Rounded.Close
                            },
                            contentDescription = stringResource(
                                if (isLockScreenMode) R.string.cd_peek_notifications else R.string.cd_exit_aod
                            ),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isLockScreenMode) R.string.action_peek_notifications else R.string.action_exit_aod
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        if (isLockScreenMode) R.string.hint_swipe_up_notifications else R.string.hint_swipe_up_exit
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
