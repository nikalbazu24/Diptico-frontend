package cl.nikalbazu.diptico.ui

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import cl.nikalbazu.diptico.BuildConfig
import cl.nikalbazu.diptico.R
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Pliego · la nueva generación de Díptico (rama experimental/diptico-reimagined, app «Díptico Nueva»).
 * Boceto aprobado por Nicolás el 14 dic 2026: tercera versión, letra «Consola» (Unbounded + Onest).
 *
 * Regla de la dirección: nada se parte entre las dos pantallas. Arriba va el ESCENARIO (el juego elegido: arte, datos y
 * carátula) y abajo la MESA (secciones, estante, acciones y DIPPO). Con una pantalla, el escenario ocupa la parte de
 * arriba y la mesa la de abajo. Todo es rectangular con esquinas apenas suavizadas; un solo acento, sacado del juego.
 *
 * Es una capa de presentación: la biblioteca, la selección, el lanzador y los paneles siguen siendo los de siempre
 * (estado/Diptico.kt). El mando de esta capa está en Teclas.pliego().
 */

/** ¿Se dibuja Pliego? Solo en la app experimental y en el inicio de siempre (sin partida ni Tu espacio). */
fun pliegoActivo(e: Estado): Boolean = (BuildConfig.PLIEGO || PliegoPrueba.activo) && coleccionVivaActiva(e) && e.inicio != "widgets"

/** Solo para las pruebas: enciende Pliego en la compilación oficial (así se prueba sin otra app). */
object PliegoPrueba { @Volatile var activo = false }

// ———————————————————————————— sistema de diseño ————————————————————————————

/** Los colores fijos de Pliego. El acento cambia con cada juego ([acentoPliego]). */
object PliegoColor {
    val fondo = Color(0xFF0E0E0F)
    val texto = Color(0xFFF2F0EB)
    val tenue = Color(0xABF2F0EB)
    val apagado = Color(0x80F2F0EB)
    val linea = Color(0x1FF2F0EB)
    val borde = Color(0x99F2F0EB)
}

/** Unbounded: títulos. Onest: todo lo demás. Las dos con licencia OFL (créditos en assets/licencias/fuentes.txt). */
val LetraTitulosPliego = FontFamily(
    Font(R.font.unbounded_medium, FontWeight.Medium),
    Font(R.font.unbounded_semibold, FontWeight.SemiBold),
)
val LetraTextoPliego = FontFamily(
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_medium, FontWeight.Medium),
    Font(R.font.onest_bold, FontWeight.Bold),
)

/** Escala de letra de Pliego (en píxeles del boceto): cuatro tamaños de texto y los títulos. */
object PliegoLetra {
    const val CHICA = 22f
    const val MEDIA = 26f
    const val GRANDE = 32f
    const val TITULO = 104f
    const val TITULO_UNA = 84f
}

/** Un texto de Pliego. Los títulos van en Unbounded con el espaciado apretado del boceto. */
@Composable
fun PT(
    texto: String, px: Float, modifier: Modifier = Modifier, color: Color = PliegoColor.texto,
    peso: FontWeight = FontWeight.Normal, titulo: Boolean = false, lineas: Int = 1, traducir: Boolean = true,
) = Texto(
    texto, px, modifier, color, if (titulo) FontWeight.Medium else peso,
    if (titulo) LetraTitulosPliego else LetraTextoPliego, lineas,
    interlineado = if (titulo) px * 1.04f else px * 1.38f, espaciado = if (titulo) -px * 0.025f else null, traducir = traducir,
)

/**
 * El acento del juego elegido: el color más vivo de su arte (muestra local de 48 px, ColorUniverso), aclarado hasta
 * leerse bien sobre el fondo. Sin arte, el color de su consola.
 */
@Composable
fun acentoPliego(j: Juego?): Color {
    val ctx = LocalContext.current
    val consola = j?.let { Consolas.porId(it.consolaId)?.color } ?: Color(0xFFE0AD48)
    val leido by produceState(0L, j?.clave) {
        value = withContext(Dispatchers.IO) { j?.let { ColorUniverso.leer(ctx, it.arte ?: it.portada) } ?: 0L }
    }
    var c = if (leido != 0L) Color(leido.toInt()) else consola
    var vueltas = 0
    while (c.luminance() < 0.32f && vueltas < 8) { c = lerp(c, Color.White, 0.16f); vueltas++ }
    val animado by animateColorAsState(c, tween(duracionMovimiento(320)), label = "acento-pliego")
    return animado
}

/** Una tecla del mando como se dibuja en Pliego: un cuadrado de esquinas suaves (la principal, rellena). */
@Composable
fun TeclaPliego(letra: String, principal: Boolean = false, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val forma = RoundedCornerShape(esc.d(6))
    Box(
        modifier.height(esc.d(34)).widthIn(min = esc.d(34)).clip(forma)
            .then(if (principal) Modifier.background(PliegoColor.texto) else Modifier.border(esc.d(1.5f), PliegoColor.borde, forma))
            .padding(horizontal = esc.d(7)),
        contentAlignment = Alignment.Center,
    ) { PT(letra, 16f, color = if (principal) PliegoColor.fondo else PliegoColor.texto, peso = FontWeight.Bold, traducir = false) }
}

/** La marca de DIPPO en Pliego: la cabeza y cuatro tentáculos, en líneas. */
@Composable
fun MarcaDippoPliego(tam: Float, color: Color) {
    val esc = LocalEscala.current
    androidx.compose.foundation.Canvas(Modifier.size(esc.d(tam))) {
        val k = size.width / 100f
        val trazo = androidx.compose.ui.graphics.drawscope.Stroke(width = 8f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val cabeza = androidx.compose.ui.graphics.Path().apply {
            moveTo(22f * k, 52f * k)
            arcTo(androidx.compose.ui.geometry.Rect(22f * k, 24f * k, 78f * k, 80f * k), 180f, 180f, false)
            lineTo(78f * k, 58f * k); lineTo(22f * k, 58f * k); close()
        }
        drawPath(cabeza, color, style = trazo)
        listOf(38f, 62f).forEach { x -> drawLine(color, androidx.compose.ui.geometry.Offset(x * k, 44f * k), androidx.compose.ui.geometry.Offset(x * k, 48f * k), 8f * k, androidx.compose.ui.graphics.StrokeCap.Round) }
        listOf(28f to 82f, 43f to 86f, 57f to 86f, 72f to 82f).forEach { (x, y) ->
            drawLine(color, androidx.compose.ui.geometry.Offset(x * k, 66f * k), androidx.compose.ui.geometry.Offset(x * k, y * k), 8f * k, androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/** El nombre corto de una sección (pestaña). */
private fun nombreSeccion(id: String): String = if (id == "todo") "Todos" else Consolas.porId(id)?.nombre ?: id

/** El nombre completo de la sección en la que estás. */
private fun nombreSeccionLargo(id: String): String = if (id == "todo") "Todos tus juegos" else Consolas.porId(id)?.bonito ?: id

/** Lo que dice la línea de arriba del título: consola · año · tipo, o «Seguir jugando». */
private fun etiquetaJuego(e: Estado, j: Juego): String {
    val c = Consolas.porId(j.consolaId)?.bonito ?: ""
    val reciente = (e.datos[j.clave]?.ultimo ?: 0L) > System.currentTimeMillis() - 3L * 86_400_000L
    return if (reciente) "Seguir jugando · $c" else c
}

// ———————————————————————————— piezas comunes ————————————————————————————

/** Tu foto (o tu inicial) en un cuadrado, tu nombre y la sección; a la derecha la batería y la hora. */
@Composable
private fun CabeceraPliego(e: Estado, acento: Color, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val nombre = e.extra.perfil.apodo.ifBlank { e.nombre }.ifBlank { "Tú" }
    val foto = rememberImagen(e.extra.perfil.foto.takeIf { it.isNotBlank() }?.let(Uri::parse), 128)
    val hora = rememberHora()
    val bateria = rememberBateria()
    val cargando = rememberCargando()
    Row(modifier.fillMaxWidth().height(esc.d(48)), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.clip(RoundedCornerShape(esc.d(6))).clickable { Diptico.abrirPerfil() },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16)),
        ) {
            Box(Modifier.size(esc.d(40)).clip(RoundedCornerShape(esc.d(6))).background(acento), contentAlignment = Alignment.Center) {
                if (foto != null) Image(foto, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else PT(nombre.take(1).uppercase(), 20f, color = PliegoColor.fondo, peso = FontWeight.Bold, traducir = false)
            }
            PT(nombre, PliegoLetra.CHICA, peso = FontWeight.Medium, traducir = false)
            PT(nombreSeccionLargo(e.consolaSel), PliegoLetra.CHICA, color = PliegoColor.tenue)
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(esc.d(6))).clickable { Diptico.alternarReloj() },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(16)),
        ) {
            if (bateria in 0..100) {
                PilaDibujo(bateria, 22f, cargando)
                PT("$bateria %", PliegoLetra.CHICA, traducir = false)
            }
            PT(hora, PliegoLetra.CHICA, peso = FontWeight.Bold, traducir = false)
        }
    }
}

/** La carátula de un juego: su portada (o la imagen que Díptico tenga), con un filo de luz de 1 px. */
@Composable
fun CaratulaPliego(j: Juego, modifier: Modifier, maxLado: Int = 480) {
    val esc = LocalEscala.current
    val forma = RoundedCornerShape(esc.d(5))
    Box(modifier.clip(forma).background(Color(0xFF1A1A1A)).border(esc.d(1), Color(0x1FFFFFFF), forma)) {
        ArteJuego(j, preferirArte = false, maxLado = maxLado, modifier = Modifier.fillMaxSize())
    }
}

/** El arte del juego a sangre, con velos de tinta para que el texto se lea. Se funde al cambiar de juego. */
@Composable
private fun BoxScope.ArteEscenario(e: Estado, j: Juego, acento: Color, hastaX: Float) {
    val tinta = lerp(acento, Color.Black, 0.86f)
    Crossfade(j.clave, animationSpec = tween(duracionMovimiento(320)), label = "arte-pliego") { clave ->
        val jj = e.visibles.firstOrNull { it.clave == clave } ?: j
        ArteJuego(jj, preferirArte = true, maxLado = 1280, modifier = Modifier.fillMaxSize())
    }
    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
        0f to tinta.copy(alpha = .95f), hastaX * .55f to tinta.copy(alpha = .75f), hastaX to Color.Transparent,
    )))
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(
        0f to tinta.copy(alpha = .6f), .16f to Color.Transparent, .55f to Color.Transparent, 1f to tinta.copy(alpha = .85f),
    )))
}

/** El bloque de abajo a la izquierda del escenario: etiqueta, título, descripción y cuánto llevas. */
@Composable
private fun InfoEscenario(e: Estado, j: Juego, acento: Color, tamTitulo: Float, conResumen: Boolean, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val c = Consolas.porId(j.consolaId)
    val d = e.datos[j.clave]
    Column(modifier, verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
        PT(etiquetaJuego(e, j), PliegoLetra.CHICA, color = PliegoColor.tenue, traducir = false)
        PT(j.titulo, tamTitulo, titulo = true, lineas = 2, traducir = false)
        if (conResumen) {
            val resumen = resumenPliego(j, c?.bonito ?: "")
            if (resumen.isNotBlank()) PT(resumen, PliegoLetra.MEDIA, color = PliegoColor.tenue, lineas = 2, traducir = false,
                modifier = Modifier.padding(top = esc.d(6)).widthIn(max = esc.d(760)))
        }
        Row(Modifier.padding(top = esc.d(10)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(34))) {
            val tiempo = d?.tiempo ?: 0L
            PT(if (tiempo > 0) "${formatoTiempo(tiempo)} jugadas" else "Sin jugar todavía", PliegoLetra.CHICA)
            if ((d?.ultimo ?: 0L) > 1) PT(haceCuanto(d!!.ultimo), PliegoLetra.CHICA, color = PliegoColor.tenue)
            avancePliego(e, j)?.let { p ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(14))) {
                    Box(Modifier.width(esc.d(180)).height(esc.d(3)).background(PliegoColor.linea.copy(alpha = .3f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(p / 100f).background(acento))
                    }
                    PT("$p %", PliegoLetra.CHICA, traducir = false)
                }
            }
        }
    }
}

/** El resumen de la ficha guardada del juego (una o dos frases), sin pedir nada a internet. */
@Composable
private fun resumenPliego(j: Juego, consola: String): String {
    val ctx = LocalContext.current
    val r by produceState("", j.clave) {
        value = withContext(Dispatchers.IO) {
            runCatching { cl.nikalbazu.diptico.data.Fichas.guardada(ctx, j.titulo, consola)?.resumen }.getOrNull().orEmpty()
        }
    }
    return r.split(Regex("(?<=[.!?])\\s+")).take(2).joinToString(" ").take(200)
}

/** El avance (en %) según cuánto dura el juego, si Díptico lo sabe. */
private fun avancePliego(e: Estado, j: Juego): Int? {
    val dur = e.extra.duraciones[j.clave]?.takeIf { it.tiene && it.principal > 0f } ?: return null
    val jugado = (e.datos[j.clave]?.tiempo ?: 0L) / 3600f
    return ((jugado / dur.principal) * 100).toInt().coerceIn(0, 100).takeIf { it > 0 }
}

@Composable
private fun SinJuegosPliego(modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(esc.d(16))) {
        PT("Aún no hay juegos aquí", 64f, titulo = true, lineas = 2)
        PT("Elige tu carpeta de juegos en Ajustes › Biblioteca.", PliegoLetra.MEDIA, color = PliegoColor.tenue, lineas = 2)
    }
}

// ———————————————————————————— 1 · escenario (Thor arriba) ————————————————————————————

@Composable
fun PliegoArriba(e: Estado) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("Pliego arriba") }
    val j = e.seleccionado
    val acento = acentoPliego(j)
    LienzoBoceto(1920f, 1080f, Modifier.testTag("pliego-arriba"), fondo = PliegoColor.fondo, zoom = ZOOM_PLIEGO_ARRIBA) {
        val esc = LocalEscala.current
        if (j != null) ArteEscenario(e, j, acento, hastaX = .62f)
        Column(Modifier.fillMaxSize().padding(horizontal = esc.d(80), vertical = esc.d(44))) {
            CabeceraPliego(e, acento)
            Spacer(Modifier.weight(1f))
            if (j == null) { SinJuegosPliego(); return@Column }
            Row(Modifier.fillMaxWidth().padding(bottom = esc.d(36)), verticalAlignment = Alignment.Bottom) {
                InfoEscenario(e, j, acento, PliegoLetra.TITULO, conResumen = true, modifier = Modifier.weight(1f).padding(end = esc.d(80)))
                CaratulaPliego(j, Modifier.size(esc.d(360), esc.d(480)).testTag("pliego-caratula"))
            }
        }
    }
}

// ———————————————————————————— 2 · mesa (Thor abajo) ————————————————————————————

/** L1 · las secciones (consolas) · R1 y, a la derecha, en cuál vas. */
@Composable
private fun RielPliego(e: Estado, acento: Color, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val ids = e.pestanas
    val sel = ids.indexOf(e.consolaSel).coerceAtLeast(0)
    val lista = rememberLazyListState()
    LaunchedEffect(sel) { lista.animateScrollToItem((sel - 2).coerceAtLeast(0)) }
    Row(modifier.fillMaxWidth().height(esc.d(64)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(20))) {
        TeclaPliego("L1", modifier = Modifier.clickable { Diptico.cambiarConsola(-1) })
        LazyRow(Modifier.weight(1f).fillMaxHeight(), state = lista, horizontalArrangement = Arrangement.spacedBy(esc.d(32)),
            verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(ids, key = { _, id -> id }) { i, id -> PestanaPliego(id, i == sel, acento) }
        }
        TeclaPliego("R1", modifier = Modifier.clickable { Diptico.cambiarConsola(1) })
        if (e.visibles.isNotEmpty()) PT("${"%02d".format(e.indiceSel + 1)} / ${"%02d".format(e.visibles.size)}", PliegoLetra.CHICA,
            color = PliegoColor.tenue, traducir = false)
    }
}

@Composable
private fun PestanaPliego(id: String, elegida: Boolean, acento: Color) {
    val esc = LocalEscala.current
    Column(Modifier.fillMaxHeight().width(androidx.compose.foundation.layout.IntrinsicSize.Max).clickable { Diptico.elegirConsola(id) },
        verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(esc.d(7)))
        PT(nombreSeccion(id), PliegoLetra.CHICA, color = if (elegida) PliegoColor.texto else PliegoColor.apagado,
            peso = if (elegida) FontWeight.Medium else FontWeight.Normal, traducir = id == "todo")
        Box(Modifier.padding(top = esc.d(10)).height(esc.d(3)).fillMaxWidth().background(if (elegida) acento else Color.Transparent))
    }
}

/**
 * El estante: las carátulas en fila, la elegida un poco más grande y levantada, con la marca del acento debajo.
 * Empieza en el margen y avanza como en una consola: la elegida queda segunda (salvo la primera).
 */
@Composable
private fun EstantePliego(e: Estado, acento: Color, ancho: Float, alto: Float, margen: Float, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val lista = rememberLazyListState()
    val sel = e.indiceSel
    LaunchedEffect(sel, e.consolaSel) { if (sel >= 0) lista.animateScrollToItem((sel - 1).coerceAtLeast(0)) }
    val acentoActual by rememberUpdatedState(acento)
    LazyRow(
        modifier.fillMaxWidth().testTag("pliego-estante"), state = lista,
        contentPadding = PaddingValues(start = esc.d(margen), end = esc.d(margen), top = esc.d(alto * .08f)),
        horizontalArrangement = Arrangement.spacedBy(esc.d(30)), verticalAlignment = Alignment.Bottom,
    ) {
        itemsIndexed(e.visibles, key = { _, j -> j.clave }) { i, j -> CeldaPliego(j, i == sel, ancho, alto) { acentoActual } }
    }
}

/** Cada celda recibe solo su juego y si está elegida: al mover la selección se redibujan dos. */
@Composable
private fun CeldaPliego(j: Juego, elegida: Boolean, ancho: Float, alto: Float, acento: () -> Color) {
    val esc = LocalEscala.current
    val mov = LocalMovimiento.current
    val t by animateFloatAsState(if (elegida) 1f else 0f, tween(if (mov) 220 else 0), label = "celda-pliego")
    val marca by animateDpAsState(if (elegida) esc.d(ancho * .5f) else esc.d(0), tween(if (mov) 200 else 0), label = "marca-pliego")
    Column(
        Modifier.clickable { if (elegida) Diptico.jugar() else Diptico.elegirJuego(j.clave) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CaratulaPliego(j, Modifier.size(esc.d(ancho), esc.d(alto)).graphicsLayer {
            val s = 1f + 0.1f * t
            scaleX = s; scaleY = s
            translationY = -14f * t * esc.factor * density
            alpha = 0.5f + 0.5f * t
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
        }, maxLado = 360)
        Box(Modifier.padding(top = esc.d(10)).width(marca).height(esc.d(4)).background(acento()))
    }
}

/** A Jugar · X Ficha · Y Favorito · ☰ Menú: cada una también se toca. */
@Composable
private fun AccionesPliego(e: Estado, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    val j = e.seleccionado
    val favorito = j?.let { e.datos[it.clave]?.favorito } == true
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(40))) {
        AccionPliego("A", "Jugar", principal = true) { Diptico.jugar() }
        AccionPliego("X", "Ficha") { Diptico.abrirFicha() }
        AccionPliego("Y", if (favorito) "Quitar de favoritos" else "Favorito") { j?.let { Diptico.alternarFavorito(it.clave) } }
        AccionPliego("☰", "Menú") { Diptico.abrirMenu() }
    }
}

@Composable
private fun AccionPliego(tecla: String, texto: String, principal: Boolean = false, accion: () -> Unit) {
    val esc = LocalEscala.current
    Row(Modifier.clip(RoundedCornerShape(esc.d(6))).clickable(onClick = accion).padding(vertical = esc.d(6)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(12))) {
        TeclaPliego(tecla, principal)
        PT(texto, 24f)
    }
}

/** DIPPO en una línea: su marca, su nombre y lo que tiene para decirte. Tocar lo abre. */
@Composable
private fun LineaDippoPliego(e: Estado, acento: Color, modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Row(modifier.clip(RoundedCornerShape(esc.d(6))).clickable { Diptico.abrirAsistente() }.padding(vertical = esc.d(6)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(esc.d(18))) {
        MarcaDippoPliego(40f, acento)
        PT("DIPPO", PliegoLetra.CHICA, peso = FontWeight.Bold, traducir = false)
        PT(fraseDippo(e, e.seleccionado), PliegoLetra.CHICA, color = PliegoColor.tenue, lineas = 2, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun Linea(modifier: Modifier = Modifier) {
    val esc = LocalEscala.current
    Box(modifier.fillMaxWidth().height(esc.d(1)).background(PliegoColor.linea))
}

@Composable
fun PliegoAbajo(e: Estado) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("Pliego abajo") }
    val j = e.seleccionado
    val acento = acentoPliego(j)
    LienzoBoceto(1240f, 1080f, Modifier.testTag("pliego-abajo"), fondo = PliegoColor.fondo, zoom = ZOOM_PLIEGO_ABAJO) {
        val esc = LocalEscala.current
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to lerp(acento, PliegoColor.fondo, .9f), .4f to PliegoColor.fondo)))
        Column(Modifier.fillMaxSize().padding(vertical = esc.d(20))) {
            RielPliego(e, acento, Modifier.padding(horizontal = esc.d(64)))
            Linea()
            if (j == null) {
                SinJuegosPliego(Modifier.padding(esc.d(64)))
                return@Column
            }
            EstantePliego(e, acento, ancho = 250f, alto = 333f, margen = 64f, modifier = Modifier.padding(top = esc.d(30)))
            PT(j.titulo, PliegoLetra.MEDIA, peso = FontWeight.Medium, traducir = false, modifier = Modifier.padding(start = esc.d(64), top = esc.d(14)))
            Spacer(Modifier.weight(1f))
            Column(Modifier.padding(horizontal = esc.d(64)), verticalArrangement = Arrangement.spacedBy(esc.d(24))) {
                Linea()
                AccionesPliego(e)
                Linea()
                LineaDippoPliego(e, acento)
                PT("◀ ▶ Recorrer  ·  L1 R1 Sección  ·  B Primera sección", PliegoLetra.CHICA, color = PliegoColor.tenue,
                    modifier = Modifier.padding(top = esc.d(8)))
            }
        }
    }
}

// ———————————————————————————— 3 · una pantalla (Odin, teléfono, tele) ————————————————————————————

@Composable
fun PliegoUnica(e: Estado) {
    androidx.compose.runtime.SideEffect { cl.nikalbazu.diptico.estado.Fluidez.contar("Pliego única") }
    val j = e.seleccionado
    val acento = acentoPliego(j)
    LienzoBoceto(1920f, 1080f, Modifier.testTag("pliego-unica"), fondo = PliegoColor.fondo, zoom = ZOOM_PLIEGO_UNA) {
        val esc = LocalEscala.current
        Column(Modifier.fillMaxSize()) {
            // El escenario: arriba, algo más de la mitad.
            Box(Modifier.fillMaxWidth().weight(0.56f)) {
                if (j != null) ArteEscenario(e, j, acento, hastaX = .58f)
                Column(Modifier.fillMaxSize().padding(horizontal = esc.d(72), vertical = esc.d(36))) {
                    CabeceraPliego(e, acento)
                    Spacer(Modifier.weight(1f))
                    if (j == null) SinJuegosPliego()
                    else InfoEscenario(e, j, acento, PliegoLetra.TITULO_UNA, conResumen = false, modifier = Modifier.fillMaxWidth(.62f))
                }
            }
            // La mesa: secciones, estante y la fila de acciones con DIPPO.
            Column(Modifier.fillMaxWidth().weight(0.44f)) {
                RielPliego(e, acento, Modifier.padding(horizontal = esc.d(72)))
                Linea()
                if (j != null) EstantePliego(e, acento, ancho = 150f, alto = 200f, margen = 72f,
                    modifier = Modifier.weight(1f).padding(top = esc.d(10)))
                else Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth().padding(horizontal = esc.d(72), vertical = esc.d(18)), verticalAlignment = Alignment.CenterVertically) {
                    AccionesPliego(e)
                    Spacer(Modifier.width(esc.d(40)))
                    LineaDippoPliego(e, acento, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Zoom de cada pantalla en Pliego (la de abajo de la Thor es la más chica). */
const val ZOOM_PLIEGO_ARRIBA = 1.15f
const val ZOOM_PLIEGO_ABAJO = 1.2f
const val ZOOM_PLIEGO_UNA = 1.1f
