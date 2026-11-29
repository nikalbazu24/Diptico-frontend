package cl.nikalbazu.diptico.data

import android.net.Uri

/** Un juego encontrado en la carpeta del usuario. */
data class Juego(
    /** Identificador estable: "consola/archivo". */
    val clave: String,
    val consolaId: String,
    val titulo: String,
    val archivo: String,
    /** URI del archivo dentro de la carpeta elegida (con permiso persistente). */
    val uri: Uri,
    val docId: String,
    val portada: Uri? = null,
    val arte: Uri? = null,
    /** Logo del juego (descargado), para la pantalla atenuada y el inicio. */
    val logo: Uri? = null,
    /** El juego es una carpeta (PS3, Wii U o port nativo de Switch/Switch 2), no un archivo. */
    val esCarpeta: Boolean = false,
    val variantes: List<VarianteJuego> = emptyList(),
    /** Código interno del juego (por ejemplo Title ID de 16 cifras en Switch / Switch 2) para abrir ports nativos directo. */
    val codigo: String? = null,
) {
    /** Tipo para elegir emulador: la extensión del archivo o "carpeta". */
    val tipo: String
        get() = if (esCarpeta) "carpeta" else archivo.substringAfterLast('.', "").lowercase()
}

/** Archivos alternativos conservados en la ficha de un mismo juego. */
data class VarianteJuego(val archivo: String, val uri: Uri, val docId: String, val esCarpeta: Boolean)

/** Lo que Díptico recuerda de cada juego. */
data class DatosJuego(
    /** Segundos jugados en total. */
    val tiempo: Long = 0L,
    /** "Tu próximo paso", escrito por la persona. */
    val paso: String = "",
    /** Última vez que se jugó (milisegundos). */
    val ultimo: Long = 0L,
    /** "arriba", "abajo" o null para usar el ajuste general. */
    val pantalla: String? = null,
    /** Personalización propia de este juego (vacío = lo de siempre). */
    val titulo: String? = null,
    val portada: String? = null,
    val arte: String? = null,
    val logo: String? = null,
    /** Canción que suena mientras eliges este juego. */
    val musica: String? = null,
    /** Trucos, claves y notas personales. */
    val notas: String = "",
    val favorito: Boolean = false,
    /** Emulador solo para este juego (null = el de la consola). */
    val emulador: String? = null,
    /** Veces que se jugó (sesiones de más de 15 segundos). */
    val sesiones: Int = 0,
    /** Oculto del estante (se ve con el filtro "Ocultos"). */
    val oculto: Boolean = false,
    /** Lupa: ampliar una parte de la pantalla de arriba en la de abajo mientras se juega. */
    val lupa: Boolean = false,
    /** Zona de la lupa: "x,y,ancho,alto" en fracciones de la pantalla. */
    val zonaLupa: String? = null,
    val vistaPartida: String? = null,
    val avance: String? = null,
    val puestoCola: Long? = null,
    val archivoVariante: String? = null,
    val capturas: List<String> = emptyList(),
)

/** Una carpeta de juegos elegida por la persona. [consola]: consola fija, o null para reconocerla sola. */
data class CarpetaJuegos(val uri: Uri, val consola: String?)

/** Imágenes y título descargados de internet para un juego (rutas dentro de la app). */
data class MediosJuego(
    val portada: String? = null,
    val arte: String? = null,
    val logo: String? = null,
    val titulo: String? = null,
)

