package com.saleserp.android.sync

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.saleserp.android.data.local.PendingSyncEntity
import com.saleserp.android.data.prefs.MasterSyncSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class PingResponse(
    val reachable: Boolean,
    val message: String
)

class MasterSyncApi {
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun pingMaster(settings: MasterSyncSettings): PingResponse = withContext(Dispatchers.IO) {
        val url = "${settings.baseUrl()}/api/ping"
        val req = Request.Builder().url(url).get().build()
        try {
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) {
                    PingResponse(true, "تم الاتصال بجهاز الماستر بنجاح على ${settings.masterIp}:${settings.masterPort}")
                } else {
                    PingResponse(false, "رد الخادم برمز ${res.code}")
                }
            }
        } catch (ex: Exception) {
            PingResponse(false, "تعذر الوصول لجهاز الماستر: ${ex.localizedMessage ?: "غير متصل بنفس الشبكة"}")
        }
    }

    suspend fun exportBatch(
        settings: MasterSyncSettings,
        deviceId: String,
        items: List<PendingSyncEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        val customers = mutableListOf<Any>()
        val products = mutableListOf<Any>()
        val invoices = mutableListOf<Any>()

        for (entry in items) {
            val elem = JsonParser.parseString(entry.payloadJson)
            when (entry.entityType) {
                "customer" -> customers.add(elem)
                "product" -> products.add(elem)
                "invoice" -> invoices.add(elem)
            }
        }

        val payloadMap = mapOf(
            "deviceId" to deviceId,
            "deviceName" to settings.deviceName,
            "targetDatabase" to settings.databaseName,
            "exportedAtUtc" to java.time.Instant.now().toString(),
            "customers" to customers,
            "products" to products,
            "invoices" to invoices,
            "recordIds" to items.map { "${it.entityType}-${it.entityLocalId}" }
        )

        val json = gson.toJson(payloadMap)
        val url = "${settings.baseUrl()}/api/sync/export"
        val req = Request.Builder()
            .url(url)
            .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return@withContext try {
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) {
                    Result.success(items.size)
                } else {
                    Result.failure(IllegalStateException("HTTP ${res.code}"))
                }
            }
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }
}