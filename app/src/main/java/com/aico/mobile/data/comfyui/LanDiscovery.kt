package com.aico.mobile.data.comfyui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class LanScanResult(
    val urls: List<String>,
    val subnet: String,
)

/**
 * Probes the local /24 for a ComfyUI on its default port. Deliberately small:
 * 48 concurrent short-timeout requests, so a missing server costs a few seconds.
 */
suspend fun discoverComfyServers(context: Context): Result<LanScanResult> =
    withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_LOCAL_NETWORK,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext Result.failure(
                SecurityException("需要先允许访问本地网络，才能自动查找服务器"),
            )
        }
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return@withContext Result.failure(IOException("无法读取网络状态"))
        val network = manager.activeNetwork
            ?: return@withContext Result.failure(IOException("手机还没有连接网络"))
        val properties = manager.getLinkProperties(network)
            ?: return@withContext Result.failure(IOException("无法读取局域网信息"))
        val local = properties.linkAddresses.firstOrNull {
            it.address is Inet4Address && !it.address.isLoopbackAddress
        } ?: return@withContext Result.failure(IOException("请先连接 Wi-Fi 或电脑所在的局域网"))

        val ip = local.address as Inet4Address
        val octets = ip.address.copyOf()
        val base = octets.copyOf().also { it[3] = 0 }
        val candidates = LinkedHashSet<String>()
        for (host in 1..254) {
            val address = base.copyOf().also { it[3] = host.toByte() }
            runCatching { InetAddress.getByAddress(address).hostAddress }
                .getOrNull()
                ?.let { candidates += it }
        }
        // Android emulators reach the host machine through 10.0.2.2.
        if (ip.hostAddress?.startsWith("10.0.2.") == true) candidates += "10.0.2.2"

        val client = OkHttpClient.Builder()
            .connectTimeout(450, TimeUnit.MILLISECONDS)
            .readTimeout(550, TimeUnit.MILLISECONDS)
            .callTimeout(800, TimeUnit.MILLISECONDS)
            .build()
        val found = mutableListOf<String>()
        coroutineScope {
            candidates.chunked(48).forEach { chunk ->
                chunk.map { host ->
                    async {
                        val url = "http://$host:8188"
                        val ok = runCatching {
                            val request = Request.Builder().url("$url/system_stats").get().build()
                            client.newCall(request).execute().use { it.isSuccessful }
                        }.getOrDefault(false)
                        if (ok) synchronized(found) { found += url }
                    }
                }.awaitAll()
            }
        }
        Result.success(
            LanScanResult(
                urls = found.sorted(),
                subnet = "${ip.hostAddress}/${local.prefixLength}",
            ),
        )
    }
