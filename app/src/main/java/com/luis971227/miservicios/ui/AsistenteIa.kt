package com.luis971227.miservicios.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luis971227.miservicios.data.ModuloApp
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.data.OpcionMenu

// Accion que el asistente puede ejecutar por ti
// tipo: "marcar" -> marca un codigo USSD | "pantalla" -> abre una pantalla de la app
// valor de pantalla: transferir | contactos | pagos | perfil | detalle:<id-opcion>
data class AccionChat(val etiqueta: String, val tipo: String, val valor: String)

// Respuesta del cerebro: texto para el chat, acciones propuestas y si debe ejecutarlas sola
data class RespuestaIa(val texto: String, val acciones: List<AccionChat> = emptyList(), val ejecutar: Boolean = false)

private data class Msg(val mia: Boolean, val texto: String, val acciones: List<AccionChat> = emptyList())

private data class Intencion(
    val id: String,
    val claves: List<String>,
    val texto: String,
    val acciones: List<AccionChat> = emptyList()
)

object CerebroIa {

    // ---------- Contexto conversacional ----------
    private var ultimoId: String? = null
    private var ultimasAcciones: List<AccionChat> = emptyList()

    fun olvidar() {
        ultimoId = null
        ultimasAcciones = emptyList()
    }

    // ---------- Normalizacion y comparacion difusa ----------
    private fun normalizar(t: String): String {
        val b = StringBuilder(t.length)
        for (c in t.lowercase()) {
            when (c) {
                'á', 'à', 'ä', 'â' -> b.append('a')
                'é', 'è', 'ë', 'ê' -> b.append('e')
                'í', 'ì', 'ï', 'î' -> b.append('i')
                'ó', 'ò', 'ö', 'ô' -> b.append('o')
                'ú', 'ù', 'ü', 'û' -> b.append('u')
                'ñ' -> b.append('n')
                else -> if (c.isLetterOrDigit() || c == '*' || c == '#' || c == ' ') b.append(c)
            }
        }
        return b.toString().trim().replace(Regex(" +"), " ")
    }

    // Quita plural sencillo para comparar "tarjetas" con "tarjeta"
    private fun singular(p: String): String = when {
        p.length > 4 && p.endsWith("es") -> p.dropLast(2)
        p.length > 3 && p.endsWith("s") && p != "as" -> p.dropLast(1)
        else -> p
    }

    private fun tokens(t: String): List<String> =
        t.split(" ").filter { it.length > 2 }.map { singular(it) }

    // Distancia de Levenshtein clasica
    private fun lev(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            for (j in 0..b.length) prev[j] = cur[j]
        }
        return prev[b.length]
    }

    // Dos palabras se consideran parecidas si coinciden tras singularizar
    // o difieren en 1 letra (errores de tipeo) cuando son suficientemente largas
    private fun parecido(a: String, b: String): Boolean {
        if (a == b) return true
        val sa = singular(a)
        val sb = singular(b)
        if (sa == sb) return true
        val n = minOf(sa.length, sb.length)
        if (n > 4 && lev(sa, sb) <= 1) return true
        return false
    }

    // Puntaje de una frase clave contra la pregunta
    private fun puntajeClave(q: String, qTok: List<String>, clave: String): Double {
        val c = normalizar(clave)
        if (c.isEmpty()) return 0.0
        if (q.contains(c)) return if (c.contains(" ")) 4.0 else 3.0
        var puntos = 0.0
        for (ct in tokens(c)) {
            for (qt in qTok) {
                if (parecido(qt, ct)) {
                    puntos += if (ct.length > 4) 2.0 else 1.2
                    break
                }
            }
        }
        return puntos
    }

    private val regexUssd = Regex("\\*[0-9*]+#?")

    private fun esAfirmativo(q: String): Boolean {
        val t = q.trim()
        val afirm = listOf("si", "dale", "ok", "okey", "vale", "hazlo", "hazlo.", "eso", "vamos", "acepto", "bueno", "yes")
        if (afirm.any { t == it || t == "$it." || t == "$it!" }) return true
        if (t.contains("hazlo") || t.contains("dale con eso") || t.contains("adelante")) return true
        val toks = tokens(t)
        if (toks.size <= 3 && toks.any { parecido(it, "si") || parecido(it, "dale") }) return true
        return false
    }

    private fun esNegativo(q: String): Boolean {
        val t = q.trim()
        val neg = listOf("no", "nope", "cancela", "cancelar", "olvida", "olvidalo", "nada", "deja", "para")
        if (neg.any { t == it || t.startsWith(it) }) return true
        val toks = tokens(t)
        if (toks.size <= 2 && toks.any { parecido(it, "cancelar") || parecido(it, "olvidar") }) return true
        return false
    }

    // ---------- Descripcion de una opcion del menu ----------
    private fun textoOpcion(op: OpcionMenu, moduloTitulo: String): String {
        val sb = StringBuilder()
        sb.append(op.emoji).append(" ").append(op.titulo).append("\n\n").append(op.descripcion)
        if (op.pasos.isNotEmpty()) {
            sb.append("\n\nPasos:")
            op.pasos.forEachIndexed { i, p -> sb.append("\n").append(i + 1).append(". ").append(p) }
        }
        if (op.entradas.isNotEmpty()) {
            sb.append("\n\nTe va a pedir: ").append(op.entradas.joinToString(", "))
        }
        if (op.codigos.isNotEmpty() && !op.ocultarCodigos) {
            sb.append("\n\nCodigo: ").append(op.codigos.joinToString("  "))
        }
        if (op.plantilla != null) {
            sb.append("\n\nDespues de dar los datos se marca la cadena completa automaticamente.")
        }
        if (op.pendiente) {
            sb.append("\n\n(Esta opcion es informativa: se marca el menu y sigues los pasos del banco.)")
        }
        sb.append("\n\nSe encuentra en el modulo ").append(moduloTitulo).append(".")
        return sb.toString()
    }

    private fun accionesOpcion(op: OpcionMenu): List<AccionChat> {
        val acc = mutableListOf<AccionChat>()
        if (op.pantalla != null) acc.add(AccionChat("Abrir " + op.titulo, "pantalla", op.pantalla))
        if (op.codigos.isNotEmpty() && !op.ocultarCodigos) {
            acc.add(AccionChat("Marcar " + op.codigos.first(), "marcar", op.codigos.first()))
        }
        if (op.pasos.isNotEmpty() || op.entradas.isNotEmpty()) {
            acc.add(AccionChat("Ver detalles", "pantalla", "detalle:" + op.id))
        }
        return acc
    }

    private fun buscarOpcion(id: String): OpcionMenu? =
        (Modulos.tmv.opciones + Modulos.etecsa.opciones).firstOrNull { it.id == id }

    // ---------- Intenciones curadas por modulo ----------
    private fun intencionesTmv(): List<Intencion> = listOf(
        Intencion(
            "hola",
            listOf("hola", "buenas", "buenos dias", "buenas tardes", "buenas noches", "que puedes", "que sabes", "como funcionas", "quien eres", "ayudame", "en que me ayudas", "que haces"),
            "Soy el asistente de misServicios. Conozco TODAS las opciones del modulo Transfermovil y del modulo ETECSA, explico como funciona cada cosa y la ejecuto por ti.\nPuedo, por ejemplo:\n- Marcar cualquier codigo USSD (saldo, transferencia, pagos...)\n- Abrir la pantalla de Transferencia, Pagos, Contactos o tu QR\n- Explicarte paso a paso cualquier opcion\n\nPreguntame: \u00bfc\u00f3mo transfiero?, \u00bfc\u00f3mo pago la electricidad?, \u00bfc\u00f3mo veo el saldo?, \u00bfc\u00f3mo guardo contactos?",
            listOf(
                AccionChat("Transferir", "pantalla", "transferir"),
                AccionChat("Pagar servicios", "pantalla", "pagos"),
                AccionChat("Ver saldo", "marcar", "*444*46#")
            )
        ),
        Intencion(
            "transferir",
            listOf("transferir", "transferencia", "mandar dinero", "enviar dinero", "enviar plata", "pasar saldo", "transferir efectivo", "hacer una transferencia", "mandarle dinero"),
            "En Transferir efectivo:\n1. Escribes o escaneas la tarjeta del destinatario (16 digitos) o cargas un contacto tocando la flecha del campo.\n2. Pones el celular para que le llegue el aviso de la transferencia.\n3. Escribes el monto y la moneda (CUP, CUC o USD).\n4. Eliges de que cuenta sale el dinero: Cuenta CUP, Cuenta USD, Mis Cuentas o insertas una nueva.\n\nSe manda UNA sola cadena USSD codificada con el codificador oficial de Transfermovil: el banco te muestra la confirmacion y tu pones 1.",
            listOf(AccionChat("Abrir Transferencia", "pantalla", "transferir"))
        ),
        Intencion(
            "pagos",
            listOf("pagar", "pago", "paga", "electricidad", "luz", "agua", "gas", "telefono fijo", "fijo", "factura", "contrato", "pagar servicios", "pagar la luz"),
            "En Pagar servicios pagas directo, sin entrar al menu del banco:\n- Electricidad: numero de contrato (hasta 19 digitos) + moneda.\n- Agua: region (Habana, Resto del pais o Varadero), numero de cuenta, tipo de pago (total o parcial con importe) y cuenta de origen.\n- Gas: numero de contrato + moneda.\n- Telefono fijo: numero de cuenta y tipo de pago.\n\nCada servicio manda su cadena USSD codificada igual que la app original.",
            listOf(AccionChat("Abrir Pagar servicios", "pantalla", "pagos"))
        ),
        Intencion(
            "contactos",
            listOf("contacto", "contactos", "guardar cuenta", "cuenta guardada", "agenda", "guardar tarjeta", "guardar contacto", "mis contactos"),
            "En Contactos de cuentas guardas las tarjetas de las personas con un nombre:\n- Anades manual: nombre, tarjeta de 16 digitos y celular (opcional).\n- O escaneas el QR de la otra persona (el oficial de Transfermovil tambien) y la guardas con el nombre que quieras.\n\nAl transferir, tocas la flecha del campo del destinatario, eliges el nombre y se cargan la tarjeta y el celular solos. El boton X del desplegable solo limpia el campo, nunca borra el contacto.",
            listOf(AccionChat("Abrir Contactos", "pantalla", "contactos"))
        ),
        Intencion(
            "saldo",
            listOf("saldo", "cuanto tengo", "disponible", "consultar saldo", "ver saldo", "mis fondos", "dinero disponible"),
            "Dos formas de ver el saldo:\n- Consultar saldo (*444*46#): el banco te pregunta la moneda, respondes 1 (CUP), 2 (CUC) o 3 (USD).\n- Ver todas las cuentas (*444*58#): te lista todas tus tarjetas y saldos de golpe.",
            listOf(
                AccionChat("Marcar *444*46#", "marcar", "*444*46#"),
                AccionChat("Ver todas las cuentas", "marcar", "*444*58#")
            )
        ),
        Intencion(
            "autenticar",
            listOf("autentic", "pin", "bloque", "entrar al banco", "identific", "autentica"),
            "Para usar el banco primero autenticate:\n1. Toca Autenticarse.\n2. Se marca *444*40*XX# con tu banco (BPA=01, Bandec=02, Banmet=03).\n3. Cuando el banco lo pida escribes tu PIN de Transfermovil (no es el de la tarjeta ni el de Telebanca).\n\nCon eso se desbloquean todas las operaciones. Si te bloquea, revisa que pusiste tu banco correcto en MI BANCO.",
            listOf(AccionChat("Autenticar ahora", "marcar", "*444*40*03#"))
        ),
        Intencion(
            "recargas",
            listOf("recarga", "recargar", "nauta", "cargar el movil", "recargar movil"),
            "Recargas disponibles:\n- Recargar mi movil (*444*54#): sigue el menu del banco.\n- Recargar Nauta (*444*59#): recarga una cuenta de correo Nauta.",
            listOf(
                AccionChat("Recargar mi movil", "marcar", "*444*54#"),
                AccionChat("Recargar Nauta", "marcar", "*444*59#")
            )
        ),
        Intencion(
            "operaciones",
            listOf("operaciones", "movimientos", "historial", "limite", "giro", "onat", "multa", "consultar limite"),
            "Consultas y mas:\n- Ultimas operaciones (*444*48#): movimientos recientes de tus tarjetas.\n- Consultar limite (*444*61#): limites de operaciones.\n- Cambiar limite: ajusta los limites desde el banco.\n- Giro postal (*444*64#): envio de giros.\n- Pagar ONAT (*444*43#): tributos.",
            listOf(
                AccionChat("Ultimas operaciones", "marcar", "*444*48#"),
                AccionChat("Consultar limite", "marcar", "*444*61#")
            )
        ),
        Intencion(
            "qr",
            listOf("qr", "escane", "codigo qr", "mi qr", "escanear", "generar qr"),
            "En Mi perfil y QR:\n- Guardas tu tarjeta y generas tu QR en el formato oficial de Transfermovil para que otros te escaneen.\n- El escaner de la app lee los QR de otras personas y los carga al formulario de transferencia.",
            listOf(AccionChat("Abrir Mi perfil y QR", "pantalla", "perfil"))
        ),
        Intencion(
            "origen",
            listOf("origen", "mis cuentas", "cuenta cup", "cuenta usd", "de que cuenta", "desde que cuenta", "cuenta de salida", "tarjeta de origen"),
            "Cuenta de origen es de donde sale el dinero:\n- Cuenta CUP: el banco usa la cuenta en CUP de tu tarjeta.\n- Cuenta USD: la cuenta en USD.\n- Mis Cuentas: eliges una de tus tarjetas guardadas (las guardas con el boton insertar mi cuenta y se recuerdan).\n\nSi no eliges nada, el banco usa tu cuenta principal.",
            listOf(AccionChat("Abrir Transferencia", "pantalla", "transferir"))
        ),
        Intencion(
            "banco",
            listOf("banco", "bpa", "bandec", "banmet", "metropolitano", "bfi", "cambiar de banco", "mi banco"),
            "En MI BANCO eliges tu banco: BPA (01), Bandec (02) o Banmet (03). Se usa al autenticarte y al registrar tu tarjeta. Las transferencias directas y los pagos van con el codificador oficial de Transfermovil.",
        ),
        Intencion(
            "registro",
            listOf("registrar", "registro", "registrar tarjeta", "registrar mi tarjeta", "asociar tarjeta"),
            "Registrar tarjeta asocia tu tarjeta al banco: se marca *444*49*XX*PAN# (XX = tu banco, PAN = los 16 digitos de tu tarjeta). La primera vez debes tener el banco correcto en MI BANCO.",
            listOf(AccionChat("Ver detalles", "pantalla", "detalle:registro-tarjeta"))
        ),
        Intencion(
            "cambiar pin",
            listOf("cambiar pin", "pin nuevo", "cambiar la clave", "cerrar sesion", "salir del banco"),
            "- Cambiar PIN (*444*69#): cambia tu PIN de Transfermovil.\n- Cerrar sesion (*444*70#): cierra la sesion del banco.",
            listOf(
                AccionChat("Cambiar PIN", "marcar", "*444*69#"),
                AccionChat("Cerrar sesion", "marcar", "*444*70#")
            )
        )
    )

    private fun intencionesEtecsa(): List<Intencion> = listOf(
        Intencion(
            "hola",
            listOf("hola", "buenas", "buenos dias", "buenas tardes", "buenas noches", "que puedes", "que sabes", "como funcionas", "quien eres", "ayudame", "en que me ayudas", "que haces"),
            "Soy el asistente de misServicios. Conozco TODAS las opciones del modulo ETECSA y del modulo Transfermovil, explico como funciona cada cosa y la ejecuto por ti.\nPuedo, por ejemplo:\n- Marcar cualquier codigo USSD (saldo, planes, recargas...)\n- Explicarte paso a paso cualquier opcion\n\nPreguntame: \u00bfc\u00f3mo transfiero saldo?, \u00bfcu\u00e1l es mi plan de datos?, \u00bfc\u00f3mo recargo con cup\u00f3n?",
            listOf(AccionChat("Ver saldo", "marcar", "*222#"))
        ),
        Intencion(
            "saldo",
            listOf("saldo", "cuanto tengo", "disponible", "consultar saldo", "estado de recarga", "bonos"),
            "Consultas de saldo:\n- Saldo prepago: *222#\n- Saldo pospago: *111#\n- Saldo integral: prepago, pospago, bonos y bolsas de una vez\n- Estado de recarga: ultima recarga y vigencia\n- Bonos USD: *222*266#",
            listOf(
                AccionChat("Marcar *222#", "marcar", "*222#"),
                AccionChat("Marcar *111#", "marcar", "*111#")
            )
        ),
        Intencion(
            "transferir",
            listOf("transferir", "transferencia", "pasar saldo", "mandar saldo", "enviar saldo", "traspasar", "dar saldo"),
            "Para transferir saldo ETECSA:\n1. Toca Transferir saldo.\n2. Pon el numero del destinatario (8 digitos, que empiece por 5 o 6).\n3. Tu clave de transferencia (4 digitos, por defecto 0000).\n4. El importe (multiplo de 10.00 en prepago).\n\nSe marca *234*1*Numero*Clave*Importe# automaticamente.",
            listOf(AccionChat("Marcar *234#", "marcar", "*234#"))
        ),
        Intencion(
            "recarga",
            listOf("recarga", "recargar", "cupon", "bono", "tarjeta de recarga", "recargar con cupon"),
            "Recargas:\n- Con cupon: *662*CodigoDeCupon# (el codigo de 12 digitos de la tarjeta fisica o virtual).\n- Bonos USD: *222*266#.",
            listOf(AccionChat("Marcar *662#", "marcar", "*662#"))
        ),
        Intencion(
            "planes",
            listOf("plan", "datos", "voz", "sms", "amigos", "comprar datos", "comprar planes", "paquete", "bolsa"),
            "Planes y bolsas:\n- Plan de datos: *222*328#\n- Plan de voz: *222*869#\n- Plan de SMS: *222*767#\n- Plan Amigos: *222*264#\n- Gestion de planes: *133#\n\nComprar datos y Comprar planes del menu te dejan elegir el paquete y lo marcan solos.",
            listOf(AccionChat("Marcar *222*328#", "marcar", "*222*328#"))
        ),
        Intencion(
            "adelanto",
            listOf("adelanto", "prestamo", "adelantar saldo", "me quede sin saldo"),
            "El adelanto de saldo (*234*3#) te presta saldo ETECSA cuando te quedas a cero; se descuenta en tu proxima recarga. Recuerda que cobran una comision por el servicio.",
            listOf(AccionChat("Marcar *234*3#", "marcar", "*234*3#"))
        ),
        Intencion(
            "clave",
            listOf("clave", "cambiar clave", "clave de transferencia", "pin de transferencia"),
            "Tu clave de transferencia tiene 4 digitos (por defecto 0000). Cambiala marcando *234*2*PIN*PIN# o desde Transferir saldo. Usala para las transferencias de saldo.",
            listOf(AccionChat("Ver detalles", "pantalla", "detalle:cambiar-clave"))
        )
    )

    private fun intencionesComunes(): List<Intencion> = listOf(
        Intencion(
            "asistente ussd",
            listOf("asistente ussd", "accesibilidad", "rellena", "automatic", "rellena solo", "servicio de accesibilidad"),
            "El Asistente USSD es un servicio de accesibilidad: cuando marcas un codigo, rellena los campos del banco por ti (PIN, montos, cuentas) y pulsa las opciones del menu.\n\nActivacion: Ajustes del telefono > Accesibilidad > misServicios > activar.\n\nLas confirmaciones finales (poner el 1) las dejas siempre tu, por seguridad.",
        ),
        Intencion(
            "licencia",
            listOf("licencia", "activar", "clave de licencia", "expir", "caduc", "vencid"),
            "Tu licencia SEYEAL esta ligada a este telefono. Al abrir la app se valida sola; si te pide la clave, la generas desde la app de Licencias con tu codigo de app (MISSERV) y la fecha de vencimiento que te de el administrador.",
        ),
        Intencion(
            "actualizar",
            listOf("actualiz", "version", "apk", "nueva version", "descargar", "instalar"),
            "La app se actualiza sola: cuando publico una version nueva, la app la detecta al abrirse, descarga el APK y te ofrece instalarla. Tus contactos, cuentas y ajustes se conservan al actualizar.",
        )
    )

    // Preguntas informativas: se explican, no se ejecutan
    private fun esPreguntaInfo(q: String): Boolean {
        val info = listOf(
            "como ", "como se", "como funciona", "que es", "que significa", "que hace",
            "por que", "para que", "explica", "dime como", "cuales", "cual es",
            "donde esta", "se puede", "puedo ", "que pasa", "cuando", "quien"
        )
        return info.any { q.contains(it) }
    }

    // ---------- Motor principal ----------
    fun responder(pregunta: String, modulo: ModuloApp): RespuestaIa {
        val q = normalizar(pregunta)
        val qTok = tokens(q)
        if (q.isEmpty()) return RespuestaIa("Escribeme tu pregunta.")

        // 1) Codigo USSD escrito directamente -> marcarlo sin mas
        val matchUssd = regexUssd.find(q)
        if (matchUssd != null) {
            val codigo = matchUssd.value
            return RespuestaIa(
                "Voy a marcar $codigo. Si el banco abre un menu, el asistente USSD te lo sigue y tu pones el PIN o confirmas.",
                listOf(AccionChat("Marcar $codigo", "marcar", codigo)),
                ejecutar = true
            )
        }

        // 2) Respuesta corta con contexto ("si" ejecuta lo propuesto)
        if (esAfirmativo(q) && qTok.size <= 3 && ultimasAcciones.isNotEmpty()) {
            val acciones = ultimasAcciones
            val etiquetas = acciones.joinToString(", ") { it.etiqueta }
            ultimoId = null
            ultimasAcciones = emptyList()
            return RespuestaIa("Hecho: $etiquetas.", acciones, ejecutar = true)
        }
        if (esNegativo(q)) {
            olvidar()
            return RespuestaIa("Ok, lo dejamos ahi. \u00bfQuieres preguntarme otra cosa?")
        }

        // 3) Puntuar intenciones curadas del modulo actual y del otro
        val otro = if (modulo.id == "tmv") Modulos.etecsa else Modulos.tmv
        val candidatas = mutableListOf<Pair<Double, () -> Pair<String, List<AccionChat>>>>()

        for (i in (if (modulo.id == "tmv") intencionesTmv() else intencionesEtecsa()) + intencionesComunes()) {
            val p = i.claves.maxOf { puntajeClave(q, qTok, it) }
            candidatas.add(p to { i.texto to i.acciones })
        }
        for (i in (if (modulo.id == "tmv") intencionesEtecsa() else intencionesTmv())) {
            val p = i.claves.maxOf { puntajeClave(q, qTok, it) } * 0.85
            candidatas.add(p to {
                var t = i.texto
                val acc = i.acciones
                t += "\n\n(Eso esta en el modulo " + otro.titulo + "; toca el boton y lo hago.)"
                t to acc
            })
        }

        // 4) Puntuar TODAS las opciones de AMBOS modulos
        var mejorOpcion: OpcionMenu? = null
        var mejorModuloTitulo = ""
        var mejorPuntajeOpcion = 0.0
        for (m in listOf(modulo, otro)) {
            val peso = if (m.id == modulo.id) 1.0 else 0.8
            for (op in m.opciones) {
                val pT = puntajeClave(q, qTok, op.titulo) * 1.4
                val pD = puntajeClave(q, qTok, op.descripcion) * 0.6
                val pI = puntajeClave(q, qTok, op.id) * 1.2
                val p = maxOf(pT, pD, pI) * peso
                if (p > mejorPuntajeOpcion) {
                    mejorPuntajeOpcion = p
                    mejorOpcion = op
                    mejorModuloTitulo = m.titulo
                }
            }
        }

        val mejorIntencion = candidatas.maxByOrNull { it.first }

        val puntajeIntencion = mejorIntencion?.first ?: 0.0
        if (mejorIntencion != null && puntajeIntencion >= 1.0 && puntajeIntencion >= mejorPuntajeOpcion) {
            val (texto, acciones) = mejorIntencion.second.invoke()
            ultimoId = if (puntajeIntencion >= 2.0) texto else null
            ultimasAcciones = acciones
            val auto = acciones.isNotEmpty() && !esPreguntaInfo(q) && !texto.startsWith("Soy el asistente")
            return RespuestaIa(texto, acciones, auto)
        }

        if (mejorOpcion != null && mejorPuntajeOpcion >= 1.0) {
            val texto = textoOpcion(mejorOpcion, mejorModuloTitulo)
            val acciones = accionesOpcion(mejorOpcion)
            ultimoId = mejorOpcion.id
            ultimasAcciones = acciones
            val auto = acciones.isNotEmpty() && !esPreguntaInfo(q)
            return RespuestaIa(texto, acciones, auto)
        }

        olvidar()
        return RespuestaIa("No estoy seguro de entender del todo. Puedo ayudarte con:\n- Transferir dinero o saldo (dime transferir)\n- Pagar servicios (electricidad, agua, gas, telefono fijo)\n- Ver el saldo de tus tarjetas o de tu movil\n- Guardar y cargar contactos de cuentas\n- Cualquier opcion del menu de " + modulo.titulo + " o del otro modulo\n\nTambien puedes escribirme un codigo USSD (por ejemplo *222#) y lo marco.")
    }
}

@Composable
fun PantallaAsistenteIa(
    modulo: ModuloApp,
    opciones: List<OpcionMenu>,
    onVolver: () -> Unit,
    onMarcar: (String) -> Unit,
    onAbrirPantalla: (String) -> Unit
) {
    BackHandler { onVolver() }

    var mensajes by remember {
        mutableStateOf(
            listOf(
                Msg(
                    false,
                    "\u00a1Hola! Soy tu asistente de " + modulo.titulo + " \ud83e\udd16\nConozco todas las opciones y las ejecuto por ti.\nPreguntame o toca una sugerencia.",
                    if (modulo.id == "tmv")
                        listOf(
                            AccionChat("Transferir", "pantalla", "transferir"),
                            AccionChat("Pagar servicios", "pantalla", "pagos"),
                            AccionChat("Ver saldo", "marcar", "*444*46#")
                        )
                    else
                        listOf(AccionChat("Ver saldo", "marcar", "*222#"))
                )
            )
        )
    }
    var entrada by remember { mutableStateOf("") }

    val sugerencias = if (modulo.id == "tmv")
        listOf("\u00bfC\u00f3mo transfiero?", "Pagar la electricidad", "Guardar contactos", "\u00bfQu\u00e9 es el asistente USSD?", "Cambiar de banco")
    else
        listOf("\u00bfC\u00f3mo transfiero saldo?", "Ver plan de datos", "Recarga con cup\u00f3n", "Adelantar saldo", "Bonos USD")

    fun enviar(texto: String) {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        val r = CerebroIa.responder(limpio, modulo)
        mensajes = mensajes + listOf(Msg(true, limpio), Msg(false, r.texto, r.acciones))
        if (r.ejecutar) {
            when (r.acciones.firstOrNull()?.tipo) {
                "marcar" -> onMarcar(r.acciones.first().valor)
                "pantalla" -> onAbrirPantalla(r.acciones.first().valor)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(modulo.colorA.toInt()),
                            Color(modulo.colorB.toInt())
                        )
                    )
                )
                .statusBarsPadding()
                .padding(start = 4.dp, end = 20.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable { onVolver() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("\u2190", color = Color.White, fontSize = 22.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Asistente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Pregunta lo que sea, lo hago por ti", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }

        // Sugerencias rapidas
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            sugerencias.forEach { s ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(modulo.colorA.toInt()),
                    modifier = Modifier.clickable { enviar(s) }
                ) {
                    Text(
                        s,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            mensajes.forEach { m ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (m.mia) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = if (m.mia) 16.dp else 4.dp,
                            topEnd = 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        ),
                        color = if (m.mia) Color(modulo.colorA.toInt()) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Text(
                            m.texto,
                            modifier = Modifier.padding(12.dp),
                            color = if (m.mia) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    m.acciones.forEach { accion ->
                        Button(
                            onClick = {
                                when (accion.tipo) {
                                    "marcar" -> onMarcar(accion.valor)
                                    "pantalla" -> onAbrirPantalla(accion.valor)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(modulo.colorA.toInt()),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(accion.etiqueta, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = entrada,
                onValueChange = { entrada = it },
                placeholder = { Text("Pregunta algo...") },
                modifier = Modifier.weight(1f),
                maxLines = 3
            )
            Button(
                onClick = { enviar(entrada); entrada = "" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(modulo.colorA.toInt()),
                    contentColor = Color.White
                ),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("\u27a4")
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
