package com.saleserp.android.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.saleserp.android.data.local.*
import com.saleserp.android.sync.LanSyncWorker
import kotlinx.coroutines.launch
import java.util.Locale

@SuppressLint("MissingPermission")
@Composable
fun CustomersSuppliersScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gson = remember { Gson() }
    val parties by db.partyDao().observeAll().collectAsState(initial = emptyList())

    var activeType by remember { mutableStateOf("customer") }
    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("القاهرة") }
    var address by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    val filtered = parties.filter {
        it.partyType == activeType &&
            (search.isBlank() || it.name.contains(search, ignoreCase = true) || it.phone.contains(search))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("إدارة العملاء والموردين والخريطة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeType == "customer",
                onClick = { activeType = "customer" },
                label = { Text("العملاء") }
            )
            FilterChip(
                selected = activeType == "supplier",
                onClick = { activeType = "supplier" },
                label = { Text("الموردون") }
            )
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("بحث بالاسم أو الهاتف") },
            modifier = Modifier.fillMaxWidth()
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (activeType == "customer") "إضافة عميل جديد" else "إضافة مورد جديد", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("الهاتف") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان التفصيلي (يُملأ تلقائياً من GPS)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("خط العرض Lat") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("خط الطول Lng") }, modifier = Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                            val loc = runCatching {
                                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                            }.getOrNull()
                            if (loc != null) {
                                latText = String.format(Locale.US, "%.5f", loc.latitude)
                                lngText = String.format(Locale.US, "%.5f", loc.longitude)
                                val geo = runCatching {
                                    @Suppress("DEPRECATION")
                                    Geocoder(context, Locale("ar")).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                                }.getOrNull()
                                if (geo != null) {
                                    address = geo.getAddressLine(0) ?: "${loc.latitude}, ${loc.longitude}"
                                    city = geo.locality ?: geo.adminArea ?: city
                                } else {
                                    address = "إحداثيات GPS: $latText, $lngText"
                                }
                                notice = "تم التقاط موقع العميل وملء العنوان تلقائياً."
                            } else {
                                notice = "فعّل صلاحية الموقع GPS على الهاتف ثم أعد المحاولة."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("التقاط GPS تلقائي")
                    }

                    OutlinedButton(
                        onClick = {
                            val q = if (latText.isNotBlank() && lngText.isNotBlank()) "geo:$latText,$lngText?q=$latText,$lngText" else "geo:0,0?q=${Uri.encode(address.ifBlank { city })}"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(q)))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("فتح Google Maps")
                    }
                }

                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val now = java.time.Instant.now().toString()
                        scope.launch {
                            val entity = LocalPartyEntity(
                                remoteCode = (if (activeType == "customer") "CUST-" else "SUP-") + (System.currentTimeMillis() % 10000),
                                partyType = activeType,
                                name = name.trim(),
                                phone = phone.trim(),
                                city = city.trim(),
                                address = address.trim(),
                                lat = latText.toDoubleOrNull(),
                                lng = lngText.toDoubleOrNull(),
                                updatedAtUtc = now
                            )
                            val id = db.partyDao().insert(entity)
                            db.syncOutboxDao().enqueue(
                                PendingSyncEntity(
                                    entityType = "customer",
                                    entityLocalId = id,
                                    label = entity.name,
                                    payloadJson = gson.toJson(
                                        mapOf(
                                            "id" to id,
                                            "name" to entity.name,
                                            "phone" to entity.phone,
                                            "city" to entity.city,
                                            "address" to entity.address,
                                            "lat" to entity.lat,
                                            "lng" to entity.lng,
                                            "balance" to 0.0
                                        )
                                    ),
                                    createdAtUtc = now
                                )
                            )
                            LanSyncWorker.triggerImmediate(context)
                            notice = "تم حفظ ${entity.name} محلياً وإضافته لطابور المزامنة."
                            name = ""; phone = ""; address = ""; latText = ""; lngText = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ محلياً ومزامنة للماستر")
                }
            }
        }

        if (notice != null) Text(notice!!, color = MaterialTheme.colorScheme.primary)

        filtered.forEach { party ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(party.name, fontWeight = FontWeight.Bold)
                    Text("الهاتف: ${party.phone} · المدينة: ${party.city} · الرصيد: ${party.balance} ج.م")
                    if (party.address.isNotBlank()) Text("العنوان: ${party.address}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (party.lat != null && party.lng != null) {
                            TextButton(onClick = {
                                val uri = Uri.parse("geo:${party.lat},${party.lng}?q=${party.lat},${party.lng}(${Uri.encode(party.name)})")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }) { Text("الموقع على الخريطة") }
                        }
                        if (party.phone.isNotBlank()) {
                            TextButton(onClick = {
                                val clean = party.phone.replace(Regex("[^0-9+]"), "")
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/2$clean")))
                            }) { Text("مراسلة واتساب") }
                        }
                    }
                }
            }
        }
    }
}