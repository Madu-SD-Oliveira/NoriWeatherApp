package com.thebugbusters.noriweatherapp.core.designsystem.animation

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * `true` quando o usuário desligou as animações do sistema
 * (Acessibilidade › Remover animações, ou escala de animação 0).
 * Loops decorativos devem parar nesse caso (seção 10.2).
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}
