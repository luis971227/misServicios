package com.luis971227.miservicios.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ElevatedCard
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
import com.luis971227.miservicios.data.OpcionMenu

// Accion que el asistente puede ejecutar por ti
data class AccionChat(val etiqueta: String, val tipo: String, val valor: String)

private data class Regla(
    val claves: List<String>,
    val texto: String,
    val acciones: List<AccionChat> = emptyList()
)

object CerebroIa {

    private fun normalizar(t: String): String = t
        .lowercase()
        .trim()
        .replace("á", "a").replace("é", "e").replace("í", "i")
        .replace("ó", "o").replace("ú", "u").replace("ü", "u")

    fun responder(pregunta: String, modulo: ModuloApp, opciones: List<OpcionMenu>): Pair<String, List<AccionChat>> {
        val q = normalizar(pregunta)
        val esTmv = modulo.id == "tmv"
        val abreTransferir = AccionChat("Abrir Transferencia", "pantalla", "transferir")
        val abrePagos = AccionChat("Abrir Pagar servicios", "pantalla", "pagos")
        val abreContactos = AccionChat("Abrir Contactos", "pantalla", "contactos")
        val abrePerfil = AccionChat("Abrir Mi perfil y QR", "pantalla", "perfil")

        val reglas = mutableListOf<Regla>()

        reglas.add(
            Regla(
                listOf("hola", "buenas", "que puedes", "que sabes", "como funcionas", "quien eres", "ayudame", "en que me ayudas"),
                "Soy el asistente de misServicios. Te explico cualquier opción del módulo " + modulo.titulo +
                    " y te llevo directo a ella. Pregúntame por ejemplo:\n• ¿Cómo transfiero a otra persona?\n• ¿Cómo pago la electricidad?\n• ¿Cómo veo el saldo?\n• ¿Cómo guardo contactos de cuentas?\n• ¿Qué es el asistente USSD?",
                if (esTmv) listOf(abreTransferir, abrePagos, abreContactos) else emptyList()
            )
        )

        if (esTmv) {
            reglas.add(
                Regla(
                    listOf("autentic", "pin", "bloque", "sesion"),
                    "Para usar el banco primero autentícate: toca Autenticarse, se marca *444*40*XX# con tu banco (BPA=01, Bandec=02, Banmet=03) " +
                        "y cuando el banco lo pida escribes tu PIN de Transfermóvil (no es el de la tarjeta ni el de Telebanca). Así se desbloquean las demás operaciones.",
                    listOf(AccionChat("Autenticar ahora", "marcar", "*444*40*03#"))
                )
            )
            reglas.add(
                Regla(
                    listOf("transferir", "transferencia", "mandar dinero", "enviar dinero", "enviar plata", "transferir efectivo"),
                    "En Transferir efectivo escribes o escaneas la tarjeta del destinatario (16 dígitos), el monto, la moneda y el celular " +
                        "(para que le llegue el aviso). Puedes cargar una cuenta guardada tocando la flecha del campo. Eliges de qué cuenta sale el dinero " +
                        "(Cuenta CUP, Cuenta USD, Mis Cuentas o insertar una nueva) y al pagar se manda una sola cadena USSD codificada: el banco te muestra la confirmación y pones 1.",
                    listOf(abreTransferir)
                )
            )
            reglas.add(
                Regla(
                    listOf("contacto", "guardar cuenta", "cuenta guardada", "agenda"),
                    "En Contactos de cuentas guardas las tarjetas de las personas con un nombre: las añades manual o escaneando el QR de la otra persona. " +
                        "Después, al transferir, tocas la flecha del campo del destinatario y eliges el nombre: se cargan la tarjeta y el celular solos.",
                    listOf(abreContactos)
                )
            )
            reglas.add(
                Regla(
                    listOf("electricidad", "luz", "agua", "gas", "telefono fijo", "fijo", "pagar", "factura", "contrato"),
                    "En Pagar servicios pagas Electricidad, Agua, Gas y Teléfono fijo directo: escribes el número de contrato (o cuenta del agua), " +
                        "la moneda, y en Agua/Teléfono fijo eliges Pago total o un monto. En Agua además eliges de qué cuenta sale el dinero. " +
                        "Se manda una cadena USSD codificada y solo confirmas con 1.",
                    listOf(abrePagos)
                )
            )
            reglas.add(
                Regla(
                    listOf("saldo", "cuanto tengo", "disponible", "consulta saldo"),
                    "Para ver el saldo de tus tarjetas toca Consultar saldo: se marca *444*46#, el banco te pregunta la moneda (1 CUP, 2 CUC, 3 USD) " +
                        "y respondes con el número. También puedes marcar Ver todas las cuentas (*444*58#) para verlas todas de golpe.",
                    listOf(AccionChat("Marcar *444*46#", "marcar", "*444*46#"))
                )
            )
            reglas.add(
                Regla(
                    listOf("recarga", "recargar", "recargar movil", "recarga nauta", "nauta"),
                    "Recargar mi móvil marca *444*54# y sigues el menú del banco. Recargar Nauta marca *444*59# para una cuenta de correo.",
                    listOf(AccionChat("Recargar mi móvil", "marcar", "*444*54#"))
                )
            )
            reglas.add(
                Regla(
                    listOf("qr", "escane", "codigo qr", "mi qr"),
                    "En Mi perfil y QR guardas tu tarjeta y generas tu QR en el formato oficial de Transfermóvil para que otros te escaneen, " +
                        "y el escáner de la app lee los QR de otras personas (los QR oficiales también).",
                    listOf(abrePerfil)
                )
            )
            reglas.add(
                Regla(
                    listOf("origen", "mis cuentas", "cuenta cup", "cuenta usd", "de que cuenta"),
                    "Cuenta de origen es de dónde sale el dinero:\n• Cuenta CUP / Cuenta USD: el banco toma la cuenta de esa moneda asociada a tu tarjeta.\n" +
                        "• Mis Cuentas: eliges una de tus tarjetas guardadas (las guardas con ＋ Insertar mi cuenta y se recuerdan).\n• Transferencia normal (sin origen): el banco usa tu cuenta principal.",
                    listOf(abreTransferir)
                )
            )
            reglas.add(
                Regla(
                    listOf("banco", "bpa", "bandec", "banmet", "metropolitano", "bfi"),
                    "En MI BANCO eliges tu banco: BPA (01), Bandec (02) o Banmet (03). Se usa al autenticarte y registrar tu tarjeta. " +
                        "Las transferencias directas y pagos se construyen con el mismo codificador oficial de Transfermóvil.",
                )
            )
            reglas.add(
                Regla(
                    listOf("asistente ussd", "accesibilidad", "rellena", "automati"),
                    "El Asistente USSD es un servicio de accesibilidad: cuando marcas un código, rellena los campos del banco por ti (PIN, montos, cuentas) " +
                        "y pulsa las opciones del menú. Actívalo en Ajustes de accesibilidad del teléfono y dale permiso a misServicios. " +
                        "Las confirmaciones finales (poner el 1) las dejas siempre tú, por seguridad.",
                )
            )
            reglas.add(
                Regla(
                    listOf("limit", "prelacion", "reimprimir", "convertir"),
                    "Desde el menú puedes consultar el límite (*444*61#), cambiarlo, ver últimas operaciones (*444*48#) y registrarte (*444*49*XX*PAN#). " +
                        "Otras operaciones del Metropolitano/BFI (reimprimir tarjeta, convertir CUC a CUP, prelación) están en camino.",
                )
            )
        } else {
            reglas.add(
                Regla(
                    listOf("saldo", "cuanto tengo"),
                    "Consulta tu saldo prepago con *222# o el pospago con *111#. Bonos USD: *222*266#. Datos: *222*328#.",
                    listOf(AccionChat("Marcar *222#", "marcar", "*222#"))
                )
            )
            reglas.add(
                Regla(
                    listOf("transferir", "transferencia", "saldo a otra", "traspasar"),
                    "Para transferir saldo ETECSA: toca Transferir saldo, pon el número, tu clave de transferencia y el importe. " +
                        "Se marca *234*1*Número*Clave*Importe# o la vía corta directamente.",
                    listOf(AccionChat("Abrir *234#", "marcar", "*234#"))
                )
            )
            reglas.add(
                Regla(
                    listOf("recarga", "recargar", "cupon", "bono"),
                    "Recarga con *662*CódigoDeCupón# o desde el menú Recargar móvil. Bonos USD con *222*266#.",
                    listOf(AccionChat("Marcar *662#", "marcar", "*662#"))
                )
            )
            reglas.add(
                Regla(
                    listOf("plan", "datos", "voz", "sms", "amigos"),
                    "Consultas: plan de datos *222*328#, plan de voz *222*869#, plan SMS *222*767#, Plan Amigos *222*264#. Gestión de planes: *133#.",
                    listOf(AccionChat("Marcar *222*328#", "marcar", "*222*328#"))
                )
            )
        }

        reglas.add(
            Regla(
                listOf("licencia", "activar", "clave de licencia", "expir", "caduc"),
                "Tu licencia SEYEAL está ligada a este teléfono. Al abrir la app se valida sola; si te pide la clave, la generas desde la app de Licencias " +
                    "con tu código de app (MISSERV) y la fecha de vencimiento que te dé el administrador.",
            )
        )
        reglas.add(
            Regla(
                listOf("actualiz", "version", "apk", "nueva version", "descargar"),
                "La app se actualiza sola: cuando publico una versión nueva, la app la detecta al abrirse, descarga el APK y te ofrece instalarla. " +
                    "Tus contactos, cuentas y ajustes se conservan al actualizar.",
            )
        )

        for (r in reglas) {
            if (r.claves.any { q.contains(it) }) return r.texto to r.acciones
        }

        // Fallback: buscar la opcion mas parecida en el menu
        val palabras = q.split(" ", ",", ".", "?", "¿", "¡", "!").filter { it.length > 2 }
        val mejor = opciones
            .map { op ->
                val objetivo = normalizar(op.titulo + " " + op.descripcion + " " + op.id)
                op to palabras.count { p -> objetivo.contains(p) }
            }
            .maxByOrNull { it.second }
        if (mejor != null && mejor.second > 0) {
            val op = mejor.first
            val sb = StringBuilder()
            sb.append("Sobre \"").append(op.titulo).append("\": ").append(op.descripcion)
            if (op.pasos.isNotEmpty()) {
                sb.append("\n\nPasos:\n")
                op.pasos.forEachIndexed { i, p -> sb.append(i + 1).append(". ").append(p).append("\n") }
            }
            if (op.codigos.isNotEmpty() && !op.ocultarCodigos) {
                sb.append("\nCódigo: ").append(op.codigos.joinToString("  "))
            }
            return sb.toString().trim() to emptyList()
        }

        return "No entendí del todo. Pregúntame por ejemplo: ¿cómo transfiero?, ¿cómo pago la electricidad?, ¿cómo guardo contactos?, ¿cómo veo el saldo?, ¿qué es el asistente USSD?" +
            if (esTmv) "" else ""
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

    data class Msg(val mia: Boolean, val texto: String, val acciones: List<AccionChat> = emptyList())

    var mensajes by remember {
        mutableStateOf(
            listOf(
                Msg(
                    false,
                    "¡Hola! Soy tu asistente de " + modulo.titulo + " \ud83e\udd16\nPregúntame qué hacer o cómo funciona cualquier opción.",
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
                    Text("Pregunta lo que sea del módulo", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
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
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(accion.etiqueta, fontSize = 13.sp)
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
                onClick = {
                    val texto = entrada.trim()
                    if (texto.isEmpty()) return@Button
                    entrada = ""
                    val (respuesta, acciones) = CerebroIa.responder(texto, modulo, opciones)
                    mensajes = mensajes + listOf(Msg(true, texto), Msg(false, respuesta, acciones))
                },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("\u27a4")
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
