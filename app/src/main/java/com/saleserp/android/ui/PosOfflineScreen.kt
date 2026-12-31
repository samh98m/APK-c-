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

data class CartRow(val item: LocalItemEntity, val qty: Double, val unitPrice: Double)

@SuppressLint("MissingPermission")
@Composable
fun PosOfflineScreen(db: AppDatabase, activeUser: String = "مندوب المبيعات") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gson = remember { Gson() }

    val catalog by db.itemDao().observeAll().collectAsState(initial = emptyList())
    val parties by db.partyDao().observeAll().collectAsState(initial = emptyList())

    var selectedCustomer by remember { mutableStateOf<LocalPartyEntity?>(null) }
    var customerName by remember { mutableStateOf("") }
    var priceTier by remember { mutableStateOf("retail") } // retail | half | wholesale
    var invoiceType by remember { mutableStateOf("sale") } // sale | purchase | sale_return
    var cheeseColor by remember { mutableStateOf("أبيض") }
    var paymentMethod by remember { mutableStateOf("نقدي") }
    var discountText by remember { mutableStateOf("0") }
    var paidText by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var deliveryLat by remember { mutableStateOf<Double?>(null) }
    var deliveryLng by remember { mutableStateOf<Double?>(null) }
    val cart = remember { mutableStateListOf<CartRow>() }
    var notice by remember { mutableStateOf<String?>(null) }

    val subtotal = cart.sumOf { it.qty * it.unitPrice }
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val netTotal = (subtotal - discount).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("نقطة البيع السريعة (POS + GPS)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("sale" to "فاتورة بيع", "sale_return" to "مرتجع بيع", "purchase" to "مشتريات").forEach { (k, lbl) ->
                FilterChip(selected = invoiceType == k, onClick = { invoiceType = k }, label = { Text(lbl) })
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("retail" to "قطاعي", "half" to "نصف جملة", "wholesale" to "جملة").forEach { (k, lbl) ->
                FilterChip(selected = priceTier == k, onClick = { priceTier = k }, label = { Text(lbl) })
            }
        }

        Text("اختر العميل أو اكتبه يدوياً:", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            parties.filter { it.partyType == "customer" }.take(3).forEach { cust ->
                FilterChip(
                    selected = selectedCustomer?.localId == cust.localId,
                    onClick = {
                        selectedCustomer = cust
                        customerName = cust.name
                        deliveryAddress = cust.address
                        deliveryLat = cust.lat
                        deliveryLng = cust.lng
                    },
                    label = { Text(cust.name.take(16)) }
                )
            }
        }

        OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it },
            label = { Text("اسم العميل") },
            modifier = Modifier.fillMaxWidth()
        )

        Text("اضغط على الصنف لإضافته للسلة:", fontWeight = FontWeight.SemiBold)
        catalog.forEach { prod ->
            val tierPrice = when (priceTier) {
                "wholesale" -> if (prod.wholesalePrice > 0) prod.wholesalePrice else prod.salePrice
                "half" -> if (prod.halfWholesalePrice > 0) prod.halfWholesalePrice else prod.salePrice
                else -> prod.salePrice
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.itemName, fontWeight = FontWeight.Bold)
                        Text("${tierPrice} ج.م · المتاح: ${prod.stock} ${prod.unit}")
                    }
                    Button(onClick = {
                        val idx = cart.indexOfFirst { it.item.localId == prod.localId }
                        if (idx >= 0) {
                            val cur = cart[idx]
                            cart[idx] = cur.copy(qty = cur.qty + 1.0, unitPrice = tierPrice)
                        } else {
                            cart.add(CartRow(prod, 1.0, tierPrice))
                        }
                    }) { Text("+ إضافة") }
                }
            }
        }

        if (cart.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("السلة (${cart.size} أصناف) — الصافي: $netTotal ج.م", fontWeight = FontWeight.Bold)
                    cart.forEachIndexed { index, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${row.item.itemName.take(18)} × ${row.qty} = ${row.qty * row.unitPrice}")
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = {
                                    if (row.qty > 1) cart[index] = row.copy(qty = row.qty - 1) else cart.removeAt(index)
                                }) { Text("-") }
                                OutlinedButton(onClick = {
                                    cart[index] = row.copy(qty = row.qty + 1)
                                }) { Text("+") }
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = discountText, onValueChange = { discountText = it }, label = { Text("الخصم") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = paidText, onValueChange = { paidText = it }, label = { Text("المدفوع (افتراضي الكل)") }, modifier = Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("نقدي", "بطاقة", "آجل").forEach { m ->
                FilterChip(selected = paymentMethod == m, onClick = { paymentMethod = m }, label = { Text(m) })
            }
            FilterChip(
                selected = cheeseColor == "أبيض",
                onClick = { cheeseColor = if (cheeseColor == "أبيض") "أصفر" else "أبيض" },
                label = { Text("جبنة: $cheeseColor") }
            )
        }

        OutlinedTextField(
            value = deliveryAddress,
            onValueChange = { deliveryAddress = it },
            label = { Text("موقع التسليم (GPS / Google Maps)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    val loc = runCatching {
                        lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    }.getOrNull()
                    if (loc != null) {
                        deliveryLat = loc.latitude
                        deliveryLng = loc.longitude
                        val geo = runCatching {
                            @Suppress("DEPRECATION")
                            Geocoder(context, Locale("ar")).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                        }.getOrNull()
                        deliveryAddress = geo?.getAddressLine(0) ?: "GPS: ${loc.latitude}, ${loc.longitude}"
                        notice = "تم تسجيل موقع الفاتورة المباشر تلقائياً."
                    } else {
                        notice = "فعّل GPS على الهاتف لالتقاط موقع التسليم."
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("موقع الفاتورة GPS") }

            OutlinedButton(
                onClick = {
                    val q = if (deliveryLat != null && deliveryLng != null) "geo:$deliveryLat,$deliveryLng?q=$deliveryLat,$deliveryLng" else "geo:0,0?q=${Uri.encode(deliveryAddress.ifBlank { "القاهرة" })}"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(q)))
                },
                modifier = Modifier.weight(1f)
            ) { Text("فتح الخريطة") }
        }

        Button(
            onClick = {
                if (cart.isEmpty()) {
                    notice = "أضف صنفاً واحداً على الأقل للسلة أولاً."
                    return@Button
                }
                val cleanCustomer = customerName.ifBlank { "عميل نقدي" }
                val paid = paidText.toDoubleOrNull() ?: if (paymentMethod == "آجل") 0.0 else netTotal
                val now = java.time.Instant.now().toString()
                val invNumber = "AND-${System.currentTimeMillis() % 100000}"

                scope.launch {
                    val itemMaps = cart.map { row ->
                        mapOf(
                            "productId" to row.item.localId,
                            "productName" to row.item.itemName,
                            "sku" to row.item.sku,
                            "quantity" to row.qty,
                            "unitPrice" to row.unitPrice,
                            "total" to (row.qty * row.unitPrice)
                        )
                    }
                    val entity = LocalInvoiceEntity(
                        invoiceNumber = invNumber,
                        invoiceDate = java.time.LocalDate.now().toString(),
                        invoiceType = invoiceType,
                        customerName = cleanCustomer,
                        itemsJson = gson.toJson(itemMaps),
                        discount = discount,
                        totalAmount = netTotal,
                        paidAmount = paid,
                        paymentMethod = paymentMethod,
                        cheeseColor = cheeseColor,
                        salesRepName = activeUser,
                        status = if (paid >= netTotal) "مدفوعة" else "معلقة",
                        deliveryAddress = deliveryAddress,
                        deliveryLat = deliveryLat,
                        deliveryLng = deliveryLng,
                        createdAtUtc = now
                    )
                    val localId = db.invoiceDao().insert(entity)

                    cart.forEach { row ->
                        val stockDelta = if (invoiceType == "sale") -row.qty else row.qty
                        db.itemDao().adjustStock(row.item.localId, stockDelta)
                    }

                    db.auditLogDao().insert(
                        LocalAuditLogEntity(
                            action = "CREATE_INVOICE",
                            details = "إصدار فاتورة $invNumber للعميل $cleanCustomer بقيمة $netTotal",
                            actorUsername = activeUser,
                            createdAtUtc = now
                        )
                    )

                    val exportPayload = mapOf(
                        "id" to localId,
                        "invoiceNumber" to invNumber,
                        "date" to entity.invoiceDate,
                        "customerId" to (selectedCustomer?.localId ?: 1),
                        "customerName" to cleanCustomer,
                        "items" to itemMaps,
                        "subtotal" to subtotal,
                        "discount" to discount,
                        "tax" to 0,
                        "total" to netTotal,
                        "paymentMethod" to paymentMethod,
                        "paidAmount" to paid,
                        "invoiceType" to invoiceType,
                        "cheeseColor" to cheeseColor,
                        "deliveryAddress" to deliveryAddress,
                        "deliveryLat" to deliveryLat,
                        "deliveryLng" to deliveryLng,
                        "status" to entity.status,
                        "notes" to "مسجلة من تطبيق الأندرويد الكامل"
                    )

                    db.syncOutboxDao().enqueue(
                        PendingSyncEntity(
                            entityType = "invoice",
                            entityLocalId = localId,
                            label = invNumber,
                            payloadJson = gson.toJson(exportPayload),
                            createdAtUtc = now
                        )
                    )
                    LanSyncWorker.triggerImmediate(context)
                    notice = "تم حفظ الفاتورة $invNumber محلياً في قاعدة الهاتف ووضعها في طابور المزامنة للماستر."
                    cart.clear()
                    paidText = ""
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("اعتماد وحفظ الفاتورة (${netTotal} ج.م)")
        }

        if (notice != null) {
            Text(text = notice!!, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}