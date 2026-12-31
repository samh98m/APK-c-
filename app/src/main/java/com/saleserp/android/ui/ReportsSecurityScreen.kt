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
import com.saleserp.android.data.local.AppDatabase

@Composable
fun ReportsSecurityScreen(
    db: AppDatabase,
    activeUserRole: String,
    onSwitchUserRole: (String) -> Unit,
    onLockScreen: () -> Unit
) {
    val context = LocalContext.current
    val invoices by db.invoiceDao().observeAll().collectAsState(initial = emptyList())
    val items by db.itemDao().observeAll().collectAsState(initial = emptyList())
    val logs by db.auditLogDao().observeAll().collectAsState(initial = emptyList())
    var subTab by remember { mutableIntStateOf(0) }

    val totalSales = invoices.sumOf { it.totalAmount }
    val estimatedCost = totalSales * 0.78
    val estProfit = totalSales - estimatedCost

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("التقارير والأمان والصلاحيات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الأرباح والتصدير", "سجل الرقابة", "المستخدمون والـ PIN").forEachIndexed { idx, label ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
            }
        }

        if (subTab == 0) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ملخص الربحية والتقارير", fontWeight = FontWeight.Bold)
                    Text("إجمالي المبيعات: $totalSales ج.م")
                    Text("التكلفة التقديرية: $estimatedCost ج.م")
                    Text("صافي الربح التقديري: $estProfit ج.م", fontWeight = FontWeight.Bold)
                    Text("عدد الأصناف بالمخزن: ${items.size}")
                    Button(
                        onClick = {
                            val csv = buildString {
                                appendLine("InvoiceNumber,Customer,Total,Paid,Status")
                                invoices.forEach { appendLine("${it.invoiceNumber},${it.customerName},${it.totalAmount},${it.paidAmount},${it.status}") }
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, csv)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(share, "تصدير التقرير CSV"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("مشاركة وتصدير تقرير CSV") }
                }
            }
        } else if (subTab == 1) {
            if (logs.isEmpty()) Text("سيظهر هنا سجل كل العمليات والتعديلات فور تنفيذها.")
            logs.forEach { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${log.action} — ${log.actorUsername}", fontWeight = FontWeight.Bold)
                        Text("${log.details} · ${log.createdAtUtc}")
                    }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المستخدم النشط حالياً: $activeUserRole", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("المالك (Owner)" to "owner", "مدير النظام" to "admin", "مندوب مبيعات" to "sales", "محاسب" to "accountant").forEach { (lbl, role) ->
                            FilterChip(selected = activeUserRole == role, onClick = { onSwitchUserRole(role) }, label = { Text(lbl) })
                        }
                    }
                    Button(onClick = onLockScreen, modifier = Modifier.fillMaxWidth()) {
                        Text("قفل شاشة الكاشير بالـ PIN الآن (رمز الفتح: 1234)")
                    }
                }
            }
        }
    }
}