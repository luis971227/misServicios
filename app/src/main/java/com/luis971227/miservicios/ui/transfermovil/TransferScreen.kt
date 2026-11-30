package com.luis971227.miservicios.ui.transfermovil

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.luis971227.miservicios.data.CuentaGuardada
import com.luis971227.miservicios.data.Cuentas
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.data.Perfil
import com.luis971227.miservicios.util.AsistenteUssd

@Composable
fun PantallaTransferir(
    onVolver: () -> Unit,
    onTransferir: (destino: String, detalle: String) -> Unit
) {
    val context = LocalContext.current
    var cuentas by remember { mutableStateOf(Cuentas.listar(context)) }
    var destino by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var moneda by remember { mutableStateOf("CUP") }
    var tipoTransfer by remember { mutableStateOf("terceros") }
    var concepto by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var tipoOrigen by remember { mutableStateOf("ninguna") }
    var cuentaMis by remember { mutableStateOf("") }
    var nuevaOrigen by remember { mutableStateOf("") }
    var monedaAbierta by remember { mutableStateOf(false) }
    var origenAbierto by remember { mutableStateOf(false) }
    var misAbierto by remember { mutableStateOf(false) }
    var cuentasAbiertas by remember { mutableStateOf(false) }
    var tarjetasOrigen by remember {
        mutableStateOf<List<String>>(
            context.getSharedPreferences("miservicios", android.content.Context.MODE_PRIVATE)
                .getStringSet("tarjetas_origen", emptySet())?.sorted() ?: emptyList()
        )
    }
    val bancoNombre = when (
        context.getSharedPreferences("miservicios", android.content.Context.MODE_PRIVATE)
            .getString("banco_tmv", "03")
    ) {
        "01" -> "BPA"
        "02" -> "Bandec"
        else -> "Banmet"
    }
    val colorAccion = Color(Modulos.tmv.colorB.toInt())

    BackHandler { onVolver() }

    val escaner = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        val texto = resultado.contents ?: return@rememberLauncherForActivityResult
        val datos = Perfil.parsearQr(texto)
        if (datos != null) {
            destino = datos.tarjeta.ifBlank { datos.telefono }
            telefono = datos.telefono
            mensaje = null
        } else {
            mensaje = "Este QR no trae el número en claro; escribe el destinatario manualmente"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Barra superior con el color del banco, como la app oficial
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(Modulos.tmv.colorA.toInt()),
                            Color(Modulos.tmv.colorB.toInt())
                        )
                    )
                )
                .statusBarsPadding()
                .padding(start = 4.dp, end = 20.dp, bottom = 16.dp)
        ) {
            Column {
                TextButton(
                    onClick = onVolver,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("\u2190  Volver", fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Transferencia entre tarjetas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 12.dp)
                )
                Text(
                    "Banco: " + bancoNombre,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ElevatedCard(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Cuenta del destinatario (16 dígitos) con autocompletado de cuentas guardadas
                    Box {
                        OutlinedTextField(
                            value = destino,
                            onValueChange = { destino = it },
                            label = { Text("Tarjeta o Cuenta del destinatario") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) cuentasAbiertas = true }
                        )
                        DropdownMenu(
                            expanded = cuentasAbiertas && cuentas.isNotEmpty(),
                            onDismissRequest = { cuentasAbiertas = false }
                        ) {
                            cuentas.forEach { cuenta ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (cuenta.nombre.isNotBlank()) cuenta.nombre + "  \u00b7  " + cuenta.numero
                                            else cuenta.numero
                                        )
                                    },
                                    onClick = {
                                        destino = cuenta.numero
                                        telefono = cuenta.telefono
                                        cuentasAbiertas = false
                                    },
                                    trailingIcon = {
                                        Text(
                                            "\u2715",
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.clickable {
                                                Cuentas.eliminar(context, cuenta.numero)
                                                cuentas = Cuentas.listar(context)
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                    // 2. Monto
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { monto = it },
                        label = { Text("Indique el monto a transferir") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // 3. Tipo de moneda (desplegable como el spinner oficial: CUP / CUC / USD)
                    Box {
                        OutlinedTextField(
                            value = moneda,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Tipo de moneda") },
                            trailingIcon = { Text("\u25be") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            Modifier
                                .matchParentSize()
                                .clickable { monedaAbierta = true }
                        )
                        DropdownMenu(
                            expanded = monedaAbierta,
                            onDismissRequest = { monedaAbierta = false }
                        ) {
                            listOf("CUP", "CUC", "USD").forEach { opcion ->
                                DropdownMenuItem(
                                    text = { Text(opcion) },
                                    onClick = {
                                        moneda = opcion
                                        monedaAbierta = false
                                    }
                                )
                            }
                        }
                    }
                    // 4. Teléfono del destinatario (opcional, 8 dígitos)
                    OutlinedTextField(
                        value = telefono,
                        onValueChange = { telefono = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text("Teléfono del destinatario (opcional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // 5. Mensaje (opcional)
                    OutlinedTextField(
                        value = concepto,
                        onValueChange = { concepto = it },
                        label = { Text("Mensaje (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // 6. Cuenta de origen: como el original (CUP / USD / Mis Cuentas / Insertar)
                    Box {
                        OutlinedTextField(
                            value = when {
                                tipoOrigen == "cup" -> "Cuenta CUP"
                                tipoOrigen == "usd" -> "Cuenta USD"
                                tipoOrigen == "mis" && cuentaMis.isNotBlank() -> "\u2022\u2022\u2022\u2022 " + cuentaMis.takeLast(4)
                                tipoOrigen == "mis" -> "Mis Cuentas"
                                tipoOrigen == "insertar" && nuevaOrigen.replace("-", "").trim().length in 4..19 ->
                                    "\u2022\u2022\u2022\u2022 " + nuevaOrigen.replace("-", "").trim().takeLast(4)
                                tipoOrigen == "insertar" -> "Insertar mi cuenta"
                                else -> "No seleccionada"
                            },
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Cuenta de origen") },
                            trailingIcon = { Text("\u25be") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            Modifier
                                .matchParentSize()
                                .clickable { origenAbierto = true }
                        )
                        DropdownMenu(
                            expanded = origenAbierto,
                            onDismissRequest = { origenAbierto = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Transferencia normal (sin origen)") },
                                onClick = {
                                    tipoOrigen = "ninguna"
                                    cuentaMis = ""
                                    origenAbierto = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cuenta CUP") },
                                onClick = {
                                    tipoOrigen = "cup"
                                    origenAbierto = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cuenta USD") },
                                onClick = {
                                    tipoOrigen = "usd"
                                    origenAbierto = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Mis Cuentas") },
                                onClick = {
                                    tipoOrigen = "mis"
                                    origenAbierto = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("\uff0b Insertar mi cuenta") },
                                onClick = {
                                    tipoOrigen = "insertar"
                                    origenAbierto = false
                                }
                            )
                        }
                    }
                    if (tipoOrigen == "mis") {
                        if (tarjetasOrigen.isEmpty()) {
                            Text(
                                "No tienes cuentas guardadas. Usa \uff0b Insertar mi cuenta para añadir una.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Box {
                                OutlinedTextField(
                                    value = if (cuentaMis.isBlank()) "Selecciona una cuenta" else "\u2022\u2022\u2022\u2022 " + cuentaMis.takeLast(4),
                                    onValueChange = { },
                                    readOnly = true,
                                    label = { Text("Tus cuentas guardadas") },
                                    trailingIcon = { Text("\u25be") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    Modifier
                                        .matchParentSize()
                                        .clickable { misAbierto = true }
                                )
                                DropdownMenu(
                                    expanded = misAbierto,
                                    onDismissRequest = { misAbierto = false }
                                ) {
                                    tarjetasOrigen.forEach { tarjeta ->
                                        DropdownMenuItem(
                                            text = { Text("\u2022\u2022\u2022\u2022 " + tarjeta.takeLast(4)) },
                                            onClick = {
                                                cuentaMis = tarjeta
                                                misAbierto = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (tipoOrigen == "insertar") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nuevaOrigen,
                                onValueChange = { nuevaOrigen = it },
                                label = { Text("Número de tu tarjeta") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val tarjeta = nuevaOrigen.replace("-", "").trim()
                                    if (tarjeta.length in 4..19 && tarjeta.all { it.isDigit() }) {
                                        val nuevas = (tarjetasOrigen + tarjeta).distinct().sorted()
                                        tarjetasOrigen = nuevas
                                        context.getSharedPreferences("miservicios", android.content.Context.MODE_PRIVATE)
                                            .edit().putStringSet("tarjetas_origen", nuevas.toSet()).apply()
                                        tipoOrigen = "insertar"
                                        nuevaOrigen = tarjeta
                                        mensaje = null
                                    } else {
                                        mensaje = "La tarjeta de origen debe tener entre 4 y 19 dígitos"
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("\uff0b", fontSize = 18.sp)
                            }
                        }
                    }
                    // QR, como el menú de QR de la app oficial
                    OutlinedButton(
                        onClick = {
                            escaner.launch(
                                ScanOptions()
                                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                    .setPrompt("Apunta al código QR")
                                    .setBeepEnabled(false)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "📷  Escanear QR del destinatario",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            mensaje?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Botón Aceptar, como btn_aceptar de la app oficial (valida al pulsar)
            Button(
                onClick = {
                    val numero = destino.trim().replace("-", "")
                    destino = numero
                    if (numero.isEmpty()) {
                        mensaje = "El campo no debe estar vacío"
                        return@Button
                    }
                    if (numero.length != 16 || !numero.all { it.isDigit() }) {
                        mensaje = "El número de cuenta debe de ser de 16 dígitos"
                        return@Button
                    }
                    if (monto.trim().isEmpty()) {
                        mensaje = "Indique el monto"
                        return@Button
                    }
                    if (!monto.trim().all { it.isDigit() }) {
                        mensaje = "El monto debe contener solo dígitos"
                        return@Button
                    }
                    if (telefono.trim().isNotEmpty() && telefono.trim().length != 8) {
                        mensaje = "El número del celular debe ser de 8 dígitos"
                        return@Button
                    }
                    if (cuentas.none { it.numero == numero }) {
                        Cuentas.guardar(context, CuentaGuardada("", numero, telefono.trim()))
                        cuentas = Cuentas.listar(context)
                    }
                    val origenFinal = when (tipoOrigen) {
                        "cup" -> "moneda:1"
                        "usd" -> "moneda:3"
                        "mis" -> {
                            if (cuentaMis.isBlank()) {
                                mensaje = "Selecciona una de tus cuentas guardadas"
                                return@Button
                            }
                            cuentaMis
                        }
                        "insertar" -> {
                            val t = nuevaOrigen.replace("-", "").trim()
                            if (t.length in 4..19 && t.all { it.isDigit() }) t
                            else {
                                mensaje = "Escribe una tarjeta de origen válida (4 a 19 dígitos)"
                                return@Button
                            }
                        }
                        else -> ""
                    }
                    context.getSharedPreferences("miservicios", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean("asistente_activo", true)
                        .putString("asistente_destino", numero)
                        .putString("asistente_telefono", telefono.trim())
                        .putString("asistente_monto", monto.trim())
                        .putString("asistente_moneda", moneda)
                        .putString("asistente_tipo", tipoTransfer)
                        .putString("asistente_concepto", concepto.trim())
                        .putString("asistente_origen", origenFinal)
                        .putLong("asistente_ts", System.currentTimeMillis())
                        .apply()
                    val partes = mutableListOf(
                        "Monto: " + monto.trim() + " " + moneda,
                        "Banco: " + bancoNombre
                    )
                    if (origenFinal.isNotEmpty()) partes.add(
                        when {
                            origenFinal == "moneda:1" -> "Desde: Cuenta CUP"
                            origenFinal == "moneda:3" -> "Desde: Cuenta USD"
                            else -> "Desde: \u2022\u2022\u2022\u2022 " + origenFinal.takeLast(4)
                        }
                    )
                    if (telefono.isNotBlank()) partes.add("Teléfono: " + telefono.trim())
                    if (concepto.isNotBlank()) partes.add("Mensaje: " + concepto.trim())
                    onTransferir(numero, partes.joinToString(" \u00b7 "))
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorAccion
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    "ACEPTAR",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
            }

            if (!AsistenteUssd.estaActivo(context)) {
                ElevatedCard(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Asistente de diálogos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Actívalo una sola vez y misServicios escribirá por ti la tarjeta, el monto y el mensaje en los diálogos del banco. Tu PIN siempre lo pones tú.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Activar en Ajustes de accesibilidad",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
