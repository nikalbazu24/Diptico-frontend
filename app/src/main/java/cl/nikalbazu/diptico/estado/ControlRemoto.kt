package cl.nikalbazu.diptico.estado

import android.os.Handler
import android.os.Looper
import cl.nikalbazu.diptico.data.Consolas
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/**
 * Control desde el teléfono (2.1): la consola sirve una página chiquita en tu Wi-Fi. La abres en el teléfono
 * (escaneando el QR), buscas en tu colección y con un toque el juego queda elegido en la consola o empieza al tiro.
 *
 * Seguridad: solo dentro de tu Wi-Fi, con un código secreto en la dirección que cambia cada vez que lo enciendes,
 * y se apaga solo después de 30 minutos sin usarlo. No muestra rutas ni archivos: solo nombres de juegos.
 */
object ControlRemoto {
    private var servidor: ServerSocket? = null
    private var codigo = ""
    @Volatile private var ultimoUso = 0L
    private val principal = Handler(Looper.getMainLooper())
    private const val INACTIVO_MS = 30 * 60_000L

    val activo: Boolean get() = servidor?.isClosed == false

    private fun ipLocal(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .sortedBy { if (it.name.startsWith("wlan")) 0 else 1 }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
    } catch (_: Exception) { null }

    /** Enciende el servidor. Devuelve la dirección para el QR, o null si no hay Wi-Fi. */
    fun iniciar(): String? {
        detener()
        val ip = ipLocal() ?: return null
        val s = try { ServerSocket(0) } catch (ex: Exception) { Fallas.anotar(ex); return null }
        servidor = s
        codigo = (1..8).map { "abcdefghjkmnpqrstuvwxyz23456789".random() }.joinToString("")
        ultimoUso = System.currentTimeMillis()
        Thread {
            while (!s.isClosed) {
                val c = try { s.accept() } catch (_: Exception) { break }
                try { atender(c) } catch (ex: Exception) { Fallas.anotar(ex) } finally { try { c.close() } catch (_: Exception) {} }
            }
        }.apply { isDaemon = true; start() }
        vigilarInactividad()
        return "http://$ip:${s.localPort}/$codigo"
    }

    fun detener() {
        try { servidor?.close() } catch (ex: Exception) { Fallas.anotar(ex) }
        servidor = null
    }

    private fun vigilarInactividad() {
        principal.postDelayed({
            if (!activo) return@postDelayed
            if (System.currentTimeMillis() - ultimoUso > INACTIVO_MS) Diptico.apagarControlRemoto(avisar = true)
            else vigilarInactividad()
        }, 60_000L)
    }

    /** Qué hacer con una ruta ya validada: "jugar", "elegir" o "volver" con su clave. Puro, para poder probarlo. */
    internal fun accion(ruta: String, codigo: String): Pair<String, String>? {
        val p = ruta.trimStart('/').substringBefore('?').split('/')
        if (p.getOrNull(0) != codigo || codigo.isEmpty()) return null
        val que = p.getOrNull(1) ?: return "pagina" to ""
        val clave = ruta.substringAfter("clave=", "").substringBefore('&').let { URLDecoder.decode(it, "UTF-8") }
        return when (que) {
            "jugar", "elegir" -> if (clave.isNotBlank()) que to clave else null
            "volver" -> "volver" to ""
            else -> null
        }
    }

    private fun atender(c: Socket) {
        c.soTimeout = 15_000
        val lector = BufferedReader(InputStreamReader(c.getInputStream(), Charsets.UTF_8))
        val linea = lector.readLine() ?: return
        val ruta = linea.split(" ").getOrNull(1) ?: ""
        while (true) { val h = lector.readLine() ?: break; if (h.isEmpty()) break }
        val a = accion(ruta, codigo)
        if (a == null) { responder(c, 404, "text/html", "<p style='font-family:sans-serif'>Este enlace ya no sirve. Vuelve a escanear el código en la consola.</p>"); return }
        ultimoUso = System.currentTimeMillis()
        when (a.first) {
            "pagina" -> responder(c, 200, "text/html", pagina())
            "jugar" -> { principal.post { Diptico.jugarDesdeWidget(a.second) }; responder(c, 200, "application/json", "{\"ok\":true}") }
            "elegir" -> { principal.post { Diptico.elegirDesdeTelefono(a.second) }; responder(c, 200, "application/json", "{\"ok\":true}") }
            "volver" -> { principal.post { Diptico.cerrarPanel() }; responder(c, 200, "application/json", "{\"ok\":true}") }
        }
    }

    private fun juegosJson(): String {
        val e = Diptico.estado.value
        val arr = JSONArray()
        e.juegos.filter { e.datos[it.clave]?.oculto != true }
            .sortedWith(compareBy({ Consolas.orden(it.consolaId) }, { (e.datos[it.clave]?.titulo ?: it.titulo).lowercase() }))
            .forEach { j ->
                val d = e.datos[j.clave]
                arr.put(JSONObject().put("c", j.clave).put("t", d?.titulo ?: j.titulo)
                    .put("k", Consolas.porId(j.consolaId)?.nombre ?: j.consolaId)
                    .put("f", d?.favorito == true).put("u", d?.ultimo ?: 0L))
            }
        return arr.toString().replace("</", "<\\/")
    }

    private fun pagina(): String = """
        <!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>
        <title>Díptico · Control</title><style>
        body{margin:0;font-family:system-ui,sans-serif;background:#0f0d18;color:#f2f0ff}
        header{position:sticky;top:0;background:#0f0d18;padding:16px 16px 10px;z-index:2}
        .marca{color:#ff7a59;font-weight:800;letter-spacing:2px;font-size:12px}h1{font-size:20px;margin:4px 0 10px}
        input{width:100%;box-sizing:border-box;padding:13px;border-radius:14px;border:2px solid #3a3555;background:#1e1b2e;color:#fff;font-size:16px}
        .filtros{display:flex;gap:8px;margin-top:10px;overflow-x:auto}.filtros button{flex:none;background:#1e1b2e;color:#ddd;border:0;border-radius:999px;padding:8px 14px;font-size:14px}
        .filtros button.on{background:#6b4eff;color:#fff}
        ul{list-style:none;margin:0;padding:0 16px 90px}li{background:#1e1b2e;border-radius:16px;padding:12px;margin-top:8px;display:flex;align-items:center;gap:10px}
        .t{flex:1;min-width:0}.t b{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.t span{color:#b2aed0;font-size:13px}
        li button{border:0;border-radius:999px;padding:9px 13px;font-weight:700;font-size:14px}
        .elegir{background:#2e2a44;color:#fff}.jugar{background:#2ec4a6;color:#08231d}
        #aviso{position:fixed;left:16px;right:16px;bottom:16px;background:#6b4eff;color:#fff;border-radius:16px;padding:14px;text-align:center;font-weight:700;display:none}
        .volver{position:fixed;right:16px;bottom:16px;background:#ff7a59;color:#fff;border:0;border-radius:999px;padding:12px 16px;font-weight:700}
        </style></head><body>
        <header><div class='marca'>DÍPTICO</div><h1>${Idioma.t("Tu colección")}</h1>
        <input id='q' placeholder='${Idioma.t("Buscar un juego")}' autocomplete='off'>
        <div class='filtros' id='f'></div></header>
        <ul id='l'></ul><div id='aviso'></div>
        <button class='volver' onclick="api('volver','')">${Idioma.t("Volver al inicio")}</button>
        <script>
        const J=${juegosJson()};let filtro='';
        const T={elegir:'${Idioma.t("Elegir")}',jugar:'${Idioma.t("Jugar")}',listo:'${Idioma.t("Listo en tu consola")}',empieza:'${Idioma.t("¡A jugar! Mira tu consola")}',todos:'${Idioma.t("Todos")}',recientes:'${Idioma.t("Recientes")}',fav:'★'};
        function esc(s){return s.replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
        function api(q,c){fetch(location.pathname.replace(/\/$/,'')+'/'+q+'?clave='+encodeURIComponent(c)).then(()=>{if(q!=='volver')aviso(q==='jugar'?T.empieza:T.listo)})}
        function aviso(t){const a=document.getElementById('aviso');a.textContent=t;a.style.display='block';clearTimeout(a._t);a._t=setTimeout(()=>a.style.display='none',2200)}
        const consolas=[...new Set(J.map(j=>j.k))];
        const f=document.getElementById('f');
        [['',T.todos],['__r',T.recientes],['__f',T.fav]].concat(consolas.map(c=>[c,c])).forEach(([v,n])=>{const b=document.createElement('button');b.textContent=n;b.onclick=()=>{filtro=v;pintar()};b.dataset.v=v;f.appendChild(b)});
        function pintar(){const q=document.getElementById('q').value.toLowerCase();
          [...f.children].forEach(b=>b.classList.toggle('on',b.dataset.v===filtro));
          let l=J.filter(j=>j.t.toLowerCase().includes(q));
          if(filtro==='__r')l=l.filter(j=>j.u>0).sort((a,b)=>b.u-a.u).slice(0,30);else if(filtro==='__f')l=l.filter(j=>j.f);else if(filtro)l=l.filter(j=>j.k===filtro);
          document.getElementById('l').innerHTML=l.slice(0,400).map(j=>"<li><div class='t'><b>"+(j.f?'★ ':'')+esc(j.t)+"</b><span>"+esc(j.k)+"</span></div><button class='elegir' data-c='"+esc(j.c)+"' data-q='elegir'>"+T.elegir+"</button><button class='jugar' data-c='"+esc(j.c)+"' data-q='jugar'>"+T.jugar+"</button></li>").join('')}
        document.getElementById('l').onclick=e=>{const b=e.target.closest('button');if(b)api(b.dataset.q,b.dataset.c)};
        document.getElementById('q').oninput=pintar;pintar();
        </script></body></html>
    """.trimIndent()

    private fun responder(c: Socket, estado: Int, tipo: String, cuerpo: String) {
        val bytes = cuerpo.toByteArray(Charsets.UTF_8)
        val cabecera = "HTTP/1.1 $estado OK\r\nContent-Type: $tipo; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\nCache-Control: no-store\r\n\r\n"
        c.getOutputStream().apply { write(cabecera.toByteArray()); write(bytes); flush() }
    }
}

/** Encender o apagar el control desde el teléfono (Ajustes › Controles). */
fun Diptico.alternarControlRemoto() {
    if (ControlRemoto.activo) { apagarControlRemoto(); return }
    val url = ControlRemoto.iniciar()
    if (url == null) { avisar("Conecta la consola a tu Wi-Fi para usar el control desde el teléfono"); return }
    actualizar { it.copy(extra = it.extra.copy(remotoUrl = url)) }
    mostrarControlRemoto()
}

/** Muestra el QR del control (con el teléfono en la misma Wi-Fi). */
fun Diptico.mostrarControlRemoto() {
    val url = estado.value.extra.remotoUrl.ifBlank { return }
    mostrarDialogo(
        Dialogo(
            "control_remoto", "Control desde el teléfono",
            "Escanea el código con la cámara del teléfono (en la misma Wi-Fi). Ahí buscas en tu colección y con un toque el juego queda elegido o empieza en la consola. Se apaga solo tras 30 minutos sin usarlo.",
            Icono.MANDO, si = "Listo", no = "Apagar", qr = url,
        ),
        no = { apagarControlRemoto() },
    ) {}
}

fun Diptico.apagarControlRemoto(avisar: Boolean = false) {
    ControlRemoto.detener()
    actualizar { it.copy(extra = it.extra.copy(remotoUrl = "")) }
    if (avisar) avisar("El control desde el teléfono se apagó (30 minutos sin usarlo)")
}

/** Desde el teléfono: deja el juego elegido en la consola (sin abrirlo) y la despierta para que se vea. */
fun Diptico.elegirDesdeTelefono(clave: String) {
    if (estado.value.juegos.none { it.clave == clave }) return
    cerrarPanel()
    elegirConsola("todo")
    elegirJuego(clave)
    despertar()
}
