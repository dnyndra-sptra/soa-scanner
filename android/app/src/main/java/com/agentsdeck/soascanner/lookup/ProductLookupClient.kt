package com.agentsdeck.soascanner.lookup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class LookupConfig(
    val baseUrl: String,
    val storeNumber: String,
    val entity: String
)

data class LookupHttpResponse(val code: Int, val body: String)

/** Abstraksi transport supaya client bisa dites tanpa jaringan. */
fun interface LookupTransport {
    fun postJson(url: String, body: String): LookupHttpResponse
}

sealed interface LookupResult {
    data class Found(val name: String, val itemId: String?, val barcode: String?) : LookupResult
    data object NotFound : LookupResult
    data class AuthError(val code: Int) : LookupResult
    data class Failed(val message: String) : LookupResult
}

/**
 * Parser respons POST /api/soa/v1/info/searchitemproducts.
 * - 200 + success:true -> pilih item yang ITEMID/BARCODE-nya persis sama dengan SKU yang di-scan;
 *   kalau tidak ada yang persis sama -> NotFound (tidak menebak nama).
 * - 404 / "No data available in store !" -> NotFound
 * - 401/403 -> AuthError (memicu banner mode cache di UI)
 */
object ProductSearchParser {
    fun parse(code: Int, body: String, sku: String): LookupResult {
        if (code == 401 || code == 403) return LookupResult.AuthError(code)
        if (code == 404) return LookupResult.NotFound
        if (code != 200) return LookupResult.Failed("HTTP $code")
        return try {
            val root = JSONObject(body)
            if (!root.optBoolean("success", false)) {
                val msg = root.optString("message")
                return if (msg.contains("no data", ignoreCase = true)) LookupResult.NotFound
                else LookupResult.Failed(msg.ifBlank { "Respons tidak dikenali" })
            }
            val data = root.optJSONArray("data") ?: return LookupResult.NotFound
            val items = (0 until data.length()).mapNotNull { data.optJSONObject(it) }
            if (items.isEmpty()) return LookupResult.NotFound
            val target = sku.trim()
            // Hanya terima hasil yang ITEMID/BARCODE-nya persis sama dengan SKU yang di-scan;
            // hasil tunggal yang mirip (pencarian fuzzy) tidak dipakai supaya nama tidak salah tempel.
            val pick = items.firstOrNull {
                it.optString("ITEMID").trim().equals(target, ignoreCase = true) ||
                    it.optString("BARCODE").trim().equals(target, ignoreCase = true)
            } ?: return LookupResult.NotFound
            val name = pick.optString("DESCRIPTION").trim().ifEmpty { pick.optString("NAME").trim() }
            if (name.isEmpty()) return LookupResult.NotFound
            LookupResult.Found(
                name = name,
                itemId = pick.optString("ITEMID").takeIf { it.isNotBlank() },
                barcode = pick.optString("BARCODE").takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            LookupResult.Failed("Format respons tidak dikenali")
        }
    }
}

/** Transport default: HttpURLConnection ke API Gramedia SOA Mobile (tanpa autentikasi). */
object HttpUrlLookupTransport : LookupTransport {
    override fun postJson(url: String, body: String): LookupHttpResponse {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SOAScanner-Android")
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { it.readBytes().toString(StandardCharsets.UTF_8) } ?: ""
            return LookupHttpResponse(code, text)
        } finally {
            conn.disconnect()
        }
    }
}

class ProductLookupClient(
    private val config: () -> LookupConfig,
    private val transport: LookupTransport = HttpUrlLookupTransport
) {
    suspend fun lookup(sku: String): LookupResult = withContext(Dispatchers.IO) {
        val cfg = config()
        val base = cfg.baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
        val url = base + "info/searchitemproducts"
        val body = JSONObject()
            .put("StoreNumber", cfg.storeNumber)
            .put("Keyword", sku)
            .put("Entity", cfg.entity)
            .toString()
        try {
            val resp = transport.postJson(url, body)
            ProductSearchParser.parse(resp.code, resp.body, sku)
        } catch (e: Exception) {
            LookupResult.Failed(e.message ?: "Tidak dapat terhubung ke server")
        }
    }
}
