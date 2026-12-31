package com.saleserp.android.ui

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

@Composable
fun ProductsInventoryScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gson = remember { Gson() }

    val items by db.itemDao().observeAll().collectAsState(initial = emptyList())
    val tasks by db.operationTaskDao().observeAll().collectAsState(initial = emptyList())

    var subTab by remember { mutableIntStateOf(0) }
    var sku by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var wholesale by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var cheeseColor by remember { mutableStateOf("بيضاء") }
    var extraTitle by remember { mutableStateOf("") }
    var extraQty by remember { mutableStateOf("1") }
    var notice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("المنتجات والمخازن والجرد والتبريد", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الأصناف", "الجرد والهالك", "التبريد والجرادل", "أصناف غير مكودة").forEachIndexed { idx, label ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
            }
        }

        if (subTab == 0) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إضافة / تكويد صنف جبنة جديد", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("الكود SKU") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("الرصيد") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("قطاعي") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wholesale, onValueChange = { wholesale = it }, label = { Text("جملة") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("التكلفة") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = cheeseColor == "بيضاء", onClick = { cheeseColor = "بيضاء" }, label = { Text("جبنة بيضاء") })
                        FilterChip(selected = cheeseColor == "صفراء", onClick = { cheeseColor = "صفراء" }, label = { Text("جبنة صفراء") })
                    }
                    Button(
                        onClick = {
                            if (name.isBlank()) return@Button
                            val now = java.time.Instant.now().toString()
                            val cleanSku = sku.ifBlank { "CH-${System.currentTimeMillis() % 10000}" }
                            val saleP = price.toDoubleOrNull() ?: 0.0
                            val wholeP = wholesale.toDoubleOrNull() ?: saleP
                            val costP = cost.toDoubleOrNull() ?: 0.0
                            val qtyVal = stock.toDoubleOrNull() ?: 0.0
                            scope.launch {
                                val entity = LocalItemEntity(
                                    sku = cleanSku,
                                    itemName = name.trim(),
                                    salePrice = saleP,
                                    wholesalePrice = wholeP,
                                    halfWholesalePrice = (saleP + wholeP) / 2.0,
                                    supplierPrice = costP,
                                    stock = qtyVal,
                                    cheeseColor = cheeseColor,
                                    updatedAtUtc = now
                                )
                                val id = db.itemDao().insert(entity)
                                db.syncOutboxDao().enqueue(
                                    PendingSyncEntity(
                                        entityType = "product",
                                        entityLocalId = id,
                                        label = entity.itemName,
                                        payloadJson = gson.toJson(
                                            mapOf(
                                                "id" to id,
                                                "sku" to entity.sku,
                                                "name" to entity.itemName,
                                                "price" to entity.salePrice,
                                                "wholesalePrice" to entity.wholesalePrice,
                                                "cost" to entity.supplierPrice,
                                                "stock" to entity.stock,
                                                "cheeseColor" to entity.cheeseColor
                                            )
                                        ),
                                        createdAtUtc = now
                                    )
                                )
                                LanSyncWorker.triggerImmediate(context)
                                notice = "تم حفظ الصنف ${entity.itemName} وإرساله لطابور المزامنة."
                                sku = ""; name = ""; price = ""; wholesale = ""; cost = ""; stock = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ الصنف محلياً") }
                }
            }

            items.forEach { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${item.itemName} (${item.sku})", fontWeight = FontWeight.Bold)
                        Text("قطاعي: ${item.salePrice} · جملة: ${item.wholesalePrice} · المتاح: ${item.stock} ${item.unit} · ${item.cheeseColor}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch { db.itemDao().adjustStock(item.localId, 1.0) }
                            }) { Text("+1 مخزون") }
                            OutlinedButton(onClick = {
                                scope.launch { db.itemDao().adjustStock(item.localId, -1.0) }
                            }) { Text("-1 مخزون") }
                        }
                    }
                }
            }
        } else {
            val targetKind = when (subTab) {
                1 -> "stocktaking"
                2 -> "cold_chain"
                else -> "unlisted_request"
            }
            val titleHint = when (subTab) {
                1 -> "بند جرد / تالف / صلاحية"
                2 -> "سجل تبريد / عهدة جرادل"
                else -> "طلب صنف غير مكود من المندوب"
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = extraTitle, onValueChange = { extraTitle = it }, label = { Text(titleHint) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = extraQty, onValueChange = { extraQty = it }, label = { Text("الكمية / القراءة") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (extraTitle.isBlank()) return@Button
                            scope.launch {
                                db.operationTaskDao().insert(
                                    LocalOperationTaskEntity(
                                        taskKind = targetKind,
                                        title = extraTitle.trim(),
                                        amountOrQty = extraQty.toDoubleOrNull() ?: 0.0,
                                        dueDate = java.time.LocalDate.now().toString(),
                                        createdAtUtc = java.time.Instant.now().toString()
                                    )
                                )
                                notice = "تم التسجيل في قاعدة الهاتف بنجاح."
                                extraTitle = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تسجيل") }
                }
            }
            tasks.filter { it.taskKind == targetKind || (subTab == 1 && it.taskKind == "damaged_stock") || (subTab == 2 && it.taskKind == "crate_tracking") }
                .forEach { t ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(t.title, fontWeight = FontWeight.Bold)
                            Text("القيمة/الكمية: ${t.amountOrQty} · التاريخ: ${t.dueDate}")
                        }
                    }
                }
        }
        if (notice != null) Text(notice!!, color = MaterialTheme.colorScheme.primary)
    }
}