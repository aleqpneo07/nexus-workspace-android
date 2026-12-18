package dev.quintero.nexus.feature.webhooks

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.util.concurrent.TimeUnit

object WebhooksNetworkEngine {

    private val httpsClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3500, TimeUnit.MILLISECONDS)
            .readTimeout(5000, TimeUnit.MILLISECONDS)
            .writeTimeout(5000, TimeUnit.MILLISECONDS)
            .build()
    }

    suspend fun checkHost(item: QuickAccessItemEntity): ProbeResult = withContext(Dispatchers.IO) {
        val rawTarget = item.targetUrlOrHost.trim()
        val now = System.currentTimeMillis()
        if (rawTarget.isBlank()) {
            return@withContext ProbeResult(
                itemId = item.id,
                isOnline = false,
                summary = "Destino vacío",
                checkedAtMillis = now
            )
        }

        if (rawTarget.startsWith("https://", ignoreCase = true)) {
            return@withContext executeHttpsRequest(
                itemId = item.id,
                url = rawTarget,
                method = "GET",
                headers = emptyMap(),
                bodyJson = ""
            )
        }

        if (rawTarget.startsWith("http://", ignoreCase = true)) {
            val uri = runCatching { URI(rawTarget) }.getOrNull()
            val host = uri?.host.orEmpty()
            if (!WebhooksDomainHelper.isPrivateLanHost(host)) {
                return@withContext ProbeResult(
                    itemId = item.id,
                    isOnline = false,
                    summary = "Solo HTTPS en Internet",
                    checkedAtMillis = now
                )
            }
            return@withContext executePrivateLanHttp(
                itemId = item.id,
                url = rawTarget,
                method = "GET",
                headers = emptyMap(),
                bodyJson = ""
            )
        }

        val (host, resolvedPort) = WebhooksDomainHelper.extractHostAndPort(rawTarget, item.port)
        if (host.isBlank() || resolvedPort <= 0) {
            return@withContext ProbeResult(
                itemId = item.id,
                isOnline = false,
                summary = "Host/puerto inválido",
                checkedAtMillis = now
            )
        }

        val startMs = System.currentTimeMillis()
        return@withContext runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, resolvedPort), 2500)
            }
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            ProbeResult(
                itemId = item.id,
                isOnline = true,
                latencyMs = latency,
                summary = "Online · $latency ms",
                checkedAtMillis = System.currentTimeMillis()
            )
        }.getOrElse {
            ProbeResult(
                itemId = item.id,
                isOnline = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                summary = "Sin respuesta",
                checkedAtMillis = System.currentTimeMillis()
            )
        }
    }

    suspend fun triggerWebhook(item: QuickAccessItemEntity): ProbeResult = withContext(Dispatchers.IO) {
        val rawUrl = item.targetUrlOrHost.trim()
        val now = System.currentTimeMillis()
        val method = item.httpMethod.trim().uppercase().let { m ->
            if (m in setOf("GET", "POST", "PUT", "PATCH", "DELETE")) m else "POST"
        }
        val headers = WebhooksDomainHelper.parseHeadersJson(item.headersJson)

        if (rawUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext executeHttpsRequest(
                itemId = item.id,
                url = rawUrl,
                method = method,
                headers = headers,
                bodyJson = item.bodyJson
            )
        }

        if (rawUrl.startsWith("http://", ignoreCase = true)) {
            val uri = runCatching { URI(rawUrl) }.getOrNull()
            val host = uri?.host.orEmpty()
            if (!WebhooksDomainHelper.isPrivateLanHost(host)) {
                return@withContext ProbeResult(
                    itemId = item.id,
                    isOnline = false,
                    summary = "Solo HTTPS permitido para URLs externas",
                    checkedAtMillis = now
                )
            }
            return@withContext executePrivateLanHttp(
                itemId = item.id,
                url = rawUrl,
                method = method,
                headers = headers,
                bodyJson = item.bodyJson
            )
        }

        ProbeResult(
            itemId = item.id,
            isOnline = false,
            summary = "URL debe usar https:// (o http:// LAN privada)",
            checkedAtMillis = now
        )
    }

    private fun executeHttpsRequest(
        itemId: String,
        url: String,
        method: String,
        headers: Map<String, String>,
        bodyJson: String
    ): ProbeResult {
        val startMs = System.currentTimeMillis()
        return runCatching {
            val builder = Request.Builder().url(url)
            headers.forEach { (k, v) -> builder.header(k, v) }
            builder.header("Accept", "application/json, text/plain, */*")

            when (method) {
                "GET" -> builder.get()
                "DELETE" -> {
                    if (bodyJson.isNotBlank()) {
                        builder.delete(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    } else {
                        builder.delete()
                    }
                }
                else -> {
                    val payload = bodyJson.ifBlank { "{}" }
                    builder.method(method, payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                }
            }

            httpsClient.newCall(builder.build()).execute().use { resp ->
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val code = resp.code
                val ok = resp.isSuccessful
                val statusLabel = if (ok) "$code OK" else "HTTP $code"
                ProbeResult(
                    itemId = itemId,
                    isOnline = ok,
                    statusCode = code,
                    latencyMs = latency,
                    summary = "$statusLabel · $latency ms",
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
        }.getOrElse { err ->
            ProbeResult(
                itemId = itemId,
                isOnline = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                summary = err.localizedMessage?.take(42) ?: "Error de red",
                checkedAtMillis = System.currentTimeMillis()
            )
        }
    }

    /**
     * Private RFC-1918 LAN HTTP/1.1 client over Socket so local 192.168.x.x / 10.x.x.x webhooks
     * operate without disabling Android's global usesCleartextTraffic="false" protection.
     */
    private fun executePrivateLanHttp(
        itemId: String,
        url: String,
        method: String,
        headers: Map<String, String>,
        bodyJson: String
    ): ProbeResult {
        val startMs = System.currentTimeMillis()
        return runCatching {
            val uri = URI(url)
            val host = uri.host ?: error("Host LAN inválido")
            require(WebhooksDomainHelper.isPrivateLanHost(host)) { "Solo LAN privada permitida" }

            val port = if (uri.port > 0) uri.port else 80
            val rawPath = buildString {
                append(uri.rawPath?.takeIf { it.isNotBlank() } ?: "/")
                if (!uri.rawQuery.isNullOrBlank()) {
                    append("?").append(uri.rawQuery)
                }
            }

            val bodyBytes = if (method == "GET") {
                ByteArray(0)
            } else {
                bodyJson.ifBlank { "{}" }.toByteArray(Charsets.UTF_8)
            }

            val statusLine: String = Socket().use { socket ->
                socket.soTimeout = 4000
                socket.connect(InetSocketAddress(host, port), 2500)

                val out = socket.getOutputStream()
                val headerBlock = buildString {
                    append("$method $rawPath HTTP/1.1\r\n")
                    append("Host: $host:$port\r\n")
                    append("Connection: close\r\n")
                    append("Accept: application/json, text/plain, */*\r\n")
                    headers.forEach { (k, v) ->
                        val cleanK = k.replace("\r", "").replace("\n", "")
                        val cleanV = v.replace("\r", "").replace("\n", "")
                        append("$cleanK: $cleanV\r\n")
                    }
                    if (bodyBytes.isNotEmpty()) {
                        append("Content-Type: application/json; charset=utf-8\r\n")
                        append("Content-Length: ${bodyBytes.size}\r\n")
                    }
                    append("\r\n")
                }
                out.write(headerBlock.toByteArray(Charsets.US_ASCII))
                if (bodyBytes.isNotEmpty()) {
                    out.write(bodyBytes)
                }
                out.flush()

                BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.US_ASCII))
                    .readLine()
                    .orEmpty()
            }

            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val code = statusLine.split(' ').getOrNull(1)?.toIntOrNull()
            if (code == null) {
                ProbeResult(
                    itemId = itemId,
                    isOnline = false,
                    latencyMs = latency,
                    summary = "Respuesta HTTP inválida",
                    checkedAtMillis = System.currentTimeMillis()
                )
            } else {
                val ok = code in 200..299
                ProbeResult(
                    itemId = itemId,
                    isOnline = ok,
                    statusCode = code,
                    latencyMs = latency,
                    summary = (if (ok) "$code OK" else "HTTP $code") + " · $latency ms",
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
        }.getOrElse {
            ProbeResult(
                itemId = itemId,
                isOnline = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                summary = "Sin conexión LAN",
                checkedAtMillis = System.currentTimeMillis()
            )
        }
    }
}
