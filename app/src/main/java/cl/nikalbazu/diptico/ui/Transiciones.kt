package cl.nikalbazu.diptico.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith

/**
 * Las transiciones comunes de Díptico (2.1): todas las ventanas entran y salen igual, con la misma velocidad.
 * Las duraciones pasan por [duracionMovimiento], así respetan Ajustes › Animaciones (lentas, rápidas o apagadas).
 */
object Transiciones {
    /** Abrir o cerrar una ventana: lo nuevo entra en este tiempo y lo viejo se va en un poco menos. */
    const val VISTA_MS = 220

    /** Cambio de lo que ocupa una pantalla. [ms] ya viene ajustado (0 = sin animación). */
    fun vista(ms: Int): ContentTransform =
        if (ms <= 0) EnterTransition.None togetherWith ExitTransition.None
        else (fadeIn(tween(ms)) + scaleIn(tween(ms), initialScale = 0.985f)) togetherWith fadeOut(tween((ms * 0.6f).toInt()))
}
