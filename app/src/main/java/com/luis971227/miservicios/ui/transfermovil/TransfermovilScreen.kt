package com.luis971227.miservicios.ui.transfermovil

import androidx.compose.runtime.Composable
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.ui.PantallaModulo

@Composable
fun TransfermovilScreen(onPantallaAbierta: (Boolean) -> Unit = {}) {
    PantallaModulo(Modulos.tmv, onPantallaAbierta)
}
