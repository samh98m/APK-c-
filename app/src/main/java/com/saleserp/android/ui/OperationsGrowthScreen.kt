package com.saleserp.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saleserp.android.data.local.*
import kotlinx.coroutines.launch

@Composable
fun OperationsGrowthScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val tasks by db.operationTaskDao().observeAll().collectAsState(initial = emptyList())

    var subTab by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var qtyOrAmount by remember { mutableStateOf("") }
    var initialWeight by remember { mutableStateOf("100") }
    var finalWeight by remember { mutableStateOf("96.5") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("العمليات والتحميل والحجز والانكماش", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الحجز والتنبيهات", "كشف التحميل والتارجت", "حاسبة الانكماش").forEachIndexed { idx, label ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
            }
        }

        if (subTab == 2) {
            val w1 = initialWeight.toDoubleOrNull() ?: 0.0
            val w2 = finalWeight.toDoubleOrNull() ?: 0.0
            val loss = (w1 - w2).coerceAtLeast(0.0)
            val pct = if (w1 > 0) (loss / w1) * 100.0 else 0.0
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حاسبة انكماش وتخسيس الأجبان", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = initialWeight, onValueChange = { initialWeight = it }, label = { Text("الوزن قبل التخزين (كجم)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = finalWeight, onValueChange = { finalWeight = it }, label = { Text("الوزن الفعلي بعد التخزين (كجم)") }, modifier = Modifier.fillMaxWidth())
                    Text("فاقد الانكماش: ${String.format("%.2f", loss)} كجم (${String.format("%.2f", pct)}%)", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val kind = if (subTab == 0) "pre_order" else "loading_sheet"
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (subTab == 0) "حجز مسبق / تذكير تسليم عميل" else "بند كشف تحميل سيارة / تارجت") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = qtyOrAmount, onValueChange = { qtyOrAmount = it }, label = { Text("الكمية / القيمة") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (title.isBlank()) return@Button
                            scope.launch {
                                db.operationTaskDao().insert(
                                    LocalOperationTaskEntity(
                                        taskKind = kind,
                                        title = title.trim(),
                                        amountOrQty = qtyOrAmount.toDoubleOrNull() ?: 1.0,
                                        dueDate = java.time.LocalDate.now().toString(),
                                        createdAtUtc = java.time.Instant.now().toString()
                                    )
                                )
                                title = ""; qtyOrAmount = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ محلياً") }
                }
            }
            tasks.filter { it.taskKind == kind }.forEach { t ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(t.title, fontWeight = FontWeight.Bold)
                        Text("الكمية: ${t.amountOrQty} · الحالة: ${t.status} · ${t.dueDate}")
                    }
                }
            }
        }
    }
}