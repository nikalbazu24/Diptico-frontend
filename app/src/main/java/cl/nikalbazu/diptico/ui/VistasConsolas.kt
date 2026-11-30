@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package cl.nikalbazu.diptico.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.gestures.scrollBy
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.estado.Diptico
import cl.nikalbazu.diptico.estado.Estado
import cl.nikalbazu.diptico.estado.Teclas
import cl.nikalbazu.diptico.estado.*
import kotlin.math.abs

/*
 * Otras formas de ver las consolas (Menú › Estante › Consolas):
 *  - Al costado: una columna de consolas a la izquierda.
 *  - Rueda: las consolas giran en un arco, como un dial.
 *  - Sistemas: primero eliges la consola en un carrusel grande y luego entras a sus juegos (B vuelve).
 * Y una vista de juegos más: el Carrusel, con las carátulas en 3D.
 */

private fun colorConsola(id: String): Color = Consolas.porId(id)?.color ?: Uva
private fun nombreConsola(id: String): String = Consolas.porId(id)?.nombre ?: "Todo"
private fun cuantos(e: Estado, id: String) = if (id == "todo") e.juegos.size else e.juegosPorConsola[id].orEmpty().size

/** Distancia más corta entre dos posiciones de una lista circular (para que la rueda gire por el lado corto). */
private fun distancia(k: Int, pos: Float, n: Int): Float {
    var d = k - pos
    if (n > 1) {
        while (d > n / 2f) d -= n
        while (d < -n / 2f) d += n
    }
    return d
}

/** En la otra pantalla, en modo Sistemas: la consola elegida en grande, con lo último que jugaste en ella. */
@Composable
fun VistaSistema(e: Estado, completa: Boolean = true, conPistas: Boolean = true) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("VistaSistema") }
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val id = e.consolaSel
    val c: Consola? = Consolas.porId(id)
    val color = colorConsola(id)
    val juegos = if (id == "todo") e.juegos else e.juegosPorConsola[id].orEmpty()
    val tiempo = juegos.sumOf { e.datos[it.clave]?.tiempo ?: 0L }
    val ultimo = juegos.maxByOrNull { e.datos[it.clave]?.ultimo ?: 0L }?.takeIf { (e.datos[it.clave]?.ultimo ?: 0L) > 0 }
    val propia = e.consolasPropias[id]
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(lerp(p.fondo, color, 0.35f), p.fondo, p.fondo)))) {
        // La imagen grande propia de la consola (si la tiene), con un degradado para leer bien el texto.
        if (propia?.hero != null) {
            ImagenAnimada(android.net.Uri.parse(propia.hero), Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to p.fondo.copy(alpha = 0.92f), 0.5f to p.fondo.copy(alpha = 0.55f), 1f to Color.Transparent)))
        }
        // Un ícono gigante de la consola, de fondo.
        if (completa && propia?.hero == null) Box(Modifier.align(Alignment.CenterEnd).padding(end = esc.d(30)).graphicsLayer { alpha = 0.16f; rotationZ = -8f }) {
            IconoConsola(c, 300f, Color.Transparent)
        }
        TramaTema()
        BarraSuperior(Modifier.align(Alignment.TopStart), inicio = 32f, trabajos = e.trabajos,
            perfil = e.sesion == null, extra = {
                if (e.panel == Panel.NINGUNO && e.sesion == null) BotonRecargarJuegos(e)
            })
        Column(Modifier.align(Alignment.CenterStart).padding(start = esc.d(36), end = esc.d(36)).fillMaxWidth(if (completa) 0.62f else 0.46f)) {
            Etiqueta(if (id == "todo") "Toda tu colección" else "Consola", Coral, 12f)
            Spacer(Modifier.height(esc.d(4)))
            // El logo propio reemplaza al nombre.
            if (propia?.logo != null) ImagenAnimada(android.net.Uri.parse(propia.logo), Modifier.height(esc.d(90)).fillMaxWidth(), recortar = false)
            else Texto(c?.bonito ?: "Todos tus juegos", 38f, lineas = 2, interlineado = 42f, sombra = true)
            Spacer(Modifier.height(esc.d(10)))
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(10))) {
                Dato("${juegos.size}", if (juegos.size == 1) "juego" else "juegos")
                Dato(if (tiempo > 0) formatoTiempo(tiempo) else "0 min", "jugado")
                Dato("${juegos.count { e.datos[it.clave]?.favorito == true }}", "favoritos")
            }
            if (ultimo != null) {
                Spacer(Modifier.height(esc.d(16)))
                Row(
                    Modifier.clip(RoundedCornerShape(esc.d(16))).background(p.superficie.copy(alpha = 0.8f)).padding(esc.d(10)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Consolas.porId(ultimo.consolaId)?.let { CajaJuego(ultimo, it, escala = 0.5f) }
                    Spacer(Modifier.width(esc.d(12)))
                    Column {
                        Etiqueta("Lo último que jugaste aquí", p.tenue, 10.5f)
                        Texto(ultimo.titulo, 16f, lineas = 2)
                    }
                }
            }
        }
        if (completa && conPistas) Row(Modifier.align(Alignment.BottomStart).padding(start = esc.d(36), bottom = esc.d(22))) {
            Pistas("A" to "Entrar", "← →" to "Otra consola")
        }
    }
}

@Composable
private fun Dato(valor: String, texto: String) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    Column(
        Modifier.clip(RoundedCornerShape(esc.d(14))).background(p.superficie.copy(alpha = 0.75f)).padding(horizontal = esc.d(14), vertical = esc.d(8)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Texto(valor, 20f, lineas = 1)
        Detalle(texto, 11.5f, lineas = 1)
    }
}

