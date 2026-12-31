package com.saleserp.android.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saleserp.android.data.local.*
import com.saleserp.android.sync.LanSyncWorker
import kotlinx.coroutines.launch

@Composable
fun InvoicesReceiptsScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val invoices by db.invoiceDao().observeAll().collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf("الكل") }
    var search by remember { mutableStateOf("") }

    val filtered = invoices.filter { inv ->
        val matchesFilter = when (filter) {
            "مدفوعة" -> inv.status == "مدفوعة"
            "معلقة" -> inv.status == "معلقة"
            "مرتجع" -> inv.invoiceType.contains("return")
            else -> true
        }
        val matchesQuery = search.isBlank() || inv.customerName.contains(search, true) || inv.invoiceNumber.contains(search, true)
        matchesFilter && matchesQuery
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("سجل الفواتير والمرتجعات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("بحث برقم الفاتورة أو العميل") }, modifier = Modifier.fillMaxWidth())

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الكل", "مدفوعة", "معلقة", "مرتجع").forEach { tag ->
                FilterChip(selected = filter == tag, onClick = { filter = tag }, label = { Text(tag) })
            }
        }

        filtered.forEach { inv ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${inv.invoiceNumber} — ${inv.customerName}", fontWeight = FontWeight.Bold)
                    Text("الإجمالي: ${inv.totalAmount} ج.م · المدفوع: ${inv.paidAmount} ج.م · ${inv.status} (${inv.invoiceType})")
                    if (inv.deliveryAddress.isNotBlank()) {
                        Text("التسليم: ${inv.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (inv.status != "مدفوعة") {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    db.invoiceDao().markPaid(inv.localId, inv.totalAmount)
                                }
                            }) { Text("تحصيل كامل") }
                        }
                        OutlinedButton(onClick = {
                            val now = java.time.Instant.now().toString()
                            scope.launch {
                                val retInv = inv.copy(
                                    localId = 0,
                                    invoiceNumber = "RET-${inv.invoiceNumber}",
                                    invoiceType = "sale_return",
                                    status = "مدفوعة",
                                    notes = "مرتجع من ${inv.invoiceNumber}",
                                    syncStatus = SyncState.PENDING,
                                    createdAtUtc = now
                                )
                                val newId = db.invoiceDao().insert(retInv)
                                db.syncOutboxDao().enqueue(
                                    PendingSyncEntity(
                                        entityType = "invoice",
                                        entityLocalId = newId,
                                        label = retInv.invoiceNumber,
                                        payloadJson = "{"invoiceNumber":"${retInv.invoiceNumber}","customerName":"${retInv.customerName}","total":${retInv.totalAmount},"invoiceType":"sale_return"}",
                                        createdAtUtc = now
                                    )
                                )
                                LanSyncWorker.triggerImmediate(context)
                            }
                        }) { Text("مرتجع") }
                        TextButton(onClick = {
                            val msg = "فاتورة رقم ${inv.invoiceNumber}\nالعميل: ${inv.customerName}\nالإجمالي: ${inv.totalAmount} ج.م\nالمدفوع: ${inv.paidAmount} ج.م\nالموقع: ${inv.deliveryAddress}"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, msg)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "مشاركة الفاتورة / واتساب"))
                        }) { Text("مشاركة / واتساب") }
                    }
                }
            }
        }
    }
}