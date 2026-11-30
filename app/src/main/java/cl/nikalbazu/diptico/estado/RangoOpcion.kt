package cl.nikalbazu.diptico.estado

/** Un ajuste con deslizador: su valor (0–100) y qué hacer al moverlo. */
data class RangoOpcion(val valor: Int, val alCambiar: (Int) -> Unit)
