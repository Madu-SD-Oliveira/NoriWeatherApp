package com.thebugbusters.noriweatherapp.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween

/** Tokens de movimento do design system. Animar apenas transform e opacidade/cor. */
object NoriMotion {
    val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    const val STATE_CHANGE_MILLIS = 150
    const val SURFACE_ENTER_MILLIS = 280
    const val SURFACE_EXIT_MILLIS = 180

    fun <T> stateChange(): FiniteAnimationSpec<T> = tween(STATE_CHANGE_MILLIS, easing = EaseOut)

    fun <T> surfaceEnter(): FiniteAnimationSpec<T> =
        tween(SURFACE_ENTER_MILLIS, easing = EmphasizedDecelerate)

    fun <T> surfaceExit(): FiniteAnimationSpec<T> =
        tween(SURFACE_EXIT_MILLIS, easing = EmphasizedAccelerate)
}
