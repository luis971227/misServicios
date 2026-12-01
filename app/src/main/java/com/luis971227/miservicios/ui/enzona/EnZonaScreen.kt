package com.luis971227.miservicios.ui.enzona

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.ui.PantallaModulo
import com.luis971227.miservicios.util.CapturaVertical
import com.luis971227.miservicios.util.EnZonaCliente
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val colorA = Color(0xFF0D47A1)
private val colorB = Color(0xFF1E88E5)
private val acento = Color(0xFF1E88E5)
private val verdeOk = Color(0xFF047857)
private val rojoMal = Color(0xFFB91C1C)

private data class TarjetaZ(
    val uuid: String,
    val last4: String,
    val moneda: String,
    val banco: String,
    val titular: String
)

private data class QrResuelto(
    val codigo: String,
    val nombre: String,
    val importe: String,
    val moneda: String,
    val descripcion: String
)

/** Pestaña raíz del módulo EnZona (mismo patrón que EtecsaScreen/TransfermovilScreen). */
@Composable
fun EnZonaScreen(onPantallaAbierta: (Boolean) -> Unit = {}) {
    PantallaModulo(Modulos.enzona, onPantallaAbierta)
}

@Composable
fun PantallaEnZona(inicioId: String, onVolver: () -> Unit) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("enzona", Context.MODE_PRIVATE)

    var sesion by remember { mutableStateOf(EnZonaCliente.sesionActiva(context)) }
    var loginWeb by remember { mutableStateOf(false) }
    var verificador by remember { mutableStateOf("") }
    var estado by remember { mutableStateOf("") }
    var canjeando by remember { mutableStateOf(false) }
    var ayudaAbierta by remember { mutableStateOf(false) }

    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var tarjetas by remember { mutableStateOf(listOf<TarjetaZ>()) }
    var saldos by remember { mutableStateOf(mapOf<String, String>()) }
    var cargando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var mensajeOk by remember { mutableStateOf(false) }
    var qrPendiente by remember { mutableStateOf<QrResuelto?>(null) }

    val seccion = if (inicioId in listOf("saldo", "transferir", "qr", "tarjetas")) inicioId else "saldo"

    // ---------- carga de datos ----------
    fun cargar() {
        alcance.launch {
            cargando = true
            mensaje = ""
            try {
                val (nom, co) = withContext(Dispatchers.IO) {
                    val c = EnZonaCliente.cuenta(context)
                    (c.optString("name", "") + " " + c.optString("lastname", "")).trim() to c.optString("email", "")
                }
                nombre = nom
                correo = co
                val lista = withContext(Dispatchers.IO) {
                    val arr: JSONArray = EnZonaCliente.tarjetas(context)
                    val salida = mutableListOf<TarjetaZ>()
                    for (i in 0 until arr.length()) {
                        val fila = arr.getJSONObject(i)
                        salida.add(
                            TarjetaZ(
                                uuid = fila.optString("funding_source_uuid", ""),
                                last4 = fila.optString("last4", ""),
                                moneda = fila.optString("currency", "CUP"),
                                banco = fila.optString("bank_name", "Tarjeta"),
                                titular = fila.optString("cardholder", "")
                            )
                        )
                    }
                    salida.filter { it.uuid.isNotBlank() }
                }
                tarjetas = lista
                val mapa = mutableMapOf<String, String>()
                withContext(Dispatchers.IO) {
                    for (t in lista) {
                        try {
                            val s = EnZonaCliente.saldo(context, t.uuid)
                            val disponible = s.optString("balance_available", "")
                            if (disponible.isNotBlank()) mapa[t.uuid] = disponible + " " + (s.optString("currency", t.moneda))
                        } catch (_: Exception) {
                        }
                    }
                }
                saldos = mapa
            } catch (e: Exception) {
                mensaje = e.message ?: "No se pudo leer tu cuenta"
                mensajeOk = false
            } finally {
                cargando = false
            }
        }
    }

    LaunchedEffect(sesion) {
        if (sesion) cargar()
    }

    // ---------- escáner QR ----------
    val escaner = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        val texto = resultado.contents ?: return@rememberLauncherForActivityResult
        alcance.launch {
            cargando = true
            mensaje = ""
            try {
                val resuelto = withContext(Dispatchers.IO) { EnZonaCliente.resolverQr(context, texto) }
                val vendor = resuelto.optString("vendor_identity_code", "")
                val qr = resuelto.optString("qr_code", "")
                qrPendiente = QrResuelto(
                    codigo = qr.ifBlank { vendor.ifBlank { texto.trim() } },
                    nombre = resuelto.optString("name", "").ifBlank { resuelto.optString("merchant_name", "") },
                    importe = resuelto.optString("amount", ""),
                    moneda = resuelto.optString("currency", "CUP"),
                    descripcion = resuelto.optString("description", "")
                )
            } catch (e: Exception) {
                mensaje = e.message ?: "El QR no se pudo resolver"
                mensajeOk = false
            } finally {
                cargando = false
            }
        }
    }

    // ---------- login con WebView ----------
    BackHandler(enabled = loginWeb) { loginWeb = false }

    if (ayudaAbierta) {
        PantallaGuiaEnZona(onVolver = { ayudaAbierta = false })
        return
    }

    if (loginWeb) {
        val urlLogin = EnZonaCliente.urlAutorizacion(verificador, estado)
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Entra a tu cuenta EnZona", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(
                    "Cancelar",
                    color = rojoMal,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { loginWeb = false }
                )
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                if (url != null && EnZonaCliente.esCallback(url)) {
                                    view?.stopLoading()
                                    loginWeb = false
                                    val codigo = EnZonaCliente.codigoDeCallback(url)
                                    val estadoVuelta = EnZonaCliente.estadoDeCallback(url)
                                    if (codigo.isNullOrBlank() || estadoVuelta != estado) {
                                        mensaje = "El acceso fue cancelado"
                                        mensajeOk = false
                                        return true
                                    }
                                    canjeando = true
                                    alcance.launch {
                                        try {
                                            withContext(Dispatchers.IO) { EnZonaCliente.canjear(context, codigo, verificador) }
                                            sesion = true
                                        } catch (e: Exception) {
                                            mensaje = e.message ?: "No se pudo iniciar sesion"
                                            mensajeOk = false
                                        } finally {
                                            canjeando = false
                                        }
                                    }
                                    return true
                                }
                                return false
                            }
                        }
                        loadUrl(urlLogin)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    if (!sesion) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CabeceraEnZona(titulo = "EnZona", subtitulo = "Tu monedero por internet", onVolver = onVolver, onAyuda = { ayudaAbierta = true })
            Spacer(Modifier.height(28.dp))
            Text("💠", fontSize = 54.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "Conecta tu cuenta de EnZona",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "EnZona funciona por internet. Si no tienes cuenta, toca el botón y en la página de EnZona pulsa «Registrar ahora» para crearla con tu correo y tu teléfono; después vincula tus tarjetas desde la opción «Mis tarjetas», todo sin salir de misServicios. Tus claves se escriben solo en la página de EnZona.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 28.dp)
            )
            Spacer(Modifier.height(24.dp))
            if (canjeando) {
                CircularProgressIndicator(color = acento)
                Spacer(Modifier.height(12.dp))
                Text("Abriendo tu sesión...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Button(
                    onClick = {
                        verificador = EnZonaCliente.nuevoVerificador()
                        estado = EnZonaCliente.nuevoEstado()
                        loginWeb = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = acento),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(horizontal = 28.dp).height(52.dp)
                ) {
                    Text("Entrar o registrarme en EnZona", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "\ud83d\udcd6 Ver guía paso a paso",
                color = acento,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { ayudaAbierta = true }.padding(8.dp)
            )
            if (mensaje.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(mensaje, color = rojoMal, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 28.dp))
            }
        }
        return
    }

    // ---------- sesión activa ----------
    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraEnZona(
            titulo = "EnZona",
            subtitulo = if (nombre.isNotBlank()) nombre else "Cuenta EnZona",
            onVolver = onVolver,
            onAyuda = { ayudaAbierta = true }
        )
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            if (cargando) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = acento, modifier = Modifier.size(30.dp))
                }
            }
            if (mensaje.isNotBlank()) {
                Text(
                    mensaje,
                    color = if (mensajeOk) verdeOk else rojoMal,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
            }

            when (seccion) {
                "transferir" -> SeccionTransferir(
                    tarjetas = tarjetas,
                    saldos = saldos,
                    alListo = { texto -> mensaje = texto; mensajeOk = true; cargar() },
                    alError = { texto -> mensaje = texto; mensajeOk = false }
                )
                "qr" -> SeccionQr(
                    tarjetas = tarjetas,
                    resuelto = qrPendiente,
                    alEscanear = {
                        escaner.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setCaptureActivity(CapturaVertical::class.java)
                                .setPrompt("Apunta al QR de EnZona")
                                .setBeepEnabled(false)
                        )
                    },
                    alListo = { texto -> mensaje = texto; mensajeOk = true; cargar() },
                    alError = { texto -> mensaje = texto; mensajeOk = false },
                    alLimpiar = { qrPendiente = null }
                )
                "tarjetas" -> SeccionTarjetas(
                    tarjetas = tarjetas,
                    nombreCuenta = nombre,
                    alRefrescar = { cargar() },
                    alListo = { texto -> mensaje = texto; mensajeOk = true; cargar() },
                    alError = { texto -> mensaje = texto; mensajeOk = false }
                )
                else -> SeccionSaldo(tarjetas = tarjetas, saldos = saldos, correo = correo)
            }

            Spacer(Modifier.height(20.dp))
            OutlinedButton(
                onClick = {
                    EnZonaCliente.cerrarSesion(context)
                    tarjetas = emptyList()
                    saldos = emptyMap()
                    nombre = ""
                    correo = ""
                    sesion = false
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Cerrar sesión", color = rojoMal, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            if (correo.isNotBlank()) {
                Text(correo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PantallaGuiaEnZona(onVolver: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        CabeceraEnZona(titulo = "Guia de EnZona", subtitulo = "Que hacer y en que orden", onVolver = onVolver)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            GuiaPaso(
                numero = "1",
                titulo = "Crea tu cuenta (solo la primera vez)",
                texto = "Toca el boton azul \u00abEntrar o registrarme en EnZona\u00bb. En la pagina que se abre, pulsa \u00abRegistrar ahora\u00bb y llena el formulario con tus datos: nombre y apellidos, carn\u00e9 de identidad, un correo o tu numero de movil, y una contrase\u00f1a. Escribe bien los caracteres de la imagen y pulsa REGISTRAR."
            )
            GuiaPaso(
                numero = "2",
                titulo = "Confirma tu cuenta",
                texto = "EnZona te envia un c\u00f3digo por SMS o al correo que pusiste. Escribelo donde la pagina te lo pida. Sin este paso la cuenta no queda activa."
            )
            GuiaPaso(
                numero = "3",
                titulo = "Entra con tu cuenta",
                texto = "En la misma p\u00e1gina pon tu usuario y tu contrase\u00f1a y autoriza el acceso. Al terminar vuelves solo a misServicios con la sesi\u00f3n abierta: tus claves nunca pasan por la app, se escriben \u00fanicamente en la p\u00e1gina de EnZona."
            )
            GuiaPaso(
                numero = "4",
                titulo = "Vincula tu tarjeta bancaria",
                texto = "Vuelve al men\u00fa del m\u00f3dulo EnZona y entra en \u00abMis tarjetas\u00bb. Toca \u00abVincular tarjeta\u00bb, elige tu banco y pon el n\u00famero de tarjeta (16 d\u00edgitos), el vencimiento (MMAA) y tu nombre igual que aparece en la tarjeta. EnZona te pedir\u00e1 2 celdas de tu tarjeta de coordenadas y 2 posiciones del PIN de la tarjeta: ten ambas a mano. Si te equivocas, vuelve a intentarlo: salen celdas distintas cada vez."
            )
            GuiaPaso(
                numero = "5",
                titulo = "Consulta tu saldo",
                texto = "En \u00abSaldo y tarjetas\u00bb ves cada tarjeta con su saldo disponible al momento, por internet, sin USSD ni mensajes."
            )
            GuiaPaso(
                numero = "6",
                titulo = "Transfiere a cualquier tarjeta",
                texto = "En \u00abTransferir\u00bb elige tu tarjeta de origen, pon la tarjeta del destinatario (16 d\u00edgitos), su celular, el importe y un concepto. Confirmas con tu contrase\u00f1a de pago y listo."
            )
            GuiaPaso(
                numero = "7",
                titulo = "Paga con QR",
                texto = "En \u00abPagar QR\u00bb escanea el c\u00f3digo de EnZona del comercio o de la persona (c\u00f3digos que empiezan por 01, 05 o 07), revisa a qui\u00e9n le vas a pagar, pon el importe si el QR no lo trae y confirma con tu contrase\u00f1a de pago."
            )
            GuiaNota(
                "Tu contrase\u00f1a de pago son 6 d\u00edgitos y la defines al crear la cuenta EnZona: es la que la app te pide en cada transferencia y pago. Si la olvidas, recup\u00e9rala desde la p\u00e1gina oficial de EnZona."
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onVolver,
                colors = ButtonDefaults.buttonColors(containerColor = acento),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Entendido, vamos all\u00e1", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun GuiaPaso(numero: String, titulo: String, texto: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(acento),
            contentAlignment = Alignment.Center
        ) {
            Text(numero, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(3.dp))
            Text(texto, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun GuiaNota(texto: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFEF3C7))
            .padding(14.dp)
    ) {
        Text("\u26a0\ufe0f Importante", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF92400E))
        Spacer(Modifier.height(4.dp))
        Text(texto, fontSize = 13.sp, color = Color(0xFF92400E), lineHeight = 18.sp)
    }
}

@Composable
private fun CabeceraEnZona(titulo: String, subtitulo: String, onVolver: () -> Unit, onAyuda: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(colorA, colorB)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .clickable { onVolver() },
                contentAlignment = Alignment.Center
            ) {
                Text("←", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(subtitulo, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
            if (onAyuda != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .clickable { onAyuda() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("\u2753", color = colorA, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SeccionSaldo(tarjetas: List<TarjetaZ>, saldos: Map<String, String>, correo: String) {
    Text(
        "💳 Mis tarjetas",
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    if (tarjetas.isEmpty()) {
        Text(
            "No hay tarjetas vinculadas en tu cuenta EnZona. Vincúlalas desde la app oficial de EnZona.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    tarjetas.forEach { t ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(acento.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) { Text("🏦", fontSize = 18.sp) }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(t.banco, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("•••• ${t.last4} · ${t.moneda}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    saldos[t.uuid] ?: "…",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (saldos[t.uuid] != null) verdeOk else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SeccionTransferir(
    tarjetas: List<TarjetaZ>,
    saldos: Map<String, String>,
    alListo: (String) -> Unit,
    alError: (String) -> Unit
) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var origen by remember { mutableStateOf("") }
    var panDestino by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var importe by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }
    var errorLocal by remember { mutableStateOf("") }

    val tarjetaOrigen = tarjetas.firstOrNull { it.uuid == origen }

    Text("💸 Transferir desde EnZona", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 8.dp))
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)
    ) {
        Text("Tarjeta de origen", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        if (tarjetas.isEmpty()) {
            Text("No tienes tarjetas en tu cuenta EnZona.", fontSize = 13.sp, color = rojoMal)
        }
        tarjetas.forEach { t ->
            val elegida = t.uuid == origen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (elegida) acento.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { origen = t.uuid }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (elegida) "🔵" else "⚪", fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${t.banco} •••• ${t.last4}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(saldos[t.uuid] ?: t.moneda, fontSize = 11.sp, color = verdeOk)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        CampoZ("Tarjeta del destinatario (16 dígitos)", panDestino, { panDestino = it.take(19) }, KeyboardType.Number)
        Spacer(Modifier.height(8.dp))
        CampoZ("Celular del destinatario", telefono, { telefono = it.take(8) }, KeyboardType.Phone)
        Spacer(Modifier.height(8.dp))
        CampoZ("Importe", importe, { importe = it }, KeyboardType.Decimal)
        Spacer(Modifier.height(8.dp))
        CampoZ("Concepto (opcional)", descripcion, { descripcion = it }, KeyboardType.Text)
        Spacer(Modifier.height(8.dp))
        CampoZ("Contraseña de pago (6 dígitos)", pin, { pin = it.take(6) }, KeyboardType.NumberPassword, secreto = true)
        if (errorLocal.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(errorLocal, color = rojoMal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                errorLocal = ""
                if (origen.isBlank()) { errorLocal = "Elige la tarjeta de origen"; return@Button }
                if (tarjetaOrigen == null) { errorLocal = "Tarjeta de origen no válida"; return@Button }
                enviando = true
                alcance.launch {
                    try {
                        var listo = false
                        withContext(Dispatchers.IO) {
                            withTimeoutOrNull(60000L) {
                                EnZonaCliente.transferirTarjeta(
                                    context, origen, panDestino, telefono,
                                    importe, tarjetaOrigen.moneda, descripcion, pin
                                )
                                listo = true
                            }
                        }
                        if (!listo) throw Exception("EnZona tardó demasiado en responder. NO reintentes sin revisar: la transferencia pudo salir; verifica el saldo o el historial.")
                        alListo("✅ Transferencia enviada")
                        panDestino = ""; telefono = ""; importe = ""; descripcion = ""; pin = ""
                    } catch (e: Exception) {
                        alError(e.message ?: "No se pudo transferir")
                    } finally {
                        enviando = false
                    }
                }
            },
            enabled = !enviando,
            colors = ButtonDefaults.buttonColors(containerColor = acento),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (enviando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
            else Text("💸 Transferir ahora", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SeccionQr(
    tarjetas: List<TarjetaZ>,
    resuelto: QrResuelto?,
    alEscanear: () -> Unit,
    alListo: (String) -> Unit,
    alError: (String) -> Unit,
    alLimpiar: () -> Unit
) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var origen by remember { mutableStateOf("") }
    var importe by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }
    var errorLocal by remember { mutableStateOf("") }

    Text("📷 Pagar con QR de EnZona", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 8.dp))

    resuelto?.let { r ->
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(verdeOk.copy(alpha = 0.10f)).padding(12.dp)
        ) {
            Text("🏪 ${r.nombre.ifBlank { "Comercio o persona" }}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = verdeOk)
            if (r.importe.isNotBlank()) Text("Importe del QR: ${r.importe} ${r.moneda}", fontSize = 12.sp, color = verdeOk)
            if (r.descripcion.isNotBlank()) Text(r.descripcion, fontSize = 12.sp, color = verdeOk)
        }
        Spacer(Modifier.height(10.dp))
    }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)
    ) {
        Text("Código de pago", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (resuelto != null) {
            Text(resuelto.codigo, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = alEscanear,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = acento)
            Spacer(Modifier.width(8.dp))
            Text("Escanear QR del comercio", color = acento, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("Tarjeta de origen", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        tarjetas.forEach { t ->
            val elegida = t.uuid == origen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (elegida) acento.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { origen = t.uuid }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(if (elegida) "🔵" else "⚪", fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                Text("${t.banco} •••• ${t.last4} · ${t.moneda}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(10.dp))
        CampoZ("Importe", importe, { importe = it }, KeyboardType.Decimal)
        Spacer(Modifier.height(8.dp))
        CampoZ("Contraseña de pago (6 dígitos)", pin, { pin = it.take(6) }, KeyboardType.NumberPassword, secreto = true)
        if (errorLocal.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(errorLocal, color = rojoMal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                errorLocal = ""
                if (resuelto == null) { errorLocal = "Escanea primero el QR de EnZona"; return@Button }
                if (origen.isBlank()) { errorLocal = "Elige la tarjeta de origen"; return@Button }
                enviando = true
                alcance.launch {
                    try {
                        val moneda = tarjetas.firstOrNull { it.uuid == origen }?.moneda ?: "CUP"
                        var listo = false
                        withContext(Dispatchers.IO) {
                            withTimeoutOrNull(60000L) {
                                EnZonaCliente.pagarCodigo(
                                    context, origen, resuelto.codigo, "", importe, moneda,
                                    resuelto.descripcion, pin
                                )
                                listo = true
                            }
                        }
                        if (!listo) throw Exception("EnZona tardó demasiado en responder. NO repitas el pago sin revisar: pudo salir; verifica el saldo o el historial.")
                        alListo("✅ Pago realizado")
                        importe = ""; pin = ""
                        alLimpiar()
                    } catch (e: Exception) {
                        alError(e.message ?: "No se pudo pagar")
                    } finally {
                        enviando = false
                    }
                }
            },
            enabled = !enviando,
            colors = ButtonDefaults.buttonColors(containerColor = acento),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (enviando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
            else Text("🛒 Pagar ahora", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SeccionTarjetas(
    tarjetas: List<TarjetaZ>,
    nombreCuenta: String,
    alRefrescar: () -> Unit,
    alListo: (String) -> Unit,
    alError: (String) -> Unit
) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var bancos by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var coords by remember { mutableStateOf<JSONObject?>(null) }
    var bancoIdx by remember { mutableStateOf(-1) }
    var pan by remember { mutableStateOf("") }
    var vencimiento by remember { mutableStateOf("") }
    var titular by remember { mutableStateOf(nombreCuenta) }
    var r1 by remember { mutableStateOf("") }
    var r2 by remember { mutableStateOf("") }
    var r3 by remember { mutableStateOf("") }
    var r4 by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var errorLocal by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        ocupado = true
        try {
            val listaBancos = withContext(Dispatchers.IO) {
                val arr = EnZonaCliente.bancos(context)
                val salida = mutableListOf<Pair<String, String>>()
                for (i in 0 until arr.length()) {
                    val fila = arr.getJSONObject(i)
                    val nom = fila.optString("name", "")
                    val cert = fila.optString("certificate", "")
                    if (nom.isNotBlank() && cert.isNotBlank()) salida.add(nom to cert)
                }
                salida
            }
            bancos = listaBancos
            coords = withContext(Dispatchers.IO) { EnZonaCliente.coordenadas(context) }
        } catch (e: Exception) {
            errorLocal = e.message ?: "No se pudo cargar el catalogo de bancos"
        } finally {
            ocupado = false
        }
    }

    Text("💳 Mis tarjetas de EnZona", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 8.dp))

    if (tarjetas.isEmpty()) {
        Text(
            "No hay tarjetas vinculadas a\u00fan. A\u00f1ade la tuya abajo con tu tarjeta de coordenadas.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    tarjetas.forEach { t ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${t.banco} •••• ${t.last4}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("${t.moneda} · ${t.titular.ifBlank { "tarjeta" }}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "⭐",
                fontSize = 18.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        ocupado = true
                        alcance.launch {
                            try {
                                withContext(Dispatchers.IO) { EnZonaCliente.tarjetaPredeterminada(context, t.uuid) }
                                alListo("⭐ ${t.banco} •••• ${t.last4} es ahora tu tarjeta predeterminada")
                            } catch (e: Exception) {
                                alError(e.message ?: "No se pudo marcar como predeterminada")
                            } finally { ocupado = false }
                        }
                    }
                    .padding(6.dp)
            )
            Text(
                "🗑",
                fontSize = 18.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        ocupado = true
                        alcance.launch {
                            try {
                                withContext(Dispatchers.IO) { EnZonaCliente.quitarTarjeta(context, t.uuid) }
                                alListo("Tarjeta •••• ${t.last4} quitada de tu cuenta")
                            } catch (e: Exception) {
                                alError(e.message ?: "No se pudo quitar la tarjeta")
                            } finally { ocupado = false }
                        }
                    }
                    .padding(6.dp)
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    Text("➕ Añadir una tarjeta", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
    Text(
        "Ten a mano tu tarjeta bancaria y su PIN: EnZona pedirá 2 celdas de la tarjeta de coordenadas y 2 posiciones del PIN.",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp)
    )
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)
    ) {
        if (bancos.isEmpty() && errorLocal.isBlank()) {
            Text("Cargando bancos...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (bancos.isNotEmpty()) {
            Text("Banco", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                bancos.forEachIndexed { i, (nom, _) ->
                    val elegido = i == bancoIdx
                    Text(
                        nom,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (elegido) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (elegido) acento else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { bancoIdx = i }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        CampoZ("Tarjeta (16 dígitos)", pan, { pan = it.take(19) }, KeyboardType.Number)
        Spacer(Modifier.height(8.dp))
        CampoZ("Vencimiento (MMAA)", vencimiento, { vencimiento = it.take(4) }, KeyboardType.Number)
        Spacer(Modifier.height(8.dp))
        CampoZ("Titular (nombre y apellidos)", titular, { titular = it }, KeyboardType.Text)
        Spacer(Modifier.height(12.dp))
        val c = coords
        if (c != null) {
            Text("Tarjeta de coordenadas y PIN", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            CampoZ(c.optString("C1", "Coordenada 1"), r1, { r1 = it.take(2) }, KeyboardType.Number)
            Spacer(Modifier.height(8.dp))
            CampoZ(c.optString("C2", "Coordenada 2"), r2, { r2 = it.take(2) }, KeyboardType.Number)
            Spacer(Modifier.height(8.dp))
            CampoZ(c.optString("P1", "Posición PIN 1"), r3, { r3 = it.take(1) }, KeyboardType.Number)
            Spacer(Modifier.height(8.dp))
            CampoZ(c.optString("P2", "Posición PIN 2"), r4, { r4 = it.take(1) }, KeyboardType.Number)
        } else if (errorLocal.isBlank()) {
            Text("Cargando coordenadas...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (errorLocal.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(errorLocal, color = rojoMal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                errorLocal = ""
                val c2 = coords
                if (bancoIdx < 0 || bancoIdx >= bancos.size) { errorLocal = "Elige el banco de la tarjeta"; return@Button }
                if (c2 == null) { errorLocal = "Las coordenadas aún no cargaron"; return@Button }
                ocupado = true
                errorLocal = ""
                alcance.launch {
                    try {
                        var listo = false
                        withContext(Dispatchers.IO) {
                            withTimeoutOrNull(60000L) {
                                EnZonaCliente.agregarTarjeta(
                                    context, pan, vencimiento, titular,
                                    bancos[bancoIdx].second, c2, listOf(r1, r2, r3, r4)
                                )
                                listo = true
                            }
                        }
                        if (!listo) throw Exception("EnZona tardó demasiado en responder. Revisa tu internet e inténtalo de nuevo (la tarjeta pudo quedar vinculada; revísalo en la lista de arriba).")
                        alListo("✅ Tarjeta enviada a EnZona; si los datos coinciden queda vinculada")
                        pan = ""; vencimiento = ""; r1 = ""; r2 = ""; r3 = ""; r4 = ""
                        coords = withContext(Dispatchers.IO) { EnZonaCliente.coordenadas(context) }
                        alRefrescar()
                    } catch (e: Exception) {
                        val texto = e.message ?: "No se pudo añadir la tarjeta"
                        errorLocal = texto
                        alError(texto)
                    } finally { ocupado = false }
                }
            },
            enabled = !ocupado,
            colors = ButtonDefaults.buttonColors(containerColor = acento),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (ocupado) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Vinculando... espera unos segundos", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            } else {
                Text("🔗 Vincular tarjeta", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CampoZ(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    tipo: KeyboardType,
    secreto: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta, fontSize = 13.sp) },
        singleLine = true,
        visualTransformation = if (secreto) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = tipo),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = acento,
            focusedLabelColor = acento,
            cursorColor = acento
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
