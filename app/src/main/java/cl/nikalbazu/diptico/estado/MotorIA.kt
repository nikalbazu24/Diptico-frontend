package cl.nikalbazu.diptico.estado

import android.content.Context
import cl.nikalbazu.diptico.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * El motor de la IA local (la librería nativa de MediaPipe, 12,8 MB). Desde la 2.2 no viene en el APK: se baja junto
 * con el modelo, desde recursos/motor-ia del repositorio, y se comprueba con su huella SHA-256 (BuildConfig).
 *
 * Cómo se carga: el APK trae un «puente» vacío con el nombre que pide MediaPipe (app/src/main/ia-puente). Antes de
 * usar la IA, [cargar] hace System.load del motor bajado; como los dos quedan con el mismo cargador de clases, Android
 * encuentra ahí las funciones de MediaPipe. Va guardado dentro de la app (filesDir), donde Android deja cargarlo.
 */
object MotorIA {
    private val NOMBRE = "motor-ia-${BuildConfig.MOTOR_IA_VERSION}.so"
    private val URL_MOTOR = "https://raw.githubusercontent.com/Nikalbazu24/diptico-frontend/main/recursos/motor-ia/" +
        "libllm_inference_engine_jni-${BuildConfig.MOTOR_IA_VERSION}.so"

    /** Lo que pesa el motor (para mostrar el avance junto con el modelo). */
    val TAMANO: Long get() = BuildConfig.MOTOR_IA_TAMANO

    @Volatile private var cargado = false

    private fun carpeta(ctx: Context) = File(ctx.filesDir, "motor-ia").apply { mkdirs() }

    /** El motor ya bajado y comprobado (se comprobó la huella al bajarlo; aquí basta con el tamaño). */
    fun archivo(ctx: Context): File? = File(carpeta(ctx), NOMBRE).takeIf { it.isFile && it.length() == TAMANO }

    fun listo(ctx: Context): Boolean = archivo(ctx) != null

    /** Carga el motor una sola vez, antes de que MediaPipe lo necesite. */
    @Synchronized
    fun cargar(ctx: Context) {
        if (cargado) return
        val f = archivo(ctx) ?: throw IllegalStateException("Falta el motor de la IA local: bájalo en Menú › DIPPO › IA local.")
        System.load(f.absolutePath)
        cargado = true
    }

    /** Baja el motor (si falta) y lo comprueba. Devuelve null si salió bien, o el motivo si no. */
    fun descargar(ctx: Context, avance: (Float) -> Unit = {}): String? {
        if (listo(ctx)) return null
        val dir = carpeta(ctx)
        // Motores de versiones anteriores ya no sirven (deben calzar con la MediaPipe de este APK).
        dir.listFiles()?.filter { it.name != NOMBRE }?.forEach { it.delete() }
        val parte = File(dir, "$NOMBRE.parte").apply { delete() }
        val c = URL(URL_MOTOR).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        return try {
            if (c.responseCode != 200) return "No pude bajar el motor de la IA (error ${c.responseCode}). Prueba en un rato."
            val huella = MessageDigest.getInstance("SHA-256")
            c.inputStream.use { entrada ->
                parte.outputStream().use { salida ->
                    val buf = ByteArray(128 * 1024)
                    var llevado = 0L
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        salida.write(buf, 0, n)
                        huella.update(buf, 0, n)
                        llevado += n
                        if (llevado > TAMANO + 1_000_000) return "El motor de la IA no es el esperado. Prueba en un rato."
                        avance((llevado.toFloat() / TAMANO).coerceAtMost(1f))
                    }
                }
            }
            val sha = huella.digest().joinToString("") { "%02x".format(it) }
            if (sha != BuildConfig.MOTOR_IA_SHA256) {
                parte.delete()
                return "El motor de la IA llegó dañado. Vuelve a intentarlo."
            }
            val destino = File(dir, NOMBRE)
            if (!parte.renameTo(destino)) return "No pude guardar el motor de la IA."
            // Android 14 pide que lo que se carga así no se pueda modificar.
            destino.setReadOnly()
            null
        } catch (ex: Exception) {
            Fallas.anotar(ex)
            "Se cortó la descarga del motor de la IA. Vuelve a intentarlo."
        } finally {
            parte.takeIf { it.exists() }?.delete()
            c.disconnect()
        }
    }

    /** Borra el motor (con «Borrar la IA local»). Si ya está cargado, sigue en memoria hasta cerrar Díptico. */
    fun borrar(ctx: Context) {
        carpeta(ctx).listFiles()?.forEach { it.setWritable(true); it.delete() }
    }
}
