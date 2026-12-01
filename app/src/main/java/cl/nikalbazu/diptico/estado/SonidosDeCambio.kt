package cl.nikalbazu.diptico.estado

import cl.nikalbazu.diptico.audio.Sonidos
import cl.nikalbazu.diptico.audio.Vibracion

/**
 * Cada cambio que se VE trae su sonido, venga del mando, del dedo o de DIPPO: abrir y cerrar ventanas, entrar y
 * salir de una consola, cambiar de consola, girar la caja, cambiar la vista, pasar entre Tu espacio y tus juegos,
 * y empezar a jugar. Se mira el estado de antes y el de después (en [Diptico.actualizar]), así ninguna acción
 * queda muda aunque llegue por un camino nuevo. Si el mando ya hizo sonar algo, [Sonidos] no lo repite.
 * Cada sonido trae su golpecito de vibración (si está encendida en Ajustes › Controles): suave al moverse,
 * más firme al abrir, cambiar de consola o volver.
 */
internal object SonidosDeCambio {
    fun revisar(antes: Estado, ahora: Estado) {
        if (antes === ahora || !antes.listo || !antes.configurado || antes.intro || ahora.intro) return
        // Empezar a jugar: el sonido grande, aunque venga de otra pantalla.
        if (antes.sesion == null && ahora.sesion != null) { Sonidos.jugar(); return }
        if (ahora.sesion != null) return
        val x0 = antes.extra
        val x1 = ahora.extra
        when {
            // Ventanas.
            antes.panel == Panel.NINGUNO && ahora.panel != Panel.NINGUNO -> { Sonidos.abrir(); Vibracion.elegir() }
            antes.panel != Panel.NINGUNO && ahora.panel == Panel.NINGUNO -> { Sonidos.atras(); Vibracion.mover() }
            antes.panel != ahora.panel -> { Sonidos.pagina(); Vibracion.mover() }
            x0.perfilEn < 0 && x1.perfilEn >= 0 -> { Sonidos.abrir(); Vibracion.elegir() }
            x0.perfilEn >= 0 && x1.perfilEn < 0 -> { Sonidos.atras(); Vibracion.mover() }
            !x0.galeria && x1.galeria -> { Sonidos.abrir(); Vibracion.elegir() }
            x0.galeria && !x1.galeria -> { Sonidos.atras(); Vibracion.mover() }
            // Entrar a una consola ya toca su acorde (Sonidos.encendido); volver a las carpetas suena a «atrás».
            !antes.enSistemas && ahora.enSistemas -> { Sonidos.atras(); Vibracion.mover() }
            // Otra consola sin salir de la colección (L1 / R1 o el dedo).
            !ahora.enSistemas && antes.consolaSel != ahora.consolaSel -> { Sonidos.consola(); Vibracion.elegir() }
            // Tu espacio ↔ tus juegos: el sonido acompaña al deslizamiento.
            antes.inicio != ahora.inicio -> { Sonidos.deslizarSiFalta(); Vibracion.mover() }
            // La caja se da vuelta o cambia la forma de ver.
            x0.cajaGirada != x1.cajaGirada -> { Sonidos.pagina(); Vibracion.mover() }
            x0.vistaColeccion != x1.vistaColeccion || x0.vistaCarpetasCV != x1.vistaCarpetasCV -> { Sonidos.pagina(); Vibracion.mover() }
            else -> {}
        }
    }
}
