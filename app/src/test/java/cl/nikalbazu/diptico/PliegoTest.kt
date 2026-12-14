package cl.nikalbazu.diptico

import android.net.Uri
import android.view.KeyEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.nikalbazu.diptico.data.DatosJuego
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.estado.*
import cl.nikalbazu.diptico.ui.Estilo
import cl.nikalbazu.diptico.ui.Lienzo
import cl.nikalbazu.diptico.ui.PliegoPrueba
import cl.nikalbazu.diptico.ui.Raiz
import cl.nikalbazu.diptico.ui.Rol
import cl.nikalbazu.diptico.ui.pliegoActivo
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pliego (Díptico Nueva): el mando de la capa nueva y las fotos de sus pantallas.
 * Las fotos quedan en app/capturas/pliego_*.png y el CI de la rama experimental las publica junto al APK.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = ARRIBA)
class PliegoTest {
    @get:Rule
    val regla = createComposeRule()

    private fun juego(id: String, consola: String, titulo: String) =
        Juego("$consola/$id", consola, titulo, "$titulo.zip", Uri.parse("content://prueba/$consola/$id"), "primary:Juegos/$consola/$id")

    private val juegos = listOf(
        juego("1", "snes", "Leyenda del Bosque"),
        juego("2", "snes", "Cohete Rojo"),
        juego("3", "snes", "Mareas de Cobre"),
        juego("4", "gba", "Cartógrafa"),
        juego("5", "ps2", "Último Tren a Valdivia"),
    )

    private fun base(): Estado = Estado(
        listo = true, configurado = true, tieneCarpeta = true, juegos = juegos, juegoSel = "snes/1", consolaSel = "snes",
        modoPantallas = "dos", modoElegido = true, dosDisponibles = true, intro = false, inicio = "heroe",
        datos = mapOf("snes/1" to DatosJuego(tiempo = 3 * 3600 + 24 * 60, ultimo = System.currentTimeMillis() - 86_400_000L)),
    )

    @Before fun antes() {
        PliegoPrueba.activo = true
        Diptico.iniciar(ApplicationProvider.getApplicationContext())
        Diptico.fijarParaPrueba(base())
    }

    @After fun despues() { PliegoPrueba.activo = false }

    private fun tecla(code: Int) {
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_DOWN, code))
        Teclas.manejar(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private val e get() = Diptico.estado.value

    @Test fun estaActivoSoloEnElInicioDeSiempre() {
        assertTrue(pliegoActivo(e))
        assertFalse("En Tu espacio manda el inicio de widgets", pliegoActivo(e.copy(inicio = "widgets")))
        assertFalse("Mientras juegas no se dibuja", pliegoActivo(e.copy(sesion = Sesion("snes/1", 0L, 0, false))))
    }

    @Test fun crucetaRecorreElEstanteYCambiaDeSeccion() {
        // El estante va en el orden de la biblioteca (por título), no en el de la lista de prueba.
        val i = e.indiceSel
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(e.visibles[i + 1].clave, e.juegoSel)
        tecla(KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals("snes/1", e.juegoSel)
        val antes = e.consolaSel
        tecla(KeyEvent.KEYCODE_BUTTON_R1)
        assertTrue("R1 cambia de sección", e.consolaSel != antes)
        tecla(KeyEvent.KEYCODE_BUTTON_L1)
        assertEquals(antes, e.consolaSel)
        tecla(KeyEvent.KEYCODE_DPAD_DOWN)
        assertTrue("↓ también cambia de sección", e.consolaSel != antes)
    }

    @Test fun bVuelveALaPrimeraSeccion() {
        tecla(KeyEvent.KEYCODE_BUTTON_R1)
        tecla(KeyEvent.KEYCODE_BUTTON_R1)
        tecla(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals(e.pestanas.first(), e.consolaSel)
        assertFalse("B no lleva a la vista de carpetas", e.enSistemas)
    }

    @Test fun xAbreLaFichaSinGirarLaCaja() {
        tecla(KeyEvent.KEYCODE_BUTTON_X)
        assertEquals(Panel.FICHA, e.panel)
        assertFalse(e.extra.cajaGirada)
    }

    @Test fun yMarcaYDesmarcaFavorito() {
        tecla(KeyEvent.KEYCODE_BUTTON_Y)
        assertTrue(e.datos["snes/1"]?.favorito == true)
        // Marcar vuelve a leer la biblioteca (vacía en la prueba): se repone el estado para desmarcar.
        Diptico.fijarParaPrueba(base().copy(datos = mapOf("snes/1" to DatosJuego(favorito = true))))
        tecla(KeyEvent.KEYCODE_BUTTON_Y)
        assertFalse(e.datos["snes/1"]?.favorito == true)
    }

    @Test fun conUnaVentanaAbiertaElMandoNoLlegaAlEstante() {
        Diptico.fijarParaPrueba(base().copy(panel = Panel.MENU))
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("snes/1", e.juegoSel)
    }

    @Test fun laVistaDeCarpetasGuardadaSeDejaAtras() {
        Diptico.fijarParaPrueba(base().copy(enSistemas = true))
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertFalse(e.enSistemas)
    }

    // ---------- fotos ----------

    private fun foto(nombre: String, rol: Rol, estado: Estado = base()) {
        Diptico.fijarParaPrueba(estado)
        Estilo.tema = Temas.incluidos[0]
        Idioma.fijar(ApplicationProvider.getApplicationContext(), "es")
        regla.mainClock.autoAdvance = false
        regla.setContent { Lienzo(estado.oscuro, Modifier.fillMaxSize(), estado.tamTexto) { Raiz(estado, rol, 0) } }
        regla.mainClock.advanceTimeBy(1600)
        regla.onRoot().captureRoboImage("capturas/$nombre.png")
    }

    @Test fun f1_escenario_arriba() = foto("pliego_1_arriba", Rol.SUPERIOR)

    @Config(qualifiers = ABAJO)
    @Test fun f2_mesa_abajo() = foto("pliego_2_abajo", Rol.INFERIOR)

    @Test fun f3_una_pantalla() = foto("pliego_3_una", Rol.UNICA, base().copy(modoPantallas = "una_negra"))

    @Config(qualifiers = "w891dp-h411dp-land-420dpi")
    @Test fun f4_telefono() = foto("pliego_4_telefono", Rol.UNICA, base().copy(modoPantallas = "una_negra"))
}
