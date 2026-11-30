package com.luis971227.miservicios.ui.transfermovil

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.util.TransfermovilUssd

@Composable
fun PantallaGiroPostal(
    onVolver: () -> Unit,
    onEnviar: (String) -> Unit
) {
    var ciOrigen by remember { mutableStateOf("") }
    var ciDestino by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var tipoGiro by remember { mutableStateOf(0) }
    var tipoAbierto by remember { mutableStateOf(false) }
    var moneda by remember { mutableStateOf("CUP") }
    var monedaAbierto by remember { mutableStateOf(false) }
    var telefono by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf<String?>(null) }

    BackHandler { onVolver() }

    val colorAccion = Color(Modulos.tmv.colorB.toInt())
    val tiposGiro = listOf(
        "Ayuda Estudiante",
        "Pensi\u00f3n Alimenticia",
        "Ayuda Econ\u00f3mica",
        "Solidario",
        "Otros"
    )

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
                    Text("Giro postal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Env\u00eda un giro directo desde tu cuenta", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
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
                        "Datos del giro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = ciOrigen,
                        onValueChange = { ciOrigen = it },
                        label = { Text("CI del remitente (quien env\u00eda)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ciDestino,
                        onValueChange = { ciDestino = it },
                        label = { Text("CI del destinatario (quien recibe)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { monto = it },
                        label = { Text("Monto del giro", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box {
                        OutlinedTextField(
                            value = if (tipoGiro == 0) "" else tiposGiro[tipoGiro - 1],
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Tipo de giro", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = { Text("\u25be") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tipoAbierto = true }
                        )
                        DropdownMenu(
                            expanded = tipoAbierto,
                            onDismissRequest = { tipoAbierto = false }
                        ) {
                            tiposGiro.forEachIndexed { i, t ->
                                DropdownMenuItem(text = { Text(t) }, onClick = {
                                    tipoGiro = i + 1
                                    tipoAbierto = false
                                })
                            }
                        }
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
                    OutlinedTextField(
                        value = telefono,
                        onValueChange = { telefono = it },
                        label = { Text("Celular del destinatario (opcional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                    val cadena = TransfermovilUssd.construirGiroPostal(
                        ciOrigen, ciDestino, monto, moneda, if (tipoGiro == 0) "" else tipoGiro.toString(), telefono
                    )
                    if (cadena == null) {
                        mensaje = "Revisa los datos: los CI son 11 d\u00edgitos, el monto solo d\u00edgitos y el celular 8 d\u00edgitos"
                    } else {
                        onEnviar(cadena)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorAccion)
            ) {
                Text("\uD83D\uDCE8 Enviar giro", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
