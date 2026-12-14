package cl.nikalbazu.diptico.estado

/*
 * Pliego (Díptico Nueva): lo poco de estado que necesita la capa nueva. La presentación vive en ui/Pliego.kt y el mando en
 * Teclas.pliego(). Todo lo demás (biblioteca, selección, lanzar) es el estado de siempre.
 */

/** Pliego muestra las secciones en su riel: la vista de carpetas no se usa. Si quedó guardada, se sale de ella. */
fun Diptico.salirDeCarpetasPliego() {
    if (estado.value.enSistemas) actualizar { it.copy(enSistemas = false) }
}
