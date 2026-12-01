package com.luis971227.miservicios.ui.etecsa

import androidx.compose.runtime.Composable
import com.luis971227.miservicios.data.Modulos
import com.luis971227.miservicios.ui.PantallaModulo

@Composable
fun EtecsaScreen(onPantallaAbierta: (Boolean) -> Unit = {}) {
    PantallaModulo(Modulos.etecsa, onPantallaAbierta)
}
