package com.luis971227.miservicios.ui.transfermovil

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.luis971227.miservicios.data.CuentaGuardada
import com.luis971227.miservicios.data.Cuentas
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.data.Perfil
import com.luis971227.miservicios.util.AsistenteUssd
import com.luis971227.miservicios.util.CapturaVertical
import com.luis971227.miservicios.util.Qr

@Composable
fun PantallaTransferir(
    onVolver: () -> Unit,
    onTransferir: (destino: String, detalle: String) -> Unit
) {
    val context = LocalContext.current
    var cuentas by remember { mutableStateOf(Cuentas.listar(context)) }
    var destino by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var guardarNueva by remember { mutableStateOf(true) }
    var enviarMovil by remember { mutableStateOf(false) }
    var omitirSaldo by remember { mutableStateOf(false) }
    var telefono by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var moneda by remember { mutableStateOf("CUP") }
    var tipoTransfer by remember { mutableStateOf("terceros") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var tipoOrigen by remember { mutableStateOf("ninguna") }
    var cuentaMis by remember { mutableStateOf("") }
    var nuevaOrigen by remember { mutableStateOf("") }
    var monedaAbierta by remember { mutableStateOf(false) }
    var origenAbierto by remember { mutableStateOf(false) }
    var misAbierto by remember { mutableStateOf(false) }
    var mostrarMiQr by remember { mutableStateOf(false) }
    var cuentasAbiertas by remember { mutableStateOf(false) }
    var contactoAbierto by remember { mutableStateOf(false) }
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

    BackHandler(enabled = !contactoAbierto) { onVolver() }

    if (contactoAbierto) {
        PantallaContactos(onVolver = { contactoAbierto = false; cuentas = Cuentas.listar(context) })
        return
    }

    val escaner = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        val texto = resultado.contents ?: return@rememberLauncherForActivityResult
        val datos = Perfil.parsearQr(texto)
        if (datos != null) {
            val tarjetaQr = datos.tarjeta.ifBlank { datos.telefono }
            destino = if (tarjetaQr.length == 16 && tarjetaQr.all { it.isDigit() }) {
                tarjetaQr.chunked(4).joinToString("-")
            } else tarjetaQr
            telefono = datos.telefono
            nombre = datos.nombre
            mensaje = null
        } else {
            mensaje = "Este QR no trae el número en claro; escribe el destinatario manualmente"
        }
    }

    val lanzadorFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                val reconocedor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                reconocedor.process(InputImage.fromFilePath(context, uri))
                    .addOnSuccessListener { vision ->
                        val limpio = vision.text.replace(" ", "").replace("\n", "")
                        val hallado = Regex("\\d{4}-\\d{4}-\\d{4}-\\d{4}").find(limpio)?.value?.replace("-", "")
                            ?: Regex("\\d{16}").find(limpio.replace("-", ""))?.value
                        if (hallado != null) {
                            destino = hallado.chunked(4).joinToString("-")
                        } else {
                            Toast.makeText(context, "No encontré una tarjeta de 16 dígitos en la foto", Toast.LENGTH_LONG).show()
                        }
                        reconocedor.close()
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "No pude leer la imagen", Toast.LENGTH_SHORT).show()
                        reconocedor.close()
                    }
            } catch (e: Exception) {
                Toast.makeText(context, "No pude abrir la imagen", Toast.LENGTH_SHORT).show()
            }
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Text(
                    "\u2190",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onVolver() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                ) {
                    Text(
                        "Transferencia",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "Banco: " + bancoNombre,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                            .clickable {
                                escaner.launch(
                                    ScanOptions()
                                        .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                        .setCaptureActivity(CapturaVertical::class.java)
                                        .setPrompt("Apunta al código QR")
                                        .setBeepEnabled(false)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.QrCodeScanner,
                            contentDescription = "Escanear QR del destinatario",
                            tint = Color(0xFF00564B),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                            .clickable { mostrarMiQr = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.QrCode2,
                            contentDescription = "Generar mi QR",
                            tint = Color(0xFF00564B),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                            .clickable {
                                lanzadorFoto.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.PhotoLibrary,
                            contentDescription = "Leer tarjeta desde una foto",
                            tint = Color(0xFF00564B),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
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
                    // 1. Cuenta del destinatario (16 d\u00edgitos) con autocompletado en vivo
                    var destinoEnfoque by remember { mutableStateOf(false) }
                    val filtroDest = destino.trim().replace("-", "")
                    val cuentasFiltradas: List<CuentaGuardada> = if (filtroDest.isEmpty()) {
                        cuentas
                    } else {
                        cuentas.filter { c ->
                            c.nombre.contains(filtroDest, ignoreCase = true) || c.numero.contains(filtroDest)
                        }
                    }
                    val seleccionUnica = cuentasFiltradas.size == 1 && cuentasFiltradas[0].numero == filtroDest
                    OutlinedTextField(
                        value = destino,
                        onValueChange = { destino = it },
                        label = { Text("Tarjeta del destinatario", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        singleLine = true,
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (destino.isNotBlank()) {
                                    IconButton(onClick = { destino = ""; telefono = ""; nombre = "" }) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Limpiar el campo",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (cuentas.isNotEmpty()) {
                                    IconButton(onClick = { cuentasAbiertas = !cuentasAbiertas }) {
                                        Icon(
                                            Icons.Outlined.ArrowDropDown,
                                            contentDescription = "Elegir un contacto guardado",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { destinoEnfoque = it.isFocused }
                    )
                    if ((destinoEnfoque || cuentasAbiertas) && cuentasFiltradas.isNotEmpty() && !seleccionUnica) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 190.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                cuentasFiltradas.forEach { cuenta ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                destino = if (cuenta.numero.length == 16) {
                                                    cuenta.numero.chunked(4).joinToString("-")
                                                } else cuenta.numero
                                                telefono = cuenta.telefono
                                                nombre = cuenta.nombre
                                                cuentasAbiertas = false
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                cuenta.nombre.trim().take(1).uppercase().ifBlank { "?" },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            cuenta.nombre.ifBlank { "Sin nombre" },
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Guardar la cuenta con el nombre que escribas (solo si marcas guardar)
                    if (destino.isNotBlank() && cuentas.none { it.numero == destino.trim().replace("-", "") }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { guardarNueva = !guardarNueva }
                        ) {
                            Text(if (guardarNueva) "\u2611\ufe0f" else "\u2b1c", fontSize = 18.sp)
                            Text(
                                "Guardar esta cuenta",
                                modifier = Modifier.padding(start = 10.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (guardarNueva) {
                            OutlinedTextField(
                                value = nombre,
                                onValueChange = { nombre = it },
                                label = { Text("Nombre (para guardarla)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    // 2. Monto
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { monto = it },
                        label = { Text("Indique el monto a transferir", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                            label = { Text("Tipo de moneda", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                        label = { Text("Teléfono del destinatario", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Checks como la app oficial: notificar mi numero y omitir saldo restante en el SMS
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { enviarMovil = !enviarMovil }
                    ) {
                        Text(if (enviarMovil) "\u2611\ufe0f" else "\u2b1c", fontSize = 18.sp)
                        Text(
                            "Notificar mi n\u00famero al destinatario",
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { omitirSaldo = !omitirSaldo }
                    ) {
                        Text(if (omitirSaldo) "\u2611\ufe0f" else "\u2b1c", fontSize = 18.sp)
                        Text(
                            "Omitir saldo restante en el SMS",
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    // 6. Cuenta de origen: como el original (CUP / USD / Mis Cuentas / Insertar)
                    Box {
                        OutlinedTextField(
                            value = when {
                                tipoOrigen == "cup" -> "Cuenta CUP"
                                tipoOrigen == "usd" -> "Cuenta USD"
                                tipoOrigen == "mis" -> "Mis Cuentas"
                                tipoOrigen == "insertar" && nuevaOrigen.replace("-", "").trim().length in 4..19 ->
                                    "\u2022\u2022\u2022\u2022 " + nuevaOrigen.replace("-", "").trim().takeLast(4)
                                tipoOrigen == "insertar" -> "Insertar mi cuenta"
                                else -> ""
                            },
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Cuenta de origen", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    if (tipoOrigen == "mis" && tarjetasOrigen.isNotEmpty()) {
                        Box {
                            OutlinedTextField(
                                value = if (cuentaMis.isBlank()) "Selecciona una cuenta" else "\u2022\u2022\u2022\u2022 " + cuentaMis.takeLast(4),
                                onValueChange = { },
                                readOnly = true,
                                label = { Text("Tus cuentas guardadas", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    if (tipoOrigen == "insertar") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nuevaOrigen,
                                onValueChange = { nuevaOrigen = it },
                                label = { Text("Número de tu tarjeta", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    if (tipoOrigen == "ninguna") {
                        mensaje = "Selecciona una opción en Cuenta de origen"
                        return@Button
                    }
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
                    if (telefono.trim().length != 8) {
                        mensaje = "El número del celular es obligatorio (8 dígitos), es como le llega el aviso a la persona"
                        return@Button
                    }
                    if (guardarNueva && cuentas.none { it.numero == numero }) {
                        Cuentas.guardar(context, CuentaGuardada(nombre.trim(), numero, telefono.trim()))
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
                        .putString("asistente_concepto", "")
                        .putString("asistente_origen", origenFinal)
                        .putString("asistente_enviar_movil", if (enviarMovil) "1" else "0")
                        .putString("asistente_omitir_saldo", if (omitirSaldo) "1" else "0")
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
                    if (enviarMovil) partes.add("Notifica tu número al destinatario")
                    if (omitirSaldo) partes.add("Omite el saldo restante en el SMS")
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

    if (mostrarMiQr) {
        val misDatos = Perfil.leer(context)
        AlertDialog(
            onDismissRequest = { mostrarMiQr = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("🔳  Mi QR de transferencia", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (misDatos.tarjeta.isBlank()) {
                        Text("Primero guarda tu tarjeta en tu Perfil para generar tu QR")
                    } else {
                        Image(
                            bitmap = remember(misDatos.tarjeta, misDatos.telefono) {
                                Qr.generar(
                                    "TRANSFERMOVIL_ETECSA,TRANSFERENCIA," +
                                        misDatos.tarjeta.replace("-", "") + "," + misDatos.telefono + ","
                                )
                            }.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Formato oficial de Transfermóvil: cualquiera con esa app puede escanearte y te llegará tu tarjeta y tu teléfono",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { mostrarMiQr = false }) { Text("Cerrar") }
            }
        )
    }
}
