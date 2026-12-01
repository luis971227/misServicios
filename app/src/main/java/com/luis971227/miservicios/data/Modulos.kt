package com.luis971227.miservicios.data

data class ModuloApp(
    val id: String,
    val titulo: String,
    val emoji: String,
    val presentacion: String,
    val colorA: Long,
    val colorB: Long,
    val opciones: List<OpcionMenu>,
    val nota: String = ""
)

data class OpcionMenu(
    val id: String,
    val titulo: String,
    val emoji: String,
    val descripcion: String = "",
    val codigos: List<String> = emptyList(),
    val enlace: String? = null,
    val pasos: List<String> = emptyList(),
    val pendiente: Boolean = false,
    val color: Long = 0xFF64748B,
    val entrada: String? = null,
    val entradas: List<String> = emptyList(),
    val plantilla: String? = null,
    val pantalla: String? = null,
    val inicio: String? = null,
    val ocultarCodigos: Boolean = false,
    val etiquetas: List<String> = emptyList()
)

object Modulos {

    val etecsa = ModuloApp(
        id = "etecsa",
        titulo = "ETECSA",
        emoji = "📱",
        presentacion = "Consultas, paquetes y recargas de tu línea con un toque.",
        colorA = 0xFF0B3D91,
        colorB = 0xFF2E7DFF,
        opciones = listOf(
            OpcionMenu(
                id = "comprar-datos",
                titulo = "Comprar datos",
                emoji = "📶",
                descripcion = "Los planes de datos, directo con precio.",
                pantalla = "compras",
                inicio = "datos-planes",
                color = 0xFF0EA5E9
            ),
            OpcionMenu(
                id = "comprar-planes",
                titulo = "Comprar planes",
                emoji = "📦",
                descripcion = "Los paquetes mensuales combinados, directo con precio.",
                pantalla = "compras",
                inicio = "datos-planes",
                color = 0xFF6366F1
            ),
            OpcionMenu(
                id = "saldo-integral",
                titulo = "Consultar saldo integral",
                emoji = "💰",
                descripcion = "Saldo principal, voz, SMS, datos y vencimiento de la línea.",
                codigos = listOf("*222#"),
                ocultarCodigos = true,
                pasos = listOf("Marca *222#", "En unos segundos aparece el resumen en pantalla"),
                color = 0xFFF59E0B
            ),
            OpcionMenu(
                id = "plan-datos",
                titulo = "Consultar plan de datos",
                emoji = "📶",
                descripcion = "Datos restantes y fecha de validez.",
                codigos = listOf("*222*328#"),
                ocultarCodigos = true,
                pasos = listOf("Marca *222*328#", "Verás los datos disponibles y su validez"),
                color = 0xFF0EA5E9
            ),
            OpcionMenu(
                id = "plan-voz",
                titulo = "Consultar plan de voz",
                emoji = "🗣️",
                descripcion = "Minutos de voz restantes.",
                codigos = listOf("*222*869#"),
                ocultarCodigos = true,
                pasos = listOf("Marca *222*869#", "Verás los minutos disponibles"),
                color = 0xFF10B981
            ),
            OpcionMenu(
                id = "plan-sms",
                titulo = "Consultar plan de SMS",
                emoji = "✉️",
                descripcion = "SMS restantes.",
                codigos = listOf("*222*767#"),
                ocultarCodigos = true,
                pasos = listOf("Marca *222*767#", "Verás los SMS disponibles"),
                color = 0xFF8B5CF6
            ),
            OpcionMenu(
                id = "bonos-usd",
                titulo = "Bonos y planes en USD",
                emoji = "💵",
                descripcion = "Bonificaciones y planes en moneda libremente convertible.",
                codigos = listOf("*222*266#"),
                ocultarCodigos = true,
                pasos = listOf("Marca *222*266#", "Verás tus bonificaciones y planes en USD"),
                color = 0xFF059669
            ),
            OpcionMenu(
                id = "estado-recarga",
                titulo = "Estado de recarga",
                emoji = "🔄",
                descripcion = "Límite de recarga restante o estado de la recarga nacional.",
                codigos = listOf("*222*732#"),
                ocultarCodigos = true,
                pasos = listOf("Marca *222*732#", "Verás el estado de tu recarga"),
                color = 0xFF14B8A6
            ),
            OpcionMenu(
                id = "transferir-saldo",
                titulo = "Transferir saldo",
                emoji = "\ud83d\udcb8",
                descripcion = "Envía saldo de tu línea a otro móvil ETECSA con la vía corta.",
                codigos = listOf("*234#"),
                entradas = listOf("Número del receptor", "Clave (por defecto 1234)", "Importe en CUP"),
                plantilla = "*234*1*{0}*{1}*{2}#",
                ocultarCodigos = true,
                pasos = listOf(
                    "Toca la opción y escribe el número, tu clave y el importe",
                    "La app marca *234*1*número*clave*importe# automáticamente",
                    "Confirma la transferencia en el mensaje que aparece en pantalla",
                    "Si nunca cambiaste tu clave, la predeterminada es 1234",
                    "Cada transferencia tiene un costo y se permite un máximo de 3 al día"
                ),
                color = 0xFFDB2777
            ),
            OpcionMenu(
                id = "recarga-tarjeta",
                titulo = "Recarga rápida con tarjeta",
                emoji = "🎫",
                descripcion = "Recarga con el código impreso en tu tarjeta.",
                plantilla = "*662*{0}#",
                entrada = "Código de la tarjeta de recarga",
                ocultarCodigos = true,
                pasos = listOf(
                    "Toca la opción y escribe el código de la tarjeta",
                    "La app marca *662*código# automáticamente"
                ),
                color = 0xFFEF6C00
            ),
            OpcionMenu(
                id = "atencion-cliente",
                titulo = "Servicio al cliente",
                emoji = "☎️",
                descripcion = "Hablar con atención al cliente de ETECSA.",
                codigos = listOf("*2266", "164"),
                etiquetas = listOf("Marcar por USSD", "Llamar al 164"),
                ocultarCodigos = true,
                pasos = listOf("Marca *2266 o llama al 164"),
                color = 0xFFDC2626
            ),
            OpcionMenu(
                id = "guia",
                titulo = "Guía completa de opciones",
                emoji = "📖",
                descripcion = "Guía paso a paso con todas las opciones del menú.",
                pendiente = true,
                color = 0xFF8B5CF6
            )
        ),
        nota = "La mayoría de los códigos son gratuitos y no necesitan internet. Si alguno no funciona, consulta www.etecsa.cu o llama al servicio al cliente."
    )

    val tmv = ModuloApp(
        id = "tmv",
        titulo = "Transfermóvil",
        emoji = "💳",
        presentacion = "Códigos USSD y servicios con tu tarjeta cubana.",
        colorA = 0xFF00564B,
        colorB = 0xFF00BFA5,
        opciones = listOf(
            OpcionMenu(
                id = "autenticar",
                titulo = "Autenticarse",
                emoji = "🔑",
                descripcion = "Solo necesitas tu PIN de Transfermóvil. No es el PIN de la tarjeta ni de Telebanca.",
                codigos = listOf("*444*40*03#"),
                ocultarCodigos = true,
                entradas = listOf("PIN de Transferm\u00f3vil (4 d\u00edgitos)"),
                pasos = listOf(
                    "Toca Autenticarse y se marca el código solo",
                    "Cuando el sistema lo pida, escribe tu PIN de Transfermóvil",
                    "Listo: se desbloquean las demás operaciones"
                ),
                color = 0xFFB45309
            ),
            OpcionMenu(
                id = "perfil",
                titulo = "Mi perfil y QR",
                emoji = "👤",
                descripcion = "Guarda tu tarjeta, genera tu QR y escanea el de otros.",
                pantalla = "perfil",
                color = 0xFF0D9488
            ),
            OpcionMenu(
                id = "contactos",
                titulo = "Contactos de cuentas",
                emoji = "\ud83d\udc65",
                descripcion = "Guarda las cuentas de las personas y cargalas al transferir sin teclear.",
                pantalla = "contactos",
                color = 0xFF0F766E
            ),
            OpcionMenu(
                id = "transferir",
                titulo = "Transferir efectivo",
                emoji = "💸",
                descripcion = "Elige una cuenta guardada, escanea un QR o escribe la tarjeta.",
                pantalla = "transferir",
                color = 0xFF059669
            ),
            OpcionMenu(
                id = "pagar-servicios",
                titulo = "Pagar servicios",
                emoji = "\ud83e\uddfe",
                descripcion = "Electricidad, agua, gas y teléfono fijo directo en una cadena: sin menús.",
                pantalla = "pagos",
                color = 0xFFD97706
            ),
            OpcionMenu(
                id = "pago-en-linea",
                titulo = "Pago en l\u00ednea",
                emoji = "\ud83d\uded2",
                descripcion = "Paga con el QR del comercio o los datos de la pasarela, directo en una cadena.",
                codigos = listOf("*444*30#"),
                ocultarCodigos = true,
                pantalla = "pago-linea",
                color = 0xFF7C3AED
            ),
            OpcionMenu(
                id = "pagar-electricidad",
                titulo = "Pagar electricidad",
                emoji = "⚡",
                descripcion = "Pago de la factura eléctrica.",
                codigos = listOf("*444*41#"),
                ocultarCodigos = true,
                inicio = "electricidad",
                pantalla = "pagos",
                color = 0xFFF59E0B
            ),
            OpcionMenu(
                id = "pagar-telefono",
                titulo = "Pagar teléfono",
                emoji = "📞",
                descripcion = "Pago del servicio telefónico.",
                codigos = listOf("*444*42#"),
                ocultarCodigos = true,
                inicio = "fijo",
                pantalla = "pagos",
                color = 0xFF0EA5E9
            ),
            OpcionMenu(
                id = "pagar-onat",
                titulo = "Pagar ONAT",
                emoji = "🧾",
                descripcion = "Pago de impuestos y tributos.",
                codigos = listOf("*444*43#"),
                ocultarCodigos = true,
                color = 0xFFDC2626
            ),
            OpcionMenu(
                id = "recargar-movil",
                titulo = "Recargar mi móvil",
                emoji = "📲",
                descripcion = "Recargar el saldo de tu propio número.",
                codigos = listOf("*444*54#"),
                ocultarCodigos = true,
                color = 0xFF10B981
            ),
            OpcionMenu(
                id = "recargar-nauta",
                titulo = "Recargar Nauta",
                emoji = "🌐",
                descripcion = "Recargar una cuenta de correo Nauta.",
                codigos = listOf("*444*59#"),
                ocultarCodigos = true,
                color = 0xFF6366F1
            ),
            OpcionMenu(
                id = "giro-postal",
                titulo = "Giro postal",
                emoji = "✉️",
                descripcion = "Enviar o cobrar un giro postal.",
                codigos = listOf("*444*64#"),
                ocultarCodigos = true,
                pantalla = "giro",
                color = 0xFF8B5CF6
            ),
            OpcionMenu(
                id = "consultar-saldo",
                titulo = "Consultar saldo",
                emoji = "💰",
                descripcion = "Saldo disponible de tus cuentas.",
                codigos = listOf("*444*46#"),
                ocultarCodigos = true,
                color = 0xFFF59E0B
            ),
            OpcionMenu(
                id = "ultimas-operaciones",
                titulo = "Últimas operaciones",
                emoji = "🧮",
                descripcion = "Movimientos recientes de tu tarjeta.",
                codigos = listOf("*444*48#"),
                ocultarCodigos = true,
                color = 0xFF0EA5E9
            ),
            OpcionMenu(
                id = "consultar-limite",
                titulo = "Consultar límite",
                emoji = "📏",
                descripcion = "Límite de operaciones vigente.",
                codigos = listOf("*444*62#"),
                ocultarCodigos = true,
                color = 0xFF10B981
            ),
            OpcionMenu(
                id = "todas-cuentas",
                titulo = "Ver todas las cuentas",
                emoji = "🗂️",
                descripcion = "Listado de tus cuentas asociadas.",
                codigos = listOf("*444*58#"),
                ocultarCodigos = true,
                color = 0xFF6366F1
            ),
            OpcionMenu(
                id = "cerrar-sesion",
                titulo = "Cerrar sesión",
                emoji = "🚪",
                descripcion = "Termina la sesión y vuelve a bloquear las opciones.",
                codigos = listOf("*444*70#"),
                ocultarCodigos = true,
                color = 0xFF64748B
            ),
            OpcionMenu(
                id = "cambiar-pin",
                titulo = "Cambiar PIN",
                emoji = "🔒",
                descripcion = "Cambiar el PIN de Transfermóvil.",
                codigos = listOf("*444*69#"),
                ocultarCodigos = true,
                color = 0xFF7C3AED
            ),
            OpcionMenu(
                id = "cambiar-limite",
                titulo = "Cambiar límite",
                emoji = "⚖️",
                descripcion = "Modificar el límite de tus operaciones.",
                codigos = listOf("*444*61#"),
                ocultarCodigos = true,
                color = 0xFFDB2777
            ),
            OpcionMenu(
                id = "registro-tarjeta",
                titulo = "Registrar tarjeta",
                emoji = "📝",
                descripcion = "Registrar tu tarjeta en el banco elegido arriba.",
                plantilla = "*444*49*02*{0}#",
                entrada = "Número de tarjeta",
                ocultarCodigos = true,
                color = 0xFF059669
            ),
            OpcionMenu(
                id = "menu-ussd",
                titulo = "Menú USSD *99#",
                emoji = "☎️",
                codigos = listOf("*99#"),
                pasos = listOf(
                    "Marca *99#",
                    "Navega por el menú con los números de opción"
                ),
                color = 0xFF059669
            ),
            OpcionMenu(
                id = "portal",
                titulo = "Portal y aplicación",
                emoji = "🌐",
                enlace = "https://www.transfermovil.cu",
                pasos = listOf(
                    "Abre el enlace en el navegador",
                    "Descarga la app o entra al portal"
                ),
                color = 0xFF6366F1
            )
        ),
        nota = "Elige tu banco arriba: BPA usa el código 01, BANDEC el 02 y BANMET el 03 (se aplica a autenticarse y registrar tarjeta; los demás códigos son iguales para todos los bancos). Códigos de fuentes de la comunidad: si alguno falla, confirma en www.transfermovil.cu o en tu banco."
    )

    val enzona = ModuloApp(
        id = "enzona",
        titulo = "EnZona",
        emoji = "\ud83d\udca0",
        presentacion = "Tu cuenta EnZona por internet: saldo, transferencias y pagos QR.",
        colorA = 0xFF0D47A1,
        colorB = 0xFF1E88E5,
        opciones = listOf(
            OpcionMenu(
                id = "enzona-saldo",
                titulo = "Saldo y tarjetas",
                emoji = "\ud83d\udcb3",
                descripcion = "Las tarjetas de tu cuenta EnZona y el saldo disponible de cada una.",
                pantalla = "enzona",
                inicio = "saldo",
                color = 0xFF0288D1
            ),
            OpcionMenu(
                id = "enzona-transferir",
                titulo = "Transferir",
                emoji = "\ud83d\udcb8",
                descripcion = "Transferir desde tus tarjetas EnZona a cualquier tarjeta de 16 d\u00edgitos.",
                pantalla = "enzona",
                inicio = "transferir",
                color = 0xFF7C3AED
            ),
            OpcionMenu(
                id = "enzona-qr",
                titulo = "Pagar QR",
                emoji = "\ud83d\udcf7",
                descripcion = "Escanea el QR de EnZona del comercio o persona y paga con tu contrase\u00f1a de pago.",
                pantalla = "enzona",
                inicio = "qr",
                color = 0xFF059669
            ),
            OpcionMenu(
                id = "enzona-tarjetas",
                titulo = "Mis tarjetas",
                emoji = "\ud83d\udd17",
                descripcion = "Vincula una tarjeta nueva con tu tarjeta de coordenadas, marcala predeterminada o quit\u00e1la.",
                pantalla = "enzona",
                inicio = "tarjetas",
                color = 0xFFB45309
            )
        ),
        nota = "EnZona funciona por internet con tu cuenta de la app oficial de EnZona (necesitas cuenta creada con tarjetas vinculadas). Tus claves se escriben solo en la p\u00e1gina de EnZona; misServicios no las ve."
    )

    val nota = "La mayoría de los códigos son gratuitos y no necesitan internet. Si alguno no funciona, consulta www.etecsa.cu o llama al servicio al cliente."
}
