package com.jeebty.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class FxRateData(
    val market: Double,
    val official: Double,
    val timestamp: String,
    val freshness: String
)

object FxRepository {
    private const val MARKET_URL = "https://sypnow.com/api/v1/rates/latest?type=market&pair=USD_SYP&city=damascus"
    private const val OFFICIAL_URL = "https://sypnow.com/api/v1/rates/latest?type=official&pair=USD_SYP"
    private const val SERIES_URL = "https://sypnow.com/api/v1/rates/series?pair=USD_SYP&type=market&range=1m&city=damascus"

    private var lastSpTodayAttemptMs = 0L

    /** sypnow أولاً، وإذا فشل نجرّب sp-today (مع حد أدنى بين الطلبات لحماية الحصة). */
    /** اسم مصدر آخر سعر انجلب (للعرض بالواجهة) */
    val source = kotlinx.coroutines.flow.MutableStateFlow("SYPNow")

    suspend fun fetchLatestFx(): FxRateData? {
        fetchFromSypnow()?.let { source.value = "SYPNow"; return it }
        fetchFromSpToday()?.let { source.value = "sp-today"; return it }
        return null
    }

    private suspend fun fetchFromSpToday(): FxRateData? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - lastSpTodayAttemptMs < FxConfig.SPTODAY_MIN_INTERVAL_HOURS * 3_600_000L) return@withContext null
        lastSpTodayAttemptMs = now
        try {
            val json = getJson(FxConfig.SPTODAY_URL, mapOf("X-API-Key" to FxConfig.SPTODAY_KEY))
                ?: return@withContext null
            if (!json.optBoolean("ok", false)) return@withContext null
            val cur = json.optJSONObject("data")?.optJSONObject("currency") ?: return@withContext null
            val dm = cur.optJSONObject("cities")?.optJSONObject("damascus") ?: return@withContext null
            val buy = dm.optDouble("buy", 0.0)
            val sell = dm.optDouble("sell", 0.0)
            var mid = if (buy > 0 && sell > 0) (buy + sell) / 2.0 else maxOf(buy, sell)
            // الـ API بيرجع بالليرة القديمة (unit = "old")؛ التطبيق بيشتغل بالجديدة (÷100).
            if (json.optJSONObject("data")?.optString("unit") == "old") mid /= 100.0
            if (mid <= 0.0 || mid.isNaN()) return@withContext null
            FxRateData(
                market = mid,
                official = 0.0,
                timestamp = cur.optString("updated_at", "").ifBlank { java.time.Instant.now().toString() },
                freshness = "fresh"
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchFromSypnow(): FxRateData? = withContext(Dispatchers.IO) {
        try {
            val marketJson = getJson(MARKET_URL) ?: return@withContext null
            val mArr = marketJson.optJSONArray("data") ?: return@withContext null
            var mItem: JSONObject? = null
            for (i in 0 until mArr.length()) {
                val obj = mArr.optJSONObject(i) ?: continue
                if (obj.optString("sourceType") == "market" && obj.optString("city") == "damascus") {
                    mItem = obj
                    break
                }
            }
            if (mItem == null && mArr.length() > 0) mItem = mArr.optJSONObject(0)
            val mid = mItem?.optDouble("mid", 0.0) ?: 0.0
            if (mid <= 0.0 || mid.isNaN()) return@withContext null

            val ts = mItem?.optString("timestamp", "")?.ifBlank { java.time.Instant.now().toString() }
                ?: java.time.Instant.now().toString()
            val freshness = mItem?.optString("freshness", "fresh")?.ifBlank { "fresh" } ?: "fresh"

            var officialMid = 0.0
            val offJson = getJson(OFFICIAL_URL)
            val oArr = offJson?.optJSONArray("data")
            if (oArr != null) {
                for (i in 0 until oArr.length()) {
                    val obj = oArr.optJSONObject(i) ?: continue
                    if (obj.optString("sourceType") == "official") {
                        officialMid = obj.optDouble("mid", 0.0)
                        break
                    }
                }
            }
            FxRateData(
                market = mid,
                official = if (officialMid.isNaN()) 0.0 else officialMid,
                timestamp = ts,
                freshness = freshness
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchMonthlyChangePct(): Double? = withContext(Dispatchers.IO) {
        try {
            val json = getJson(SERIES_URL) ?: return@withContext null
            val stats = json.optJSONObject("data")?.optJSONObject("stats") ?: return@withContext null
            if (stats.has("changePct") && !stats.isNull("changePct")) {
                val v = stats.getDouble("changePct")
                if (!v.isNaN()) v else null
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun getJson(urlStr: String, headers: Map<String, String> = emptyMap()): JSONObject? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "JeebtyAndroid/1.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                JSONObject(text)
            } else null
        } finally {
            conn.disconnect()
        }
    }

    fun observeOnline(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        fun isOnlineNow(): Boolean {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        trySend(isOnlineNow())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(isOnlineNow()) }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        val req = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        cm.registerNetworkCallback(req, callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }
}
