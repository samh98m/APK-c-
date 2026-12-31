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
fun AccountsFinanceScreen(db: AppDatabase, isOwner: Boolean) {
    val scope = rememberCoroutineScope()
    val entries by db.treasuryDao().observeAll().collectAsState(initial = emptyList())
    val parties by db.partyDao().observeAll().collectAsState(initial = emptyList())

    var subTab by remember { mutableIntStateOf(0) }
    var entryType by remember { mutableStateOf("expense") }
    var title by remember { mutableStateOf("") }
    var partyName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("مركز الحسابات والمالية والخزينة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الخزينة والمصروفات", "الشيكات والتحصيلات", "دليل الحسابات", "أعمار الديون").forEachIndexed { idx, label ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
            }
        }

        if (subTab == 0 || subTab == 1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (subTab == 0) "حركة خزينة / مصروف جديد" else "تسجيل شيك / تحصيل / سداد مورد", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val options = buildList {
                            add("treasury_in" to "توريد خزينة")
                            add("expense" to "مصروف")
                            add("collection" to "تحصيل عميل")
                            add("supplier_payment" to "سداد مورد")
                            add("check" to "شيك")
                            if (isOwner) add("owner_expense" to "مصروف مالك سري")
                        }
                        options.take(3).forEach { (k, lbl) ->
                            FilterChip(selected = entryType == k, onClick = { entryType = k }, label = { Text(lbl) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val options2 = buildList {
                            add("supplier_payment" to "سداد مورد")
                            add("check" to "شيك")
                            if (isOwner) add("owner_expense" to "مصروف مالك سري")
                        }
                        options2.forEach { (k, lbl) ->
                            FilterChip(selected = entryType == k, onClick = { entryType = k }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("البيان / رقم الشيك") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = partyName, onValueChange = { partyName = it }, label = { Text("الجهة") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val amt = amount.toDoubleOrNull() ?: return@Button
                            if (title.isBlank()) return@Button
                            scope.launch {
                                db.treasuryDao().insert(
                                    LocalTreasuryEntryEntity(
                                        entryType = entryType,
                                        title = title.trim(),
                                        partyName = partyName.ifBlank { "الخزينة" },
                                        amount = amt,
                                        entryDate = java.time.LocalDate.now().toString(),
                                        createdAtUtc = java.time.Instant.now().toString()
                                    )
                                )
                                title = ""; partyName = ""; amount = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ الحركة المالية محلياً") }
                }
            }

            entries.filter { isOwner || it.entryType != "owner_expense" }.forEach { e ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${e.title} — ${e.amount} ج.م", fontWeight = FontWeight.Bold)
                        Text("${e.entryType} · ${e.partyName} · ${e.entryDate}")
                    }
                }
            }
        } else if (subTab == 2) {
            val coa = listOf(
                "1101 - الخزينة الرئيسية والنقدية",
                "1102 - حساب البنك والشيكات تحت التحصيل",
                "1201 - ذمم العملاء والمدينين",
                "1301 - مخزون الأجبان ومنتجات الألبان",
                "2101 - ذمم الموردين والدائنين",
                "4101 - إيرادات المبيعات",
                "5101 - المصروفات التشغيلية والنقل"
            )
            coa.forEach { acc ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(acc, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Medium)
                }
            }
        } else {
            parties.forEach { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${p.name} (${if (p.partyType == "customer") "عميل" else "مورد"})", fontWeight = FontWeight.Bold)
                        Text("الرصيد المستحق: ${p.balance} ج.م · التصنيف الزمني: 0-30 يوم")
                    }
                }
            }
        }
    }
}