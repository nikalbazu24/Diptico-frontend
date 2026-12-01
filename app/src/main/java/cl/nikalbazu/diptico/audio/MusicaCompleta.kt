package cl.nikalbazu.diptico.audio

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * La música completa de Díptico, como descarga opcional (2.1).
 *
 * Cada canción viene en partes (a, b, c y p = respiro) y en dos ánimos (d = día, n = noche). La app trae solo la
 * parte «a» de día de cada canción (así la música funciona recién instalada y el APK pesa ~14 MB menos); el resto
 * se baja una vez desde el repositorio público de Díptico (carpeta `recursos/musica`) y queda en el equipo.
 */
object MusicaCompleta {
    const val BASE = "https://raw.githubusercontent.com/Nikalbazu24/diptico-frontend/main/recursos/musica/"
    /** Tamaño aproximado de la descarga, para mostrarlo antes de bajar. */
    const val MEGAS = 14

    private val PARTES = listOf("a", "b", "c", "p")
    private val ANIMOS = listOf("d", "n")

    /** Los nombres de archivo que se bajan (todo menos la parte «a» de día, que viene en la app). */
    fun archivos(ids: List<String> = Musica.pistas.map { it.id }): List<String> =
        ids.flatMap { id -> PARTES.flatMap { p -> ANIMOS.map { a -> "viva_${id}_${p}_$a" } } }
            .filterNot { it.endsWith("_a_d") }.map { "$it.ogg" }

    fun carpeta(ctx: Context): File = File(ctx.filesDir, "musica").apply { mkdirs() }

    /** La parte bajada, si está. */
    fun archivo(ctx: Context, nombre: String): File? = File(carpeta(ctx), "$nombre.ogg").takeIf { it.isFile && it.length() > 1000 }

    /** Ya está todo bajado. */
    fun lista(ctx: Context): Boolean = archivos().all { File(carpeta(ctx), it).let { f -> f.isFile && f.length() > 1000 } }

    /**
     * Baja lo que falte. [avance] va de 0 a 1. Devuelve null si salió bien, o el motivo en palabras simples.
     * Cada archivo se baja a un .tmp y se renombra al terminar: si se corta, no queda una canción a medias.
     */
    fun descargar(ctx: Context, avance: (Float) -> Unit): String? {
        val dir = carpeta(ctx)
        val todos = archivos()
        var hechos = 0
        for (n in todos) {
            val destino = File(dir, n)
            if (destino.isFile && destino.length() > 1000) { hechos++; avance(hechos / todos.size.toFloat()); continue }
            val tmp = File(dir, "$n.tmp")
            val c = URL(BASE + n).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000
                c.readTimeout = 20_000
                c.setRequestProperty("User-Agent", "Diptico")
                if (c.responseCode != 200) return "El servidor de la música no respondió (${c.responseCode}). Prueba en un rato."
                c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                if (tmp.length() < 1000 || !tmp.renameTo(destino)) { tmp.delete(); return "Una canción llegó incompleta. Prueba de nuevo." }
            } catch (ex: Exception) {
                tmp.delete()
                return "No pude bajar la música. Revisa el Wi-Fi y prueba de nuevo."
            } finally {
                c.disconnect()
            }
            hechos++
            avance(hechos / todos.size.toFloat())
        }
        return null
    }

    fun borrar(ctx: Context) { carpeta(ctx).listFiles()?.forEach { it.delete() } }
}
