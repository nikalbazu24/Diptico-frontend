package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * Colección viva · widgets (bocetos 7a, 7b y 7c). Cada widget toma los colores, el radio y la letra del tema.
 */

/** Los widgets de Colección viva, en el orden del boceto. (id, nombre, tamaño, qué muestra) */
val WIDGETS_CV = listOf(
    WidgetCV("continuar", "Continuar", 2, 2, "El juego que dejaste a medias"),
    WidgetCV("semana", "Tu semana", 2, 1, "Horas jugadas por día"),
    WidgetCV("dippo", "DIPPO", 2, 1, "Una idea para hoy y preguntas rápidas"),
    WidgetCV("hoy", "¿Qué juego hoy?", 1, 1, "Elige por ti según tu ánimo"),
    WidgetCV("logro", "Logro más cercano", 1, 1, "El que te falta poco"),
    WidgetCV("equipo", "Equipo", 1, 1, "Temperatura, batería y espacio"),
    WidgetCV("reloj", "Reloj", 1, 1, "La hora y la fecha en grande"),
    WidgetCV("favoritos", "Tus favoritos", 3, 1, "Repisa con tus cajas"),
    WidgetCV("extrana", "Te extraña", 1, 1, "Juegos sin tocar hace semanas"),
    WidgetCV("recuerdo", "Hace un año", 2, 1, "Lo que hacías hace un tiempo"),
)

data class WidgetCV(val id: String, val nombre: String, val an: Int, val al: Int, val detalle: String)


