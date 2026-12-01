package com.luis971227.miservicios.util

import android.content.Context
import com.luis971227.miservicios.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.interfaces.RSAPublicKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * Cliente de la API personal de EnZona (https://api.enzona.net), con la sesion de la persona.
 * Contrato recuperado de la app oficial EnZona 1.11.0 por el proyecto NeoTransferPlus.
 * Todo por HTTPS; los tokens se guardan solo en las preferencias locales del telefono.
 */
object EnZonaCliente {

    const val CLIENT_ID = "ofr3Wz9nnfZaFd18OewdZYvuTaEa"
    const val REDIRECT = "http://apk-callback"
    private const val IDENTITY = "https://identity.enzona.net"
    private const val API = "https://api.enzona.net"
    private const val VERSION_APP = "1.9.11.241103"

    // ---------------- PKCE / autorizacion ----------------

    fun nuevoVerificador(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun nuevoEstado(): String = nuevoVerificador()

    fun retoS256(verificador: String): String {
        val digesto = MessageDigest.getInstance("SHA-256").digest(verificador.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digesto)
    }

    fun urlAutorizacion(verificador: String, estado: String): String {
        val q = mapOf(
            "response_type" to "code",
            "client_id" to CLIENT_ID,
            "scope" to "openid",
            "redirect_uri" to REDIRECT,
            "code_challange" to retoS256(verificador),
            "code_challange_method" to "S256",
            "state" to estado
        )
        return IDENTITY + "/oauth2/authorize?" + q.entries.joinToString("&") {
            URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
        }
    }

    fun esCallback(url: String): Boolean {
        return url.startsWith("http://apk-callback", ignoreCase = true)
    }

    private fun parametroDe(url: String, nombre: String): String? {
        return try {
            val query = URI(url).rawQuery ?: return null
            query.split("&").forEach { parte ->
                val i = parte.indexOf('=')
                val k = if (i < 0) parte else parte.substring(0, i)
                if (k == nombre) return if (i < 0) "" else parte.substring(i + 1)
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun codigoDeCallback(url: String): String? = parametroDe(url, "code")
    fun estadoDeCallback(url: String): String? = parametroDe(url, "state")

    // ---------------- sesion ----------------

    private fun prefs(context: Context) = context.getSharedPreferences("enzona", Context.MODE_PRIVATE)

    fun sesionActiva(context: Context): Boolean {
        val p = prefs(context)
        return !p.getString("access_token", "").isNullOrBlank() && !p.getString("id_token", "").isNullOrBlank()
    }

    fun sub(context: Context): String? {
        val idToken = prefs(context).getString("id_token", "") ?: return null
        return try {
            val partes = idToken.split(".")
            if (partes.size < 2) return null
            val carga = String(Base64.getUrlDecoder().decode(partes[1]), Charsets.UTF_8)
            JSONObject(carga).optString("sub").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun cerrarSesion(context: Context) {
        prefs(context).edit().clear().apply()
    }

    /** Canjea el codigo del callback por tokens y los guarda. Lanza Exception con mensaje legible. */
    fun canjear(context: Context, code: String, verificador: String) {
        val cuerpo = form(
            "client_id" to CLIENT_ID,
            "grant_type" to "authorization_code",
            "redirect_uri" to REDIRECT,
            "post_logout_redirect_uri" to "/",
            "code" to code,
            "code_verifier" to verificador
        )
        val respuesta = postFormoJson(IDENTITY + "/oauth2/token", cuerpo, "application/x-www-form-urlencoded", null)
        guardarTokens(context, respuesta)
    }

    /** Renueva el access_token con el refresh_token guardado. Devuelve true si quedo sesion valida. */
    fun refrescar(context: Context): Boolean {
        val p = prefs(context)
        val refresh = p.getString("refresh_token", "") ?: return false
        if (refresh.isBlank()) return false
        return try {
            val cuerpo = form(
                "client_id" to CLIENT_ID,
                "grant_type" to "refresh_token",
                "refresh_token" to refresh
            )
            val respuesta = postFormoJson(IDENTITY + "/oauth2/token", cuerpo, "application/x-www-form-urlencoded", null)
            guardarTokens(context, respuesta)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun guardarTokens(context: Context, respuesta: JSONObject) {
        val access = respuesta.optString("access_token", "")
        if (access.isBlank() || !respuesta.optString("token_type", "").equals("Bearer", ignoreCase = true)) {
            throw Exception("La respuesta de EnZona no es una sesion valida")
        }
        val vida = respuesta.optLong("expires_in", 0L)
        val p = prefs(context).edit()
        p.putString("access_token", access)
        val refresh = respuesta.optString("refresh_token", "")
        if (refresh.isNotBlank()) p.putString("refresh_token", refresh)
        val idToken = respuesta.optString("id_token", "")
        if (idToken.isNotBlank()) p.putString("id_token", idToken)
        if (vida > 0) p.putLong("expires_at", System.currentTimeMillis() / 1000 + vida)
        p.apply()
    }

    private fun form(vararg campos: Pair<String, String>): String =
        campos.joinToString("&") {
            URLEncoder.encode(it.first, "UTF-8") + "=" + URLEncoder.encode(it.second, "UTF-8")
        }

    // ---------------- transporte ----------------

    private fun abrir(url: String, tokens: String?): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        if (!tokens.isNullOrBlank()) conn.setRequestProperty("Authorization", "Bearer $tokens")
        conn.setRequestProperty("accept", "application/json")
        conn.setRequestProperty("Version", VERSION_APP)
        return conn
    }

    private fun cuerpoDe(conn: HttpURLConnection): String {
        val flujo = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            ?: return ""
        val total = conn.contentLengthLong
        val salida = ByteArrayOutputStream()
        val bufer = ByteArray(8192)
        try {
            while (true) {
                if (total > 0 && salida.size() >= total) break
                val leidos = flujo.read(bufer)
                if (leidos < 0) break
                salida.write(bufer, 0, leidos)
                if (total > 0 && salida.size() >= total) break
                if (salida.size() > 8 * 1024 * 1024) break
            }
        } catch (_: java.net.SocketTimeoutException) {
            // En la red cubana la conexion puede no cerrarse nunca: con lo leido basta.
        } finally {
            try { flujo.close() } catch (_: Exception) {}
        }
        return salida.toString("UTF-8")
    }

    private fun validar(texto: String): JSONObject {
        val raiz = JSONObject(texto)
        for (llave in listOf("fault", "error", "errors")) {
            if (raiz.has(llave) && !raiz.isNull(llave)) {
                val fallo = raiz.optJSONObject(llave)
                val texto = fallo?.optString("description", "") ?: ""
                throw Exception(if (texto.isNotBlank()) texto else "EnZona rechazo la operacion")
            }
        }
        return raiz
    }

    /** GET autenticado; si la sesion expiro, renueva una vez y repite. */
    private fun get(context: Context, url: String): String {
        val p = prefs(context)
        repeat(2) { intento ->
            val conn = abrir(url, p.getString("access_token", ""))
            val codigo = conn.responseCode
            val cuerpo = cuerpoDe(conn)
            if (codigo == 401 && intento == 0) {
                if (!refrescar(context)) throw Exception("Tu sesion de EnZona expiro. Inicia sesion de nuevo.")
                return@repeat
            }
            if (codigo != 200) throw Exception("EnZona respondio $codigo")
            return cuerpo
        }
        throw Exception("No se pudo leer de EnZona")
    }

    private fun post(context: Context, url: String, cuerpo: String): Pair<Int, String> {
        val p = prefs(context)
        repeat(2) { intento ->
            val conn = abrir(url, p.getString("access_token", ""))
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            val bytes = cuerpo.toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val codigo = conn.responseCode
            val texto = cuerpoDe(conn)
            if (codigo == 401 && intento == 0) {
                if (!refrescar(context)) throw Exception("Tu sesion de EnZona expiro. Inicia sesion de nuevo.")
                return@repeat
            }
            return codigo to texto
        }
        throw Exception("No se pudo enviar a EnZona")
    }

    private fun postFormoJson(url: String, cuerpo: String, tipo: String, tokens: String?): JSONObject {
        val conn = abrir(url, tokens)
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", tipo)
        conn.setRequestProperty("Access-Control-Allow-Origin", "*")
        conn.setRequestProperty("Access-Control-Allow-Credentials", "true")
        conn.setRequestProperty("Access-Control-Allow-Methods", "GET, POST, PATCH, OPTIONS")
        conn.setRequestProperty("Access-Control-Allow-Headers", "X-Requested-With, Origin, Content-Type, X-Auth-Token")
        val bytes = cuerpo.toByteArray(Charsets.UTF_8)
        conn.setFixedLengthStreamingMode(bytes.size)
        conn.outputStream.use { it.write(bytes) }
        val texto = cuerpoDe(conn)
        if (conn.responseCode != 200) {
            val error = try { JSONObject(texto).optString("error_description", "") } catch (_: Exception) { "" }
            throw Exception(if (error.isNotBlank()) error else "EnZona respondio ${conn.responseCode}")
        }
        return JSONObject(texto)
    }

    // ---------------- lecturas ----------------

    fun cuenta(context: Context): JSONObject {
        val sub = sub(context) ?: throw Exception("Sesion no valida")
        return validar(get(context, "$API/account/v1.0.0/account?username=${URLEncoder.encode(sub, "UTF-8")}"))
            .optJSONObject("account") ?: JSONObject()
    }

    fun tarjetas(context: Context): JSONArray {
        val sub = sub(context) ?: throw Exception("Sesion no valida")
        val raiz = validar(get(context, "$API/coremz/1.0.2/card/username/${URLEncoder.encode(sub, "UTF-8")}"))
        return raiz.optJSONArray("card") ?: JSONArray()
    }

    fun saldo(context: Context, tarjetaUuid: String): JSONObject {
        return validar(get(context, "$API/coremz/1.0.2/api/balance/lastOperations/${URLEncoder.encode(tarjetaUuid, "UTF-8")}"))
    }

    fun resolverQr(context: Context, codigo: String): JSONObject {
        val limpio = codigo.trim()
        if (!(limpio.startsWith("01") || limpio.startsWith("05") || limpio.startsWith("07"))) {
            throw Exception("El QR no es un codigo de EnZona")
        }
        return validar(get(context, "$API/qr/v1.0.0/qr/${URLEncoder.encode(limpio, "UTF-8")}?cash_advance=false"))
    }

    // ---------------- tarjetas: coordenadas, bancos, alta, predeterminada, baja ----------------

    /** Celdas al azar de la tarjeta de coordenadas y del PIN (otras en cada peticion). */
    fun coordenadas(context: Context): JSONObject {
        return validar(get(context, "$API/nomenclator/v1.0.0/nomenclator/coordinates"))
            .optJSONObject("coordinates") ?: JSONObject()
    }

    /** Catalogo de bancos con su certificado X.509 (base64 DER). */
    fun bancos(context: Context): JSONArray {
        return validar(get(context, "$API/nomenclator/v1.0.0/nomenclator/banks"))
            .optJSONArray("banks") ?: JSONArray()
    }

    /**
     * Vincula una tarjeta a la cuenta. [respuestas] es lo tecleado para C1, C2, P1 y P2, en ese orden.
     * La cadena va cifrada en RSA-OAEP-SHA1 con el certificado del banco; el PAN, en PKCS#1 con la clave de EnZona.
     */
    fun agregarTarjeta(
        context: Context, pan: String, vencimiento: String, titular: String,
        certificadoBanco: String, coords: JSONObject, respuestas: List<String>
    ) {
        val panLimpio = pan.replace(" ", "").replace("-", "")
        if (panLimpio.length != 16 || panLimpio.any { it !in '0'..'9' }) throw Exception("La tarjeta debe tener 16 digitos")
        if (vencimiento.length != 4 || vencimiento.any { it !in '0'..'9' }) throw Exception("El vencimiento debe ser MMAA (4 digitos)")
        if (titular.isBlank()) throw Exception("Falta el titular de la tarjeta")
        val etiquetas = listOf("C1", "C2", "P1", "P2")
        if (respuestas.size != 4 || respuestas.any { it.isEmpty() || it.any { c -> c !in '0'..'9' } }) {
            throw Exception("Las coordenadas y el PIN deben ser digitos")
        }
        val cadena = etiquetas.mapIndexed { i, e -> coords.optString(e) + respuestas[i] }.joinToString("")
        val cuerpo = JSONObject()
        cuerpo.put("pan", cifrarRsa(context, panLimpio))
        cuerpo.put("cardholder", titular)
        cuerpo.put("expdate", vencimiento)
        cuerpo.put("cadenaEncript", cifrarOaep(claveDeCertificado(certificadoBanco), cadena))
        cuerpo.put("CM", "")
        cuerpo.put("userName", sub(context) ?: throw Exception("Sesion no valida"))
        val (codigo, texto) = post(context, "$API/coremz/1.0.2/card", cuerpo.toString())
        if (codigo !in 200..299) throw Exception(mensajeFallo(texto, codigo))
    }

    /** Marca una tarjeta como predeterminada. */
    fun tarjetaPredeterminada(context: Context, tarjetaUuid: String) {
        val cuerpo = JSONObject()
        cuerpo.put("funding_source_uuid", tarjetaUuid)
        val (codigo, texto) = post(context, "$API/cards/v1.0.0/cards/default", cuerpo.toString())
        if (codigo !in 200..299) throw Exception(mensajeFallo(texto, codigo))
    }

    /** Quita una tarjeta de la cuenta. */
    fun quitarTarjeta(context: Context, tarjetaUuid: String) {
        val p = prefs(context)
        repeat(2) { intento ->
            val conn = abrir("$API/cards/v1.0.0/cards/${URLEncoder.encode(tarjetaUuid, "UTF-8")}/delete", p.getString("access_token", ""))
            conn.requestMethod = "DELETE"
            val codigo = conn.responseCode
            val texto = cuerpoDe(conn)
            if (codigo == 401 && intento == 0) {
                if (!refrescar(context)) throw Exception("Tu sesion de EnZona expiro. Inicia sesion de nuevo.")
                return@repeat
            }
            if (codigo !in 200..299) throw Exception(mensajeFallo(texto, codigo))
            return
        }
        throw Exception("No se pudo quitar la tarjeta")
    }

    /** Clave RSA publica dentro de un certificado X.509 (base64 DER) del catalogo de bancos. */
    fun claveDeCertificado(certificado: String): RSAPublicKey {
        val der = try {
            Base64.getDecoder().decode(certificado.filterNot(Char::isWhitespace))
        } catch (_: IllegalArgumentException) {
            throw Exception("El certificado del banco no es valido")
        }
        return try {
            val cert = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der))
            cert.publicKey as RSAPublicKey
        } catch (_: Exception) {
            throw Exception("El certificado del banco no se pudo leer")
        }
    }

    /** RSA-OAEP-SHA1/MGF1 con la clave del banco, para la cadena de coordenadas y PIN. */
    fun cifrarOaep(clave: RSAPublicKey, texto: String): String {
        val oaep = Cipher.getInstance("RSA/ECB/OAEPWithSHA-1AndMGF1Padding")
        oaep.init(Cipher.ENCRYPT_MODE, clave, OAEPParameterSpec("SHA-1", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT), SecureRandom())
        return Base64.getEncoder().encodeToString(oaep.doFinal(texto.toByteArray(Charsets.UTF_8)))
    }

    // ---------------- dinero ----------------

    private fun chequearPin(pin: String) {
        if (pin.length != 6 || pin.any { it !in '0'..'9' }) throw Exception("La contrasena de pago debe tener 6 digitos")
    }

    /** Transferencia desde una tarjeta EnZona a una tarjeta de 16 digitos. Devuelve el JSON de respuesta. */
    fun transferirTarjeta(
        context: Context, origenUuid: String, panDestino: String, telefono: String,
        importe: String, moneda: String, descripcion: String, pin: String
    ): JSONObject {
        chequearPin(pin)
        val pan = panDestino.replace(" ", "").replace("-", "")
        if (pan.length != 16 || pan.any { it !in '0'..'9' }) throw Exception("La tarjeta destinataria debe tener 16 digitos")
        val cuerpo = JSONObject()
        cuerpo.put("amount", importeWire(importe))
        cuerpo.put("funding_source_uuid", origenUuid)
        cuerpo.put("description", descripcion)
        cuerpo.put("currency", moneda)
        cuerpo.put("fingerprint", "")
        cuerpo.put("pan", cifrarRsa(context, pan))
        cuerpo.put("phone", telefono)
        cuerpo.put("payment_password", cifrarRsa(context, pin))
        val (codigo, texto) = post(context, "$API/transfer/v1.0.0/transfer/card", cuerpo.toString())
        if (codigo !in 200..299) throw Exception(mensajeFallo(texto, codigo))
        return try { validar(texto) } catch (_: Exception) { JSONObject() }
    }

    /** Pago de un codigo QR (01/05 persona, 07 comercio). Devuelve el JSON de respuesta. */
    fun pagarCodigo(
        context: Context, origenUuid: String, codigo: String, telefono: String,
        importe: String, moneda: String, descripcion: String, pin: String
    ): JSONObject {
        chequearPin(pin)
        val cuerpo = JSONObject()
        cuerpo.put("amount", importeWire(importe))
        cuerpo.put("funding_source_uuid", origenUuid)
        cuerpo.put("description", descripcion)
        cuerpo.put("currency", moneda)
        cuerpo.put("fingerprint", "")
        cuerpo.put("vendor_identity_code", codigo.trim())
        cuerpo.put("cash_advance", false)
        cuerpo.put("phone", telefono)
        cuerpo.put("payment_password", cifrarRsa(context, pin))
        val (codigoHttp, texto) = post(context, "$API/payment/v1.0.0/payments/vendor/code", cuerpo.toString())
        if (codigoHttp !in 200..299) throw Exception(mensajeFallo(texto, codigoHttp))
        return try { validar(texto) } catch (_: Exception) { JSONObject() }
    }

    private fun mensajeFallo(texto: String, codigo: Int): String {
        return try {
            val raiz = JSONObject(texto)
            val fallo = raiz.optJSONObject("fault")
            val textoFallo = fallo?.optString("description", "") ?: raiz.optString("error_description", "")
            if (textoFallo.isNotBlank()) textoFallo else "EnZona respondio $codigo"
        } catch (_: Exception) {
            "EnZona respondio $codigo"
        }
    }

    /** "12", "12,5", "12.50" -> "12.50" (el formato exacto que espera la API). */
    fun importeWire(texto: String): String {
        val limpio = texto.trim().replace(",", ".")
        if (limpio.isEmpty() || !Regex("""[0-9]{1,12}(\.[0-9]{1,2})?""").matches(limpio)) {
            throw Exception("El importe no es valido")
        }
        val valor = BigDecimal(limpio)
        if (valor.signum() <= 0) throw Exception("El importe debe ser mayor que cero")
        return valor.setScale(2, java.math.RoundingMode.DOWN).toPlainString()
    }

    // ---------------- cifrado RSA (clave publica de EnZona) ----------------

    private var claveCacheada: RSAPublicKey? = null

    private fun clavePublica(context: Context): RSAPublicKey {
        claveCacheada?.let { return it }
        val texto = context.resources.openRawResource(R.raw.enzona_public_key).bufferedReader().use { it.readText() }
        val inicio = "-----BEGIN PUBLIC KEY-----"
        val fin = "-----END PUBLIC KEY-----"
        val contenido = texto.trim().removePrefix(inicio).removeSuffix(fin).filterNot(Char::isWhitespace)
        val especificacion = X509EncodedKeySpec(Base64.getDecoder().decode(contenido))
        val clave = KeyFactory.getInstance("RSA").generatePublic(especificacion) as RSAPublicKey
        claveCacheada = clave
        return clave
    }

    fun cifrarRsa(context: Context, texto: String): String {
        val clave = clavePublica(context)
        val cifrador = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cifrador.init(Cipher.ENCRYPT_MODE, clave, SecureRandom())
        val bytes = cifrador.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(bytes)
    }
}
