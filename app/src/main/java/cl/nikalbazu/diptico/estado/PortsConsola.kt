package cl.nikalbazu.diptico.estado

import android.content.Context
import android.net.Uri
import cl.nikalbazu.diptico.data.Consola
import cl.nikalbazu.diptico.data.Consolas
import cl.nikalbazu.diptico.data.Juego
import cl.nikalbazu.diptico.emu.Lanzador
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/*
 * Ports asignados a una consola concreta (por ejemplo God of War III Remastered → PS4, Ship of Harkinian → N64).
 *
 * Aunque la persona no tenga carpeta de ROMs de esa consola, Díptico crea una carpeta interna propia
 * (`filesDir/ports_consolas/<consolaId>/`) con un archivo identificador (`<paquete>.dipticoport`) para reconocer
 * el port, mostrar la consola y el juego en la parrilla de biblioteca y abrirlo directo sin pasar por menús intermedios.
 */
object PortsConsola {
    const val CARPETA_INTERNA = "ports_consolas"
    const val EXTENSION_ID = "dipticoport"
    const val CLAVE_ALMACEN = "portsConsola"
    const val ACCION_QUITAR = "__quitar__"

    data class OpcionConsola(val id: String, val titulo: String, val detalle: String)

    /** Directorio interno donde Díptico guarda los identificadores de ports por consola. */
    fun carpetaDe(ctx: Context, consolaId: String): File =
        File(File(ctx.filesDir, CARPETA_INTERNA), consolaId)

    /** Archivo identificador propio del port dentro de su carpeta interna de consola. */
    fun archivoDe(ctx: Context, consolaId: String, paquete: String): File =
        File(carpetaDe(ctx, consolaId), "${paqueteSeguro(paquete)}.$EXTENSION_ID")

    private fun paqueteSeguro(paquete: String): String =
        paquete.replace(Regex("[^A-Za-z0-9._-]"), "_")

    /** Crea la carpeta de la consola en almacenamiento interno y escribe el identificador `.dipticoport`. */
    fun guardarIdentificador(ctx: Context, paquete: String, consolaId: String, nombre: String) {
        eliminarIdentificador(ctx, paquete, exceptoConsola = consolaId)
        val dir = carpetaDe(ctx, consolaId).apply { mkdirs() }
        val archivo = File(dir, "${paqueteSeguro(paquete)}.$EXTENSION_ID")
        val json = JSONObject()
            .put("origen", "diptico-port")
            .put("paquete", paquete)
            .put("consola", consolaId)
            .put("nombre", nombre)
            .put("creado", System.currentTimeMillis())
        archivo.writeText(json.toString())
    }

    /** Borra el identificador `.dipticoport` de [paquete] (y limpia carpetas internas vacías). */
    fun eliminarIdentificador(ctx: Context, paquete: String, exceptoConsola: String? = null) {
        val raiz = File(ctx.filesDir, CARPETA_INTERNA)
        if (!raiz.isDirectory) return
        val nombreArchivo = "${paqueteSeguro(paquete)}.$EXTENSION_ID"
        raiz.listFiles()?.forEach { dir ->
            if (!dir.isDirectory || dir.name == exceptoConsola) return@forEach
            val f = File(dir, nombreArchivo)
            if (f.exists()) f.delete()
            if (dir.listFiles().isNullOrEmpty()) dir.delete()
        }
    }

    /** Lee todos los identificadores `.dipticoport` guardados en almacenamiento interno (`paquete -> consolaId`). */
    fun leerIdentificadores(ctx: Context): Map<String, String> {
        val raiz = File(ctx.filesDir, CARPETA_INTERNA)
        if (!raiz.isDirectory) return emptyMap()
        val mapa = LinkedHashMap<String, String>()
        raiz.listFiles()?.forEach { dir ->
            if (!dir.isDirectory) return@forEach
            val consolaId = dir.name
            dir.listFiles()?.forEach { f ->
                if (!f.isFile || !f.name.endsWith(".$EXTENSION_ID")) return@forEach
                val pkg = runCatching { JSONObject(f.readText()).optString("paquete") }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                    ?: f.name.removeSuffix(".$EXTENSION_ID")
                mapa[pkg] = consolaId
            }
        }
        return mapa
    }

    /** Decodifica el mapa guardado en preferencias (`paquete -> consolaId`). */
    fun decodificar(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val m = LinkedHashMap<String, String>()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                val v = o.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) m[k] = v
            }
            m
        }.getOrDefault(emptyMap())
    }

    fun codificar(mapa: Map<String, String>): String {
        val o = JSONObject()
        for ((k, v) in mapa) o.put(k, v)
        return o.toString()
    }

    /** Sugiere a qué consola pertenece un port por su catálogo conocido o palabras clave en el nombre. */
    fun consolaSugerida(paquete: String, nombre: String): String? {
        val conocido = Nativos.PORTS.firstOrNull { it.paquete == paquete }
        if (conocido != null) {
            return when (conocido.origen.lowercase()) {
                "nintendo 64" -> "n64"
                "gamecube" -> "gc"
                "wii" -> "wii"
                "wii u" -> "wiiu"
                "super nintendo" -> "snes"
                "game boy advance" -> "gba"
                "game boy color" -> "gbc"
                "game boy" -> "gb"
                "playstation" -> "psx"
                "playstation 2" -> "ps2"
                "playstation 3" -> "ps3"
                "playstation 4" -> "ps4"
                "xbox 360" -> "xbox360"
                "pc" -> "pc"
                else -> null
            }
        }
        val t = (nombre + " " + paquete).lowercase()
        return when {
            "ps4" in t || "god of war iii" in t || "god of war 3" in t || "bloodborne" in t -> "ps4"
            "ps3" in t -> "ps3"
            "ps2" in t -> "ps2"
            "psvita" in t || "vita" in t -> "psvita"
            "psp" in t -> "psp"
            "psx" in t || "ps1" in t -> "psx"
            "switch 2" in t || "switch2" in t -> "switch2"
            "switch" in t -> "switch"
            "wii u" in t || "wiiu" in t -> "wiiu"
            "gamecube" in t || "twilight princess" in t -> "gc"
            "wii" in t -> "wii"
            "3ds" in t -> "n3ds"
            "nds" in t -> "nds"
            "n64" in t || "ocarina" in t || "majora" in t || "mario 64" in t -> "n64"
            "snes" in t -> "snes"
            "gba" in t -> "gba"
            "xbox 360" in t || "360" in t -> "xbox360"
            "dreamcast" in t -> "dreamcast"
            else -> null
        }
    }

    private val ORDEN_POPULARES = listOf(
        "ps4", "ps3", "ps2", "psx", "psp", "psvita",
        "switch2", "switch", "wiiu", "wii", "gc", "n64", "snes", "nes",
        "n3ds", "nds", "gba", "gbc", "gb",
        "xbox360", "xbox", "dreamcast", "saturn", "genesis", "pc",
    )

    /** Opciones de consola para asignar un port (sugerida primero, luego Ports y las consolas conocidas). */
    fun opcionesConsola(paquete: String, nombre: String, marcada: Boolean, actual: String?): List<OpcionConsola> {
        val sugerida = consolaSugerida(paquete, nombre)
        val disponibles = Consolas.todas.filter { !it.esAndroid && !it.esBiomeria && !it.esPorts }
        val porId = disponibles.associateBy { it.id }
        val ordenadas = buildList<Consola> {
            sugerida?.let { porId[it]?.let(::add) }
            actual?.takeIf { it != sugerida && it != Consolas.PORTS }?.let { porId[it]?.let(::add) }
            for (id in ORDEN_POPULARES) {
                val c = porId[id] ?: continue
                if (none { it.id == c.id }) add(c)
            }
            for (c in disponibles) if (none { it.id == c.id }) add(c)
        }
        return buildList {
            if (marcada) {
                add(OpcionConsola(ACCION_QUITAR, "Quitar de mis ports", "Deja de mostrar este juego en tu biblioteca"))
            }
            ordenadas.firstOrNull { it.id == sugerida }?.let { c ->
                val suf = if (actual == c.id) " · En uso ✓" else " · Sugerida"
                add(OpcionConsola(c.id, c.bonito, "Crea carpeta interna e identificador propio$suf"))
            }
            val sufPorts = if (actual == Consolas.PORTS) " · En uso ✓" else ""
            add(OpcionConsola(Consolas.PORTS, "Ports (carpeta general)", "Lo muestra en la carpeta Ports$sufPorts"))
            for (c in ordenadas) {
                if (c.id == sugerida) continue
                val suf = if (actual == c.id) " · En uso ✓" else ""
                add(OpcionConsola(c.id, c.bonito, "Crea carpeta interna e identificador propio$suf"))
            }
        }
    }

    /** Construye los objetos [Juego] de ports asignados a sus respectivas consolas. */
    fun juegosDePorts(
        ctx: Context,
        paquetesPorts: List<String>,
        asignaciones: Map<String, String>,
    ): List<Juego> = paquetesPorts.distinct().mapNotNull { pkg ->
        if (!Lanzador.appDisponible(ctx, pkg)) return@mapNotNull null
        val nombre = Lanzador.nombreApp(ctx, pkg) ?: return@mapNotNull null
        val consolaId = asignaciones[pkg]?.takeIf { Consolas.porId(it) != null } ?: Consolas.PORTS
        val icono = Uri.parse("app://$pkg")
        Juego(
            clave = "$consolaId/$pkg",
            consolaId = consolaId,
            titulo = nombre,
            archivo = pkg,
            uri = icono,
            docId = pkg,
            portada = icono,
        )
    }.sortedBy { it.titulo.lowercase() }
}

/** Abre el selector de consola para asignar o mover un port. */
fun Diptico.abrirSelectorConsolaPort(paquete: String) {
    actualizar { it.copy(extra = it.extra.copy(portConsolaPkg = paquete, portConsolaSel = 0)) }
}

fun Diptico.cerrarSelectorConsolaPort() {
    if (estado.value.extra.portConsolaPkg != null) {
        actualizar { it.copy(extra = it.extra.copy(portConsolaPkg = null, portConsolaSel = 0)) }
    }
}

fun Diptico.moverSelectorConsolaPort(delta: Int) {
    val e = estado.value
    val pkg = e.extra.portConsolaPkg ?: return
    val nombre = e.apps.firstOrNull { it.paquete == pkg }?.nombre ?: Lanzador.nombreApp(app, pkg) ?: pkg
    val total = PortsConsola.opcionesConsola(pkg, nombre, pkg in e.ports, e.extra.portsConsola[pkg]).size
    if (total <= 0) return
    val next = (e.extra.portConsolaSel + delta).mod(total)
    actualizar { it.copy(extra = it.extra.copy(portConsolaSel = next)) }
    cl.nikalbazu.diptico.audio.Sonidos.mover()
}

fun Diptico.confirmarConsolaPort(indice: Int = estado.value.extra.portConsolaSel) {
    val e = estado.value
    val pkg = e.extra.portConsolaPkg ?: return
    val nombre = e.apps.firstOrNull { it.paquete == pkg }?.nombre ?: Lanzador.nombreApp(app, pkg) ?: pkg
    val opciones = PortsConsola.opcionesConsola(pkg, nombre, pkg in e.ports, e.extra.portsConsola[pkg])
    val elegida = opciones.getOrNull(indice) ?: return
    asignarConsolaAPort(pkg, nombre, elegida.id)
}

/** Asigna (o quita) la consola de un port, creando su carpeta interna y su archivo `.dipticoport`. */
fun Diptico.asignarConsolaAPort(paquete: String, nombre: String, consolaId: String) {
    val e = estado.value
    if (consolaId == PortsConsola.ACCION_QUITAR) {
        val nuevosPorts = e.ports - paquete
        val nuevoMapa = e.extra.portsConsola - paquete
        almacen.ports = nuevosPorts
        almacen.guardarTexto(PortsConsola.CLAVE_ALMACEN, PortsConsola.codificar(nuevoMapa))
        actualizar { it.copy(ports = nuevosPorts, extra = it.extra.copy(portsConsola = nuevoMapa, portConsolaPkg = null, portConsolaSel = 0)) }
        scope.launch(Dispatchers.IO) { PortsConsola.eliminarIdentificador(app, paquete) }
        publicarJuegos()
        avisar("$nombre quitado de tus ports")
        return
    }
    val nuevosPorts = if (paquete in e.ports) e.ports else e.ports + paquete
    val nuevoMapa = e.extra.portsConsola + (paquete to consolaId)
    almacen.ports = nuevosPorts
    almacen.guardarTexto(PortsConsola.CLAVE_ALMACEN, PortsConsola.codificar(nuevoMapa))
    actualizar { it.copy(ports = nuevosPorts, extra = it.extra.copy(portsConsola = nuevoMapa, portConsolaPkg = null, portConsolaSel = 0)) }
    scope.launch(Dispatchers.IO) { PortsConsola.guardarIdentificador(app, paquete, consolaId, nombre) }
    publicarJuegos()
    val nombreConsola = Consolas.porId(consolaId)?.bonito ?: consolaId
    avisar("$nombre agregado a $nombreConsola")
}
