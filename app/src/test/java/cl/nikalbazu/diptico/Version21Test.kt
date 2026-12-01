package cl.nikalbazu.diptico

import android.net.Uri
import cl.nikalbazu.diptico.audio.MusicaCompleta
import cl.nikalbazu.diptico.data.DatosJuego
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.CompartirColeccion
import cl.nikalbazu.diptico.estado.ControlRemoto
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Lo nuevo de la 2.1: música descargable, compartir la colección y el control desde el teléfono. */
@RunWith(RobolectricTestRunner::class)
class Version21Test {
    private fun juego(clave: String, titulo: String) =
        Juego(clave, clave.substringBefore('/'), titulo, "$titulo.zip", Uri.parse("content://prueba/$clave"), clave)

    @Test fun laMusicaCompletaBajaTodoMenosLaParteQueTraeLaApp() {
        val l = MusicaCompleta.archivos(listOf("bisagra", "cueca"))
        assertEquals(2 * 7, l.size)
        assertTrue(l.none { it.endsWith("_a_d.ogg") })
        assertTrue("viva_cueca_p_n.ogg" in l)
        assertTrue(l.all { it.startsWith("viva_") && it.endsWith(".ogg") })
    }

    @Test fun laPaginaDeLaColeccionEscapaNombresYDejaFueraLosOcultos() {
        val a = juego("snes/a", "Mario & <Luigi>")
        val b = juego("snes/b", "Secreto")
        val html = CompartirColeccion.html(listOf(a, b), mapOf(a.clave to DatosJuego(tiempo = 7200, favorito = true), b.clave to DatosJuego(oculto = true)), "1 dic 2026")
        assertTrue(html.contains("Mario &amp; &lt;Luigi&gt;"))
        assertFalse(html.contains("Secreto"))
        assertFalse(html.contains("content://"))
        assertTrue(html.contains("2 h"))
        assertTrue(html.contains("★"))
    }

    @Test fun elControlSoloAceptaElCodigoSecreto() {
        assertNull(ControlRemoto.accion("/otro/jugar?clave=snes%2Fa", "abc"))
        assertNull(ControlRemoto.accion("/abc/jugar", "abc"))
        assertNull(ControlRemoto.accion("/abc/borrar?clave=x", "abc"))
        assertNull(ControlRemoto.accion("/abc", ""))
        assertEquals("pagina" to "", ControlRemoto.accion("/abc", "abc"))
        assertEquals("jugar" to "snes/a", ControlRemoto.accion("/abc/jugar?clave=snes%2Fa", "abc"))
        assertEquals("elegir" to "gba/b c", ControlRemoto.accion("/abc/elegir?clave=gba%2Fb%20c", "abc"))
        assertEquals("volver" to "", ControlRemoto.accion("/abc/volver?clave=", "abc"))
    }
}
