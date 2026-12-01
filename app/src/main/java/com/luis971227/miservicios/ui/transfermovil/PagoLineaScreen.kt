package com.luis971227.miservicios.ui.transfermovil

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.util.CapturaVertical
import com.luis971227.miservicios.util.TransfermovilUssd
import org.json.JSONObject

@Composable
fun PantallaPagoLinea(
    onVolver: () -> Unit,
    onPagar: (String) -> Unit
) {
    var cuenta by remember { mutableStateOf("") }
    var proveedor by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var moneda by remember { mutableStateOf("CUP") }
    var monedaAbierto by remember { mutableStateOf(false) }
    var aux by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var comercio by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf<String?>(null) }

    BackHandler { onVolver() }

    val colorAccion = Color(Modulos.tmv.colorB.toInt())

    fun aplicarDatos(id: String, importe: String, monedaQr: String, prov: String, auxQr: String, titulo: String = ""): Boolean {
        if (id.isBlank() || prov.isBlank()) return false
        val importeLimpio = importe.replace(",", ".").trim()
        val entero = importeLimpio.substringBefore(".")
        val fraccion = importeLimpio.substringAfter(".", "")
        if (!entero.all { it.isDigit() }) return false
        if (fraccion.isNotEmpty() && fraccion.any { it != '0' }) {
            cuenta = id
            proveedor = prov
            moneda = when {
                monedaQr.contains("USD") || monedaQr.contains("3") -> "USD"
                monedaQr.contains("CUC") || monedaQr.contains("2") || monedaQr.contains("MLC") -> "CUC"
                else -> "CUP"
            }
            aux = auxQr
            monto = ""
            comercio = titulo
            mensaje = "El QR trae importe con centavos: escr\u00edbelo a mano (solo d\u00edgitos)"
            return true
        }
        cuenta = id
        monto = entero
        moneda = when {
            monedaQr.contains("USD") || monedaQr.contains("3") -> "USD"
            monedaQr.contains("CUC") || monedaQr.contains("2") || monedaQr.contains("MLC") -> "CUC"
            else -> "CUP"
        }
        proveedor = prov
        aux = auxQr
        comercio = titulo
        mensaje = null
        return true
    }

    fun parsearQrPago(texto: String): Boolean {
        val t = texto.trim()
        // 1. Enlace de Transfermovil: ...id_transaccion=..&importe=..&moneda=..&numero_proveedor=..
        if (t.contains("id_transaccion=")) {
            try {
                val uri = android.net.Uri.parse(t)
                val id = uri.getQueryParameter("id_transaccion") ?: ""
                val importe = uri.getQueryParameter("importe") ?: ""
                val monedaQr = uri.getQueryParameter("moneda") ?: "CUP"
                val prov = uri.getQueryParameter("numero_proveedor") ?: ""
                if (aplicarDatos(id, importe, monedaQr, prov, "")) return true
            } catch (e: Exception) {
            }
        }
        // 2. JSON oficial del QR: id_transaccion, numero_proveedor, importe, moneda, version (aux)
        if (t.startsWith("{")) {
            try {
                val obj = JSONObject(t)
                val id = obj.optString("id_transaccion")
                val importe = obj.optString("importe", "0")
                val monedaQr = obj.optString("moneda", "CUP")
                val prov = obj.optString("numero_proveedor")
                val auxQr = obj.optString("version", "")
                val titulo = obj.optString("titulo", "")
                if (aplicarDatos(id, importe, monedaQr, prov, auxQr, titulo)) return true
            } catch (e: Exception) {
            }
        }
        // 3. Texto plano: TRANSFERMOVIL_ETECSA ... PAGO_EXTERNO, id, importe, moneda, proveedor, aux
        if (t.contains("TRANSFERMOVIL_ETECSA") && t.contains("PAGO_EXTERNO")) {
            val p = t.split(",")
            val i0 = if (p.isNotEmpty() && (p[0].contains("TRANSFERMOVIL") || p[0].contains("PAGO"))) 1 else 0
            if (p.size >= i0 + 5) {
                if (aplicarDatos(p[i0].trim(), p[i0 + 1].trim(), p[i0 + 2].trim(), p[i0 + 3].trim(), p[i0 + 4].trim())) return true
            }
        }
        return false
    }

    val escaner = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        val texto = resultado.contents ?: return@rememberLauncherForActivityResult
        if (!parsearQrPago(texto)) {
            comercio = ""
            mensaje = "Este QR no es de pago en l\u00ednea de Transferm\u00f3vil; llena los datos a mano"
        }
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
                    Text("Pago en l\u00ednea", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Paga con el QR del comercio, directo en una cadena", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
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
                                    .setPrompt("Apunta al QR del comercio")
                                    .setBeepEnabled(false)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.QrCodeScanner,
                        contentDescription = "Escanear QR del comercio",
                        tint = Color(0xFF00564B),
                        modifier = Modifier.size(22.dp)
                    )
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
                        "Datos del pago",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (comercio.isNotBlank()) {
                        Text(
                            "\ud83c\udfea " + comercio + " \u00b7 proveedor " + proveedor,
                            color = Color(0xFF047857),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = proveedor,
                        onValueChange = { proveedor = it },
                        label = { Text("N\u00famero de proveedor", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { monto = it },
                        label = { Text("Importe a pagar", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                                .clickable { monedaAbierto = true }
                        )
                        DropdownMenu(
                            expanded = monedaAbierto,
                            onDismissRequest = { monedaAbierto = false }
                        ) {
                            listOf("CUP", "CUC", "USD").forEach { opcion ->
                                DropdownMenuItem(
                                    text = { Text(opcion) },
                                    onClick = {
                                        moneda = opcion
                                        monedaAbierto = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("PIN de la tarjeta (Telebanca)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    mensaje?.let {
                        Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Button(
                onClick = {
                    if (cuenta.isBlank() || proveedor.isBlank()) {
                        mensaje = "Escanea primero el QR del comercio: trae los datos del pago"
                        return@Button
                    }
                    val cadena = TransfermovilUssd.construirPagoEnLinea(
                        banco = "03",
                        cuenta = cuenta,
                        monto = monto,
                        moneda = moneda,
                        proveedor = proveedor,
                        aux = aux,
                        pin = pin
                    )
                    if (cadena == null) {
                        mensaje = "Revisa los datos: importe solo d\u00edgitos y el PIN de 4 o 5"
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
                Text("\ud83d\uded2 Pagar ahora", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
