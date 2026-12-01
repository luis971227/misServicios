package com.luis971227.miservicios.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.SideEffect
import com.luis971227.miservicios.abrirEnlace
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.data.ModuloApp
import com.luis971227.miservicios.data.OpcionMenu
import com.luis971227.miservicios.marcarCodigo
import com.luis971227.miservicios.ui.enzona.PantallaEnZona
import com.luis971227.miservicios.ui.etecsa.PantallaCompras
import com.luis971227.miservicios.ui.transfermovil.PantallaContactos
import com.luis971227.miservicios.ui.transfermovil.PantallaPagos
import com.luis971227.miservicios.ui.transfermovil.PantallaPagoElectricidad
import com.luis971227.miservicios.data.Perfil
import com.luis971227.miservicios.ui.transfermovil.PantallaPerfil
import com.luis971227.miservicios.ui.transfermovil.PantallaGiroPostal
import com.luis971227.miservicios.ui.transfermovil.PantallaPagoLinea
import com.luis971227.miservicios.util.TransfermovilUssd
import com.luis971227.miservicios.ui.transfermovil.PantallaTransferir
import com.luis971227.miservicios.util.AsistenteUssd

@Composable
fun PantallaModulo(modulo: ModuloApp, onPantallaAbierta: (Boolean) -> Unit = {}) {
    // Cada modulo usa su color propio en el tema: focus de los campos, botones y acentos
    val esquemaModulo = MaterialTheme.colorScheme.copy(primary = Color(modulo.colorA.toInt()))
    MaterialTheme(colorScheme = esquemaModulo) {
        ContenidoModulo(modulo, onPantallaAbierta)
    }
}

@Composable
private fun ContenidoModulo(modulo: ModuloApp, onPantallaAbierta: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    var abierta by remember(modulo.id) { mutableStateOf<OpcionMenu?>(null) }
    var entradaPara by remember { mutableStateOf<OpcionMenu?>(null) }
    var textoEntrada by remember { mutableStateOf("") }
    var textosMulti by remember { mutableStateOf(listOf<String>()) }
    var comprasAbierta by remember(modulo.id) { mutableStateOf(false) }
    var comprasInicio by remember(modulo.id) { mutableStateOf("raiz") }
    BackHandler(enabled = abierta != null && !comprasAbierta) { abierta = null }

    val prefs = context.getSharedPreferences("miservicios", Context.MODE_PRIVATE)
    var autenticado by remember(modulo.id) { mutableStateOf(prefs.getBoolean("autenticado_" + modulo.id, false)) }
    fun guardarAutenticado(valor: Boolean) {
        prefs.edit().putBoolean("autenticado_" + modulo.id, valor).apply()
        autenticado = valor
        abierta = null
    }
    val requiereAutenticacion = modulo.id == "tmv"
    val opcionesVisibles = if (requiereAutenticacion && !autenticado) {
        modulo.opciones.filter { it.id == "autenticar" }
    } else {
        modulo.opciones
    }

    var perfilAbierto by remember(modulo.id) { mutableStateOf(false) }
    var contactosAbierta by remember(modulo.id) { mutableStateOf(false) }
    var pagosAbierta by remember(modulo.id) { mutableStateOf(false) }
    var pagosServicioInicial by remember(modulo.id) { mutableStateOf("") }
    var saldoMonedasAbierto by remember(modulo.id) { mutableStateOf(false) }
    var operacionesAbierto by remember(modulo.id) { mutableStateOf(false) }
    var limiteMonedasAbierto by remember(modulo.id) { mutableStateOf(false) }
    var cambiarPinAbierto by remember(modulo.id) { mutableStateOf(false) }
    var giroAbierto by remember(modulo.id) { mutableStateOf(false) }
    var pagoLineaAbierto by remember(modulo.id) { mutableStateOf(false) }
    var enzonaAbierto by remember(modulo.id) { mutableStateOf(false) }
    var enzonaInicio by remember(modulo.id) { mutableStateOf("saldo") }
    var ayudaAbierta by remember(modulo.id) { mutableStateOf(false) }
    var asistenteAbierta by remember(modulo.id) { mutableStateOf(false) }
    var transferAbierta by remember(modulo.id) { mutableStateOf(false) }
    var transferResumen by remember(modulo.id) { mutableStateOf<Pair<String, String>?>(null) }

    var codigoPendiente by remember { mutableStateOf<String?>(null) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        codigoPendiente?.let { marcarCodigo(context, it, concedido) }
        codigoPendiente = null
    }

    var bancoTmv by remember(modulo.id) { mutableStateOf(prefs.getString("banco_tmv", "03") ?: "03") }
    fun ajustarBanco(codigo: String): String {
        if (modulo.id != "tmv") return codigo
        return codigo
            .replace(Regex("(\\*444\\*40\\*)\\d{2}#"), "${'$'}1" + bancoTmv + "#")
            .replace(Regex("(\\*444\\*49\\*)\\d{2}"), "${'$'}1" + bancoTmv)
    }
    fun marcar(codigo: String) {
        val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        if (concedido) {
            marcarCodigo(context, ajustarBanco(codigo), true)
        } else {
            codigoPendiente = ajustarBanco(codigo)
            pedirPermiso.launch(Manifest.permission.CALL_PHONE)
        }
    }

    SideEffect {
        onPantallaAbierta(perfilAbierto || contactosAbierta || pagosAbierta || ayudaAbierta || asistenteAbierta || transferAbierta || comprasAbierta || giroAbierto || pagoLineaAbierto || enzonaAbierto || abierta != null)
    }

    val opcion = abierta
    if (perfilAbierto) {
        PantallaPerfil(onVolver = { perfilAbierto = false })
    } else if (contactosAbierta) {
        PantallaContactos(onVolver = { contactosAbierta = false })
    } else if (pagosAbierta) {
        if (pagosServicioInicial == "electricidad" || pagosServicioInicial == "fijo" || pagosServicioInicial == "gas") {
            PantallaPagoElectricidad(
                onVolver = { pagosAbierta = false },
                onPagar = { cadena ->
                    pagosAbierta = false
                    marcar(cadena)
                },
                servicio = pagosServicioInicial
            )
        } else {
            PantallaPagos(
                onVolver = { pagosAbierta = false },
                onPagar = { cadena ->
                    pagosAbierta = false
                    marcar(cadena)
                },
                servicioInicial = pagosServicioInicial
            )
        }
    } else if (ayudaAbierta) {
        PantallaAyuda(modulo = modulo, opciones = opcionesVisibles, onVolver = { ayudaAbierta = false })
    } else if (asistenteAbierta) {
        PantallaAsistenteIa(
            modulo = modulo,
            opciones = opcionesVisibles,
            onVolver = { asistenteAbierta = false },
            onMarcar = { codigo ->
                asistenteAbierta = false
                marcar(codigo)
            },
            onAbrirPantalla = { pantalla ->
                asistenteAbierta = false
                when {
                    pantalla == "transferir" -> transferAbierta = true
                    pantalla == "contactos" -> contactosAbierta = true
                    pantalla == "pagos" -> {
                        pagosServicioInicial = ""
                        pagosAbierta = true
                    }
                    pantalla == "perfil" -> perfilAbierto = true
                    pantalla.startsWith("detalle:") -> {
                        val idDetalle = pantalla.removePrefix("detalle:")
                        abierta = modulo.opciones.firstOrNull { it.id == idDetalle }
                    }
                }
            }
        )
    } else if (transferAbierta) {
        PantallaTransferir(
            onVolver = { transferAbierta = false },
            onTransferir = { destino, detalle ->
                transferAbierta = false
                transferResumen = destino to detalle
                val banco = prefs.getString("banco_tmv", "03") ?: "03"
                val monto = prefs.getString("asistente_monto", "") ?: ""
                val telefono = prefs.getString("asistente_telefono", "") ?: ""
                val moneda = prefs.getString("asistente_moneda", "CUP") ?: "CUP"
                val concepto = prefs.getString("asistente_concepto", "") ?: ""
                val origen = prefs.getString("asistente_origen", "") ?: ""
                val enviarMovil = prefs.getString("asistente_enviar_movil", "0") == "1"
                val omitirSaldo = prefs.getString("asistente_omitir_saldo", "0") == "1"
                val directa = TransfermovilUssd.construirTransferencia(banco, destino, monto, moneda, telefono, concepto, origen, enviarMovil, omitirSaldo)
                marcar(directa ?: "*444*45#")
            }
        )
    } else if (comprasAbierta) {
        PantallaCompras(
            inicioId = comprasInicio,
            onVolver = { comprasAbierta = false },
            onMarcar = { marcar(it) }
        )
    } else if (giroAbierto) {
        PantallaGiroPostal(
            onVolver = { giroAbierto = false },
            onEnviar = { cadena ->
                giroAbierto = false
                marcar(cadena)
            }
        )
    } else if (pagoLineaAbierto) {
        PantallaPagoLinea(
            onVolver = { pagoLineaAbierto = false },
            onPagar = { cadena ->
                pagoLineaAbierto = false
                marcar(cadena)
            }
        )
    } else if (enzonaAbierto) {
        PantallaEnZona(
            inicioId = enzonaInicio,
            onVolver = { enzonaAbierto = false }
        )
    } else if (opcion == null) {
        MenuModulo(
            modulo = modulo,
            opciones = opcionesVisibles,
            bloqueado = requiereAutenticacion && !autenticado,
            transferResumen = transferResumen,
            bancoTmv = if (modulo.id == "tmv") bancoTmv else "",
            onBanco = { codigo ->
                bancoTmv = codigo
                prefs.edit().putString("banco_tmv", codigo).apply()
            },
            onOcultarTransfer = {
                transferResumen = null
                prefs.edit().putBoolean("asistente_activo", false).apply()
            },
            onToque = { tocada ->
                when {
                    tocada.id == "consultar-saldo" -> saldoMonedasAbierto = true
                    tocada.id == "ultimas-operaciones" -> operacionesAbierto = true
                    tocada.id == "consultar-limite" -> limiteMonedasAbierto = true
                    tocada.id == "cambiar-pin" -> cambiarPinAbierto = true
                    tocada.pantalla == "transferir" -> transferAbierta = true
                    tocada.pantalla == "perfil" -> perfilAbierto = true
                    tocada.pantalla == "contactos" -> contactosAbierta = true
                    tocada.pantalla == "giro" -> giroAbierto = true
                    tocada.pantalla == "pago-linea" -> pagoLineaAbierto = true
                    tocada.pantalla == "enzona" -> {
                        enzonaInicio = tocada.inicio ?: "saldo"
                        enzonaAbierto = true
                    }
                    tocada.pantalla == "pagos" -> {
                        pagosServicioInicial = tocada.inicio ?: ""
                        pagosAbierta = true
                    }
                    tocada.pantalla == "compras" -> {
                        comprasInicio = tocada.inicio ?: "raiz"
                        comprasAbierta = true
                    }
                    tocada.pendiente -> abierta = tocada
                    tocada.entrada != null || tocada.entradas.isNotEmpty() -> {
                        entradaPara = tocada
                        textoEntrada = ""
                        textosMulti = List(tocada.entradas.size) { "" }
                    }
                    tocada.codigos.size > 1 -> abierta = tocada
                    tocada.codigos.isNotEmpty() -> {
                        marcar(tocada.codigos.first())
                        if (requiereAutenticacion) {
                            if (tocada.id == "autenticar") guardarAutenticado(true)
                            if (tocada.id == "cerrar-sesion") guardarAutenticado(false)
                        }
                    }
                    else -> abierta = tocada
                }
            },
            onVerPasos = { abierta = it },
            onAyuda = { ayudaAbierta = true },
            onAsistente = { asistenteAbierta = true }
        )
    } else {
        DetalleOpcion(
            modulo = modulo,
            opcion = opcion,
            onMarcar = { codigo ->
                marcar(codigo)
                if (requiereAutenticacion && opcion.id == "autenticar") guardarAutenticado(true)
            },
            onPedirEntrada = { opcionEntrada ->
                entradaPara = opcionEntrada
                textoEntrada = ""
                textosMulti = List(opcionEntrada.entradas.size) { "" }
            },
            onAbrir = { abrirEnlace(context, it) },
            onVolver = { abierta = null }
        )
    }

    entradaPara?.let { opcionEntrada ->
        AlertDialog(
            onDismissRequest = { entradaPara = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(opcionEntrada.emoji, fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        opcionEntrada.titulo,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(16.dp))
                    if (opcionEntrada.entradas.isNotEmpty()) {
                        opcionEntrada.entradas.forEachIndexed { i, etiqueta ->
                            Column(Modifier.fillMaxWidth()) {
                                Text(
                                    etiqueta,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = textosMulti.getOrElse(i) { "" },
                                    onValueChange = { v ->
                                        textosMulti = textosMulti.toMutableList().also { lista ->
                                            while (lista.size < opcionEntrada.entradas.size) lista.add("")
                                            lista[i] = v
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                opcionEntrada.entrada ?: "Valor",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = textoEntrada,
                                onValueChange = { textoEntrada = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = if (opcionEntrada.entradas.isNotEmpty()) {
                        textosMulti.size >= opcionEntrada.entradas.size && textosMulti.all { it.isNotBlank() }
                    } else {
                        textoEntrada.isNotBlank()
                    },
                    onClick = {
                        if (opcionEntrada.id == "autenticar") {
                            val pinAuth = textosMulti.getOrElse(0) { "" }.trim()
                            prefs.edit()
                                .putString("asistente_pin", pinAuth)
                                .putLong("asistente_pin_ts", System.currentTimeMillis())
                                .apply()
                            entradaPara = null
                            val directa = TransfermovilUssd.construirAutenticacion(bancoTmv, pinAuth)
                            marcar(directa ?: "*444*40*03#")
                            guardarAutenticado(true)
                            return@TextButton
                        }
                        var codigo = opcionEntrada.plantilla ?: "{0}"
                        if (opcionEntrada.entradas.isNotEmpty()) {
                            textosMulti.forEachIndexed { i, valor ->
                                codigo = codigo.replace("{$i}", valor.trim())
                            }
                        } else {
                            codigo = codigo.replace("{0}", textoEntrada.trim())
                        }
                        entradaPara = null
                        marcar(codigo)
                    }
                ) { Text(if (opcionEntrada.id == "autenticar") "Autenticar" else "Marcar") }
            },
            dismissButton = {
                TextButton(onClick = { entradaPara = null }) { Text("Cancelar") }
            }
        )
    }

    if (saldoMonedasAbierto) {
        val tarjetaPerfil = remember(modulo.id) {
            Perfil.leer(context).tarjeta.replace("-", "").replace(" ", "")
        }
        val tarjetaOrigenGuardada = remember(modulo.id) {
            context.getSharedPreferences("miservicios", 0)
                .getStringSet("tarjetas_origen", emptySet()).orEmpty()
                .map { it.replace("-", "").replace(" ", "") }
                .firstOrNull { it.length == 16 && it.all { c -> c.isDigit() } } ?: ""
        }
        val tarjetaSaldo = if (tarjetaPerfil.length == 16 && tarjetaPerfil.all { it.isDigit() }) tarjetaPerfil else tarjetaOrigenGuardada
        AlertDialog(
            onDismissRequest = { saldoMonedasAbierto = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("\uD83D\uDCB0", fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Consultar saldo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "\u00BFEn qu\u00E9 moneda quieres consultar?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tarjetaSaldo.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Desde la tarjeta \u2022\u2022\u2022\u2022 " + tarjetaSaldo.takeLast(4),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            Triple("1", "CUP", "\uD83C\uDDE8\uD83C\uDDFA"),
                            Triple("2", "CUC", "\uD83D\uDCB5"),
                            Triple("3", "USD", "\uD83D\uDCB3")
                        ).forEach { (num, nombre, emoji) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        saldoMonedasAbierto = false
                                        if (tarjetaSaldo.isNotBlank()) {
                                            val directa = TransfermovilUssd.construirSaldo(num, tarjetaSaldo)
                                            marcar(directa ?: "*444*58#")
                                        } else {
                                            marcar("*444*58#")
                                        }
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(emoji, fontSize = 22.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(nombre, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { saldoMonedasAbierto = false }) { Text("Cerrar") }
            }
        )
    }

    if (operacionesAbierto) {
        var tipoOper by remember { mutableStateOf("1") }
        var monedaOper by remember { mutableStateOf("CUP") }
        AlertDialog(
            onDismissRequest = { operacionesAbierto = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("\uD83E\uDDFE", fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "\u00DAltimas operaciones",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "\u00BFDe qu\u00E9 servicio quieres ver las operaciones?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val filasOper: List<List<Pair<String, String>>> = listOf(
                            listOf("1" to "Todas", "2" to "Telecom", "3" to "El\u00e9ctrica"),
                            listOf("4" to "Aguas", "5" to "Transferencias", "6" to "ONAT"),
                            listOf("7" to "Recarga m\u00f3vil", "8" to "Microrecarga", "9" to "Recarga Nauta"),
                            listOf("10" to "Gas", "11" to "Giro postal", "12" to "Pago en l\u00ednea")
                        )
                        filasOper.forEach { fila ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                fila.forEach { (num, nombre) ->
                                    val elegido = tipoOper == num
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { tipoOper = num },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (elegido) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                        }
                                    ) {
                                        Text(
                                            nombre,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            color = if (elegido) {
                                                Color.White
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "\u00BFEn qu\u00E9 moneda?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("CUP", "CUC", "USD").forEach { nombre ->
                            val elegido = monedaOper == nombre
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { monedaOper = nombre },
                                shape = RoundedCornerShape(14.dp),
                                color = if (elegido) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                }
                            ) {
                                Text(
                                    nombre,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = if (elegido) {
                                        Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    operacionesAbierto = false
                    val directa = TransfermovilUssd.construirUltimasOperaciones(tipoOper, monedaOper)
                    marcar(directa ?: "*444*48#")
                }) { Text("Consultar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { operacionesAbierto = false }) { Text("Cerrar") }
            }
        )
    }

    if (limiteMonedasAbierto) {
        val tarjetaLimite = remember(modulo.id) {
            Perfil.leer(context).tarjeta.replace("-", "").replace(" ", "")
        }
        AlertDialog(
            onDismissRequest = { limiteMonedasAbierto = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("\uD83D\uDCCA", fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Consultar l\u00edmite",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "\u00BFEn qu\u00E9 moneda quieres consultar?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tarjetaLimite.length == 16 && tarjetaLimite.all { it.isDigit() }) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Desde la tarjeta \u2022\u2022\u2022\u2022 " + tarjetaLimite.takeLast(4),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            Triple("1", "CUP", "\uD83C\uDDE8\uD83C\uDDFA"),
                            Triple("2", "CUC", "\uD83D\uDCB5"),
                            Triple("3", "USD", "\uD83D\uDCB3")
                        ).forEach { (num, nombre, emoji) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        limiteMonedasAbierto = false
                                        val directa = TransfermovilUssd.construirLimite(num, tarjetaLimite)
                                        marcar(directa ?: "*444*62#")
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(emoji, fontSize = 22.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(nombre, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { limiteMonedasAbierto = false }) { Text("Cerrar") }
            }
        )
    }

    if (cambiarPinAbierto) {
        var pinNuevo by remember { mutableStateOf("") }
        var pinRepite by remember { mutableStateOf("") }
        val pinOk = pinNuevo.length == 4 && pinNuevo.all { it.isDigit() } && pinNuevo == pinRepite
        AlertDialog(
            onDismissRequest = { cambiarPinAbierto = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("\uD83D\uDD11", fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Cambiar PIN",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            "PIN nuevo (4 d\u00edgitos)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = pinNuevo,
                            onValueChange = { v -> if (v.length <= 4) pinNuevo = v },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            "Repite el PIN nuevo",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = pinRepite,
                            onValueChange = { v -> if (v.length <= 4) pinRepite = v },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (pinRepite.isNotBlank() && pinNuevo != pinRepite) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Los PIN no coinciden",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB3261E)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pinOk,
                    onClick = {
                        cambiarPinAbierto = false
                        val directa = TransfermovilUssd.construirCambiarPin(pinNuevo)
                        marcar(directa ?: "*444*69#")
                    }
                ) { Text("Cambiar PIN", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { cambiarPinAbierto = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun MenuModulo(
    modulo: ModuloApp,
    opciones: List<OpcionMenu>,
    bloqueado: Boolean,
    transferResumen: Pair<String, String>?,
    bancoTmv: String = "",
    onBanco: (String) -> Unit = {},
    onOcultarTransfer: () -> Unit,
    onToque: (OpcionMenu) -> Unit,
    onVerPasos: (OpcionMenu) -> Unit,
    onAyuda: () -> Unit = {},
    onAsistente: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        CabeceraModulo(modulo, onAyuda)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-24).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (modulo.id == "tmv" && bancoTmv.isNotEmpty()) {
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "\ud83c\udfe6 MI BANCO",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple("01", "BPA", "Banco de Crédito"),
                                Triple("02", "Bandec", "Banco de Desarrollo"),
                                Triple("03", "Banmet", "Metropolitano")
                            ).forEach { (codigo, nombre, completo) ->
                                val elegido = bancoTmv == codigo
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (elegido) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onBanco(codigo) }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (elegido) Color.White.copy(alpha = 0.22f)
                                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                codigo,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (elegido) Color.White else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            nombre,
                                            fontWeight = FontWeight.Bold,
                                            color = if (elegido) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            if (elegido) "\u2713  " + completo else completo,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            color = if (elegido) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            "Se usa al autenticarte y registrar tu tarjeta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (transferResumen != null) {
                val resumen = transferResumen!!
                val portapapeles = LocalContext.current
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFE7F5EF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "📤 Transfieres a:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A5C46)
                            )
                            Text(
                                resumen.first,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A5C46)
                            )
                            Text(
                                resumen.second,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF3A6B5C)
                            )
                            Text(
                                "Toca copiar y pega en el diálogo del banco (mantén pulsado el campo).",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF3A6B5C)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                TextButton(
                                    onClick = {
                                        val cm = portapapeles.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("destino", resumen.first))
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        "📋 Copiar número",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A5C46)
                                    )
                                }
                                val monto = Regex("Monto: ([0-9.,]+)").find(resumen.second)?.groupValues?.getOrNull(1)
                                if (monto != null) {
                                    TextButton(
                                        onClick = {
                                            val cm = portapapeles.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("monto", monto))
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            "💵 Copiar monto",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A5C46)
                                        )
                                    }
                                }
                                val concepto = Regex("Concepto: (.+)$").find(resumen.second)?.groupValues?.getOrNull(1)
                                if (concepto != null) {
                                    TextButton(
                                        onClick = {
                                            val cm = portapapeles.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("mensaje", concepto))
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            "✉️ Copiar mensaje",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A5C46)
                                        )
                                    }
                                }
                            }
                            val asistenteListo = remember { AsistenteUssd.estaActivo(portapapeles) }
                            Text(
                                if (asistenteListo)
                                    "🤖 Asistente activo: rellena los campos del banco por ti. Revisa y dale Enviar."
                                else
                                    "🤖 Activa el asistente y la app rellena los campos del banco por ti.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF3A6B5C)
                            )
                            if (!asistenteListo) {
                                TextButton(
                                    onClick = {
                                        portapapeles.startActivity(
                                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        "⚙️ Activar asistente",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A5C46)
                                    )
                                }
                            }
                        }
                        TextButton(onClick = onOcultarTransfer) { Text("✕") }
                    }
                }
            }
            if (bloqueado) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8EE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "🔒 Sesión bloqueada",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A6B0F)
                        )
                        Text(
                            "Autentica tu tarjeta para desbloquear todas las operaciones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF7A5A22)
                        )
                    }
                }
            }
            opciones.forEach { opcion ->
                TarjetaOpcion(opcion = opcion, onToque = onToque, onVerPasos = onVerPasos)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    modulo.nota.ifBlank { Modulos.nota },
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CabeceraModulo(modulo: ModuloApp, onAyuda: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(modulo.colorA.toInt()), Color(modulo.colorB.toInt()))
                )
            )
            .padding(bottom = 44.dp)
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .align(Alignment.TopEnd)
        )
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .align(Alignment.BottomStart)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 2.dp, end = 12.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f))
                .clickable { onAyuda() },
            contentAlignment = Alignment.Center
        ) {
            Text("\u2753", fontSize = 14.sp, color = Color.White)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 42.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(modulo.emoji, fontSize = 30.sp)
            }
            Column(
                modifier = Modifier.padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    modulo.titulo,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    modulo.presentacion,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun TarjetaOpcion(opcion: OpcionMenu, onToque: (OpcionMenu) -> Unit, onVerPasos: (OpcionMenu) -> Unit) {
    val acento = Color(opcion.color.toInt())
    val directa = !opcion.pendiente && opcion.codigos.isNotEmpty() && opcion.entrada == null && opcion.entradas.isEmpty()
    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToque(opcion) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            AvatarOpcion(opcion.emoji, acento)
            Column(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    opcion.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (opcion.descripcion.isNotBlank()) {
                    Text(
                        opcion.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (opcion.codigos.isNotEmpty() && !opcion.ocultarCodigos) {
                    Text(
                        opcion.codigos.joinToString("  ·  "),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = acento
                    )
                }
                if (opcion.plantilla != null && !opcion.ocultarCodigos) {
                    Text(
                        opcion.plantilla.replace("{0}", "CÓDIGO"),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = acento
                    )
                }
                if (opcion.pendiente) {
                    ChipPendiente()
                }
                if (directa) {
                    Text(
                        "ℹ️ Ver pasos",
                        style = MaterialTheme.typography.labelMedium,
                        color = acento,
                        modifier = Modifier.clickable { onVerPasos(opcion) }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(acento.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "›",
                    color = acento,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AvatarOpcion(emoji: String, acento: Color) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(acento.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 22.sp)
    }
}

@Composable
private fun ChipPendiente() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFFFF3DB),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Text(
            "⏳ Pendiente de la guía",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9A6B0F),
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DetalleOpcion(
    modulo: ModuloApp,
    opcion: OpcionMenu,
    onMarcar: (String) -> Unit,
    onPedirEntrada: (OpcionMenu) -> Unit,
    onAbrir: (String) -> Unit,
    onVolver: () -> Unit
) {
    val acento = Color(opcion.color.toInt())
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(modulo.colorA.toInt()), Color(modulo.colorB.toInt()))
                    )
                )
                .padding(bottom = 26.dp)
        ) {
            Column(modifier = Modifier.padding(start = 8.dp, end = 20.dp, top = 10.dp)) {
                TextButton(
                    onClick = onVolver,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                ) {
                    Text("‹ Volver al menú", fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) { Text(opcion.emoji, fontSize = 27.sp) }
                    Column(
                        modifier = Modifier.padding(start = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            opcion.titulo,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (opcion.descripcion.isNotBlank()) {
                            Text(
                                opcion.descripcion,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-18).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (opcion.pendiente) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8EE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "⏳ En preparación",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A6B0F)
                        )
                        Text(
                            "Esta opción se completará con la guía y los códigos que se pasen al proyecto.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF7A5A22)
                        )
                    }
                }
            }

            if (opcion.entrada != null && opcion.plantilla != null) {
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            opcion.entrada.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        if (!opcion.ocultarCodigos) {
                            Text(
                                opcion.plantilla.replace("{0}", "····"),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = acento
                            )
                        }
                        Button(
                            onClick = { onPedirEntrada(opcion) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = acento),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "⌨️ Escribir código y marcar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (opcion.entradas.isNotEmpty() && opcion.plantilla != null) {
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        opcion.entradas.forEach { etiqueta ->
                            Text(
                                etiqueta.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                        if (!opcion.ocultarCodigos) {
                            Text(
                                opcion.plantilla
                                    .replace("{0}", "···")
                                    .replace("{1}", "···")
                                    .replace("{2}", "···"),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = acento
                            )
                        }
                        Button(
                            onClick = { onPedirEntrada(opcion) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = acento),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "⌨️ Completar y marcar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (opcion.entrada == null && opcion.entradas.isEmpty() && opcion.codigos.isNotEmpty()) {
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (opcion.ocultarCodigos) {
                            opcion.codigos.forEachIndexed { i, codigo ->
                                Button(
                                    onClick = { onMarcar(codigo) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = acento),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val etiqueta = opcion.etiquetas.getOrNull(i)
                                    Text(
                                        if (etiqueta != null) "Marcar con " + etiqueta else "Marcar ahora",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            Text(
                                if (opcion.codigos.size > 1) "C\u00d3DIGOS" else "C\u00d3DIGO USSD",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            opcion.codigos.forEach { codigo ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = acento.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        codigo,
                                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = acento
                                    )
                                }
                                Button(
                                    onClick = { onMarcar(codigo) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = acento),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "\ud83d\udcf2 Marcar $codigo",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (opcion.pasos.isNotEmpty()) {
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "PASOS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        opcion.pasos.forEachIndexed { i, paso ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(acento.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${i + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = acento
                                    )
                                }
                                Text(
                                    paso,
                                    modifier = Modifier.padding(start = 12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            opcion.enlace?.let { url ->
                OutlinedButton(
                    onClick = { onAbrir(url) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "🌐 Abrir portal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
