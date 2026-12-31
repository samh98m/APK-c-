package com.saleserp.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saleserp.android.data.local.AppDatabase
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    db: AppDatabase,
    pendingSyncCount: Int,
    onNavigateRoute: (String) -> Unit
) {
    val invoices by db.invoiceDao().observeAll().collectAsState(initial = emptyList())
    val items by db.itemDao().observeAll().collectAsState(initial = emptyList())
    val parties by db.partyDao().observeAll().collectAsState(initial = emptyList())
    val treasury by db.treasuryDao().observeAll().collectAsState(initial = emptyList())

    var dailyGoal by remember { mutableFloatStateOf(15000f) }

    val totalSales = invoices.filter { it.invoiceType == "sale" }.sumOf { it.totalAmount }
    val totalCollected = invoices.filter { it.invoiceType == "sale" }.sumOf { it.paidAmount }
    val lowStockCount = items.count { it.stock <= it.minStock }
    val treasuryBalance = treasury.sumOf {
        when (it.entryType) {
            "treasury_in", "collection" -> it.amount
            "expense", "owner_expense", "supplier_payment" -> -it.amount
            else -> 0.0
        }
    }
    val progress = (totalSales / dailyGoal.toDouble()).coerceIn(0.0, 1.0).toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "لوحة التحكم — منظومة المبيعات",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMiniCard("إجمالي المبيعات", "${totalSales.roundToInt()} ج.م", Modifier.weight(1f))
            KpiMiniCard("المحصل النقدي", "${totalCollected.roundToInt()} ج.م", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMiniCard("رصيد الخزينة", "${treasuryBalance.roundToInt()} ج.م", Modifier.weight(1f))
            KpiMiniCard("بانتظار المزامنة", "$pendingSyncCount سجل", Modifier.weight(1f))
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("هدف المبيعات اليومي: ${dailyGoal.roundToInt()} ج.م", fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(10.dp))
                Text("المتحقق: ${(progress * 100).roundToInt()}% · نواقص المخزون: $lowStockCount · العملاء والموردون: ${parties.size}")
                Slider(
                    value = dailyGoal,
                    onValueChange = { dailyGoal = it },
                    valueRange = 5000f..50000f
                )
            }
        }

        Text("الوصول السريع لجميع الشاشات (مطابقة لسطح المكتب)", fontWeight = FontWeight.Bold)

        val quickLinks = listOf(
            "pos" to "نقطة البيع + GPS",
            "invoices" to "الفواتير والمرتجع",
            "customers" to "العملاء والموردون + خريطة",
            "products" to "المنتجات والجرد والتبريد",
            "finance" to "الخزينة والشيكات والحسابات",
            "operations" to "التحميل والحجز والانكماش",
            "reports" to "التقارير والأمان والـ PIN",
            "master" to "إعدادات IP جهاز الماستر"
        )

        quickLinks.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (route, label) ->
                    ElevatedCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateRoute(route) }
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}