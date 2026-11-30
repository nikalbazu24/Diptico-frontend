package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.estado.Diptico.ItemGaleria
import cl.nikalbazu.diptico.ui.WIDGETS_VIVOS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Widget «Radio del tema»: la música de Díptico se calla por una hora y después vuelve sola. */
fun Diptico.callarMusicaUnaHora() {
    val hasta = System.currentTimeMillis() + 3_600_000L
    actualizar { it.copy(extra = it.extra.copy(musicaCalla = hasta)) }
    avisar("Música en silencio por una hora")
    scope.launch {
        delay(3_600_000L)
        if (estado.value.extra.musicaCalla == hasta) actualizar { it.copy(extra = it.extra.copy(musicaCalla = 0L)) }
    }
}
