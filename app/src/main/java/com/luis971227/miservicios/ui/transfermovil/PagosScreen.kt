package com.luis971227.miservicios.ui.transfermovil

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.util.TransfermovilUssd

@Composable
fun PantallaPagos(
    onVolver: () -> Unit,
    onPagar: (String) -> Unit,
    servicioInicial: String = ""
) {
    val context = LocalContext.current
    var servicio by remember { mutableStateOf(if (servicioInicial.isBlank()) "electricidad" else servicioInicial) }
    var servicioAbierto by remember { mutableStateOf(false) }
    var contrato by remember { mutableStateOf("") }
    var importe by remember { mutableStateOf("") }
    var moneda by remember { mutableStateOf("CUP") }
    var monedaAbierto by remember { mutableStateOf(false) }
    var tipoPago by remember { mutableStateOf("total") }
    var tipoAbierto by remember { mutableStateOf(false) }
    var region by remember { mutableStateOf("1") }
    var regionAbierto by remember { mutableStateOf(false) }
    var tipoOrigen by remember { mutableStateOf("ninguna") }
    var cuentaMis by remember { mutableStateOf("") }
    var nuevaOrigen by remember { mutableStateOf("") }
    var misAbierto by remember { mutableStateOf(false) }
    var origenAbierto by remember { mutableStateOf(false) }
    val prefs = remember { context.getSharedPreferences("miservicios", 0) }
    var tarjetasOrigen by remember {
        mutableStateOf<List<String>>(
            prefs.getStringSet("tarjetas_origen", emptySet())?.sorted() ?: emptyList()
        )
    }
    var mensaje by remember { mutableStateOf<String?>(null) }

    BackHandler { onVolver() }

    val colorAccion = Color(Modulos.tmv.colorB.toInt())
    val nombreServicio = when (servicio) {
        "agua" -> "Agua"
        "gas" -> "Gas"
        "fijo" -> "Teléfono fijo"
        else -> "Electricidad"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Header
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
                    Text("Pagar servicios", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Electricidad, agua, gas y teléfono fijo", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            ElevatedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Servicio
                    Box {
                        OutlinedTextField(
                            value = nombreServicio,
                            onValueChange = {},
                            label = { Text("Servicio a pagar", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { Text("\u25be") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { servicioAbierto = true }
                        )
                        DropdownMenu(
                            expanded = servicioAbierto,
                            onDismissRequest = { servicioAbierto = false }
                        ) {
                            listOf(
                                "electricidad" to "Electricidad",
                                "agua" to "Agua",
                                "gas" to "Gas",
                                "fijo" to "Teléfono fijo"
                            ).forEach { (v, t) ->
                                DropdownMenuItem(text = { Text(t) }, onClick = {
                                    servicio = v
                                    servicioAbierto = false
                                    mensaje = null
                                })
                            }
                        }
                    }

                    // Region para agua
                    if (servicio == "agua") {
                        val regiones = listOf("1" to "Aguas de la Habana", "2" to "Resto del país", "3" to "Aguas Varadero")
                        Box {
                            OutlinedTextField(
                                value = regiones.first { it.first == region }.second,
                                onValueChange = {},
                                label = { Text("Entidad del agua", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { Text("\u25be") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { regionAbierto = true }
                            )
                            DropdownMenu(
                                expanded = regionAbierto,
                                onDismissRequest = { regionAbierto = false }
                            ) {
                                regiones.forEach { (v, t) ->
                                    DropdownMenuItem(text = { Text(t) }, onClick = {
                                        region = v
                                        regionAbierto = false
                                    })
                                }
                            }
                        }
                    }

                    // Contrato / cuenta
                    OutlinedTextField(
                        value = contrato,
                        onValueChange = { contrato = it.filter { c -> c.isDigit() }.take(19) },
                        label = {
                            Text(
                                when (servicio) {
                                    "agua" -> "Número de cuenta del agua"
                                    "gas" -> "Número de contrato del gas"
                                    "fijo" -> "Teléfono fijo o cuenta"
                                    else -> "Número de contrato de la electricidad"
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Tipo de pago para agua y telefono fijo
                    if (servicio == "agua" || servicio == "fijo") {
                        val tipos = listOf("total" to "Pago total (lo que debes)", "parcial" to "Monto a pagar")
                        Box {
                            OutlinedTextField(
                                value = tipos.first { it.first == tipoPago }.second,
                                onValueChange = {},
                                label = { Text("Tipo de pago", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { Text("\u25be") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { tipoAbierto = true }
                            )
                            DropdownMenu(
                                expanded = tipoAbierto,
                                onDismissRequest = { tipoAbierto = false }
                            ) {
                                tipos.forEach { (v, t) ->
                                    DropdownMenuItem(text = { Text(t) }, onClick = {
                                        tipoPago = v
                                        tipoAbierto = false
                                    })
                                }
                            }
                        }
                    }

                    // Importe
                    if (tipoPago == "parcial" || servicio == "fijo") {
                        OutlinedTextField(
                            value = importe,
                            onValueChange = { importe = it.filter { c -> c.isDigit() }.take(19) },
                            label = { Text("Indique el monto a pagar (vacío = pago total)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Moneda
                    Box {
                        OutlinedTextField(
                            value = moneda,
                            onValueChange = {},
                            label = { Text("Tipo de moneda", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { Text("\u25be") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { monedaAbierto = true }
                        )
                        DropdownMenu(
                            expanded = monedaAbierto,
                            onDismissRequest = { monedaAbierto = false }
                        ) {
                            listOf("CUP", "CUC", "USD").forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = {
                                    moneda = m
                                    monedaAbierto = false
                                })
                            }
                        }
                    }

                    // Cuenta de origen (obligatoria para agua)
                    if (servicio == "agua") {
                        val tarjetas = remember(tarjetasOrigen) { tarjetasOrigen.sorted() }
                        Box {
                            OutlinedTextField(
                                value = when (tipoOrigen) {
                                    "cup" -> "Cuenta CUP"
                                    "usd" -> "Cuenta USD"
                                    "mis" -> if (cuentaMis.isBlank()) "Mis Cuentas" else "•••• " + cuentaMis.takeLast(4)
                                    "insertar" -> "•••• " + nuevaOrigen.takeLast(4)
                                    else -> ""
                                },
                                onValueChange = {},
                                label = { Text("Cuenta de origen", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { Text("\u25be") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { origenAbierto = true }
                            )
                            DropdownMenu(
                                expanded = origenAbierto,
                                onDismissRequest = { origenAbierto = false }
                            ) {
                                listOf(
                                    "cup" to "Cuenta CUP",
                                    "usd" to "Cuenta USD",
                                    "mis" to "Mis Cuentas",
                                    "insertar" to "＋ Insertar mi cuenta"
                                ).forEach { (v, t) ->
                                    DropdownMenuItem(text = { Text(t) }, onClick = {
                                        tipoOrigen = v
                                        origenAbierto = false
                                    })
                                }
                            }
                        }
                        if (tipoOrigen == "mis") {
                            if (tarjetas.isEmpty()) {
                                Text("No tienes tarjetas guardadas: usa ＋ Insertar mi cuenta.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                Box {
                                    OutlinedTextField(
                                        value = if (cuentaMis.isBlank()) "" else "•••• " + cuentaMis.takeLast(4),
                                        onValueChange = {},
                                        label = { Text("Tus cuentas guardadas", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        readOnly = true,
                                        singleLine = true,
                                        trailingIcon = { Text("\u25be") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable { misAbierto = true }
                                    )
                                    DropdownMenu(
                                        expanded = misAbierto,
                                        onDismissRequest = { misAbierto = false }
                                    ) {
                                        tarjetas.forEach { t ->
                                            DropdownMenuItem(
                                                text = { Text("•••• " + t.takeLast(4)) },
                                                onClick = {
                                                    cuentaMis = t
                                                    misAbierto = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (tipoOrigen == "insertar") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = nuevaOrigen,
                                    onValueChange = { nuevaOrigen = it.filter { c -> c.isDigit() }.take(19) },
                                    label = { Text("Número de tu tarjeta", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (nuevaOrigen.length >= 4 && nuevaOrigen.all { it.isDigit() }) {
                                            val set = prefs.getStringSet("tarjetas_origen", emptySet())?.toMutableSet() ?: mutableSetOf()
                                            set.add(nuevaOrigen)
                                            prefs.edit().putStringSet("tarjetas_origen", set).apply()
                                            tarjetasOrigen = set.sorted()
                                            tipoOrigen = "mis"
                                            cuentaMis = nuevaOrigen
                                        }
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text("＋")
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val origenFinal = when (tipoOrigen) {
                                "cup" -> "moneda:1"
                                "usd" -> "moneda:3"
                                "mis" -> cuentaMis
                                "insertar" -> nuevaOrigen
                                else -> ""
                            }
                            if (servicio == "agua" && tipoOrigen == "ninguna") {
                                mensaje = "Selecciona una opción en Cuenta de origen"
                                return@Button
                            }
                            if (servicio == "agua" && tipoOrigen == "mis" && cuentaMis.isBlank()) {
                                mensaje = "Selecciona una cuenta en Tus cuentas guardadas"
                                return@Button
                            }
                            val cadena = TransfermovilUssd.construirPagoServicio(
                                servicio, contrato, importe, moneda, tipoPago, region, origenFinal
                            )
                            if (cadena == null) {
                                mensaje = "Revisa los campos: deben ser números sin espacios."
                                return@Button
                            }
                            mensaje = null
                            onPagar(cadena)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colorAccion),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("PAGAR", fontWeight = FontWeight.Bold)
                    }

                    mensaje?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            ElevatedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cómo funciona", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Se manda una sola cadena USSD codificada igual que la app de Transfermóvil: el banco te muestra el pago y confirmas con 1. " +
                            "En el pago Total no pones monto: el banco cobra toda la deuda. En Agua necesitas elegir de qué cuenta sale el dinero.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PantallaPagoElectricidad(
    onVolver: () -> Unit,
    onPagar: (String) -> Unit,
    servicio: String = "electricidad"
) {
    val esFijo = servicio == "fijo"
    val titulo = when (servicio) {
        "fijo" -> "Pagar tel\u00e9fono fijo"
        "gas" -> "Pagar gas"
        else -> "Pagar electricidad"
    }
    val subtitulo = when (servicio) {
        "fijo" -> "Pago directo de tu factura telef\u00f3nica"
        "gas" -> "Pago directo de tu factura de gas"
        else -> "Pago directo de tu factura"
    }
    val etiquetaContrato = if (esFijo) "N\u00famero del tel\u00e9fono fijo" else "N\u00famero del contrato (id de la factura)"
    var contrato by remember { mutableStateOf("") }
    var importe by remember { mutableStateOf("") }
    var moneda by remember { mutableStateOf("CUP") }
    var monedaAbierto by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    BackHandler { onVolver() }

    val colorAccion = Color(Modulos.tmv.colorB.toInt())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Header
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
                    Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            ElevatedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Datos de la factura",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = contrato,
                        onValueChange = { contrato = it },
                        label = { Text(etiquetaContrato, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (esFijo) {
                        OutlinedTextField(
                            value = importe,
                            onValueChange = { importe = it },
                            label = { Text("Importe (vac\u00edo = factura total)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box {
                        OutlinedTextField(
                            value = moneda,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Tipo de moneda", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = { Text("\u25be") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { monedaAbierto = true }
                        )
                        DropdownMenu(
                            expanded = monedaAbierto,
                            onDismissRequest = { monedaAbierto = false }
                        ) {
                            listOf("CUP", "CUC", "USD").forEach { t ->
                                DropdownMenuItem(text = { Text(t) }, onClick = {
                                    moneda = t
                                    monedaAbierto = false
                                })
                            }
                        }
                    }
                    mensaje?.let {
                        Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Button(
                onClick = {
                    val cadena = if (esFijo) {
                        TransfermovilUssd.construirPagoServicio("fijo", contrato, importe, moneda, "total", "1", "")
                    } else {
                        TransfermovilUssd.construirPagoServicio(servicio, contrato, "", moneda, "total", "1", "")
                    }
                    if (cadena == null) {
                        mensaje = "Escribe un n\u00famero de contrato v\u00e1lido (solo d\u00edgitos)"
                    } else {
                        onPagar(cadena)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorAccion)
            ) {
                Text("\u26a1 Pagar ahora", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
