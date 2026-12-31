package com.saleserp.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saleserp.android.data.prefs.MasterIpSettingsStore
import com.saleserp.android.data.prefs.MasterSyncSettings
import com.saleserp.android.sync.LanSyncWorker
import com.saleserp.android.sync.MasterSyncApi
import kotlinx.coroutines.launch

@Composable
fun MasterIpSettingsScreen(
    pendingCount: Int,
    settingsStore: MasterIpSettingsStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by settingsStore.settingsFlow.collectAsState(initial = MasterSyncSettings())

    var masterIp by remember(saved) { mutableStateOf(saved.masterIp) }
    var masterPort by remember(saved) { mutableStateOf(saved.masterPort) }
    var databaseName by remember(saved) { mutableStateOf(saved.databaseName) }
    var deviceName by remember(saved) { mutableStateOf(saved.deviceName) }
    var autoSync by remember(saved) { mutableStateOf(saved.autoSyncOnLan) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "إعدادات IP جهاز الماستر (الشبكة المحلية)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "سجّل عنوان الـ IP المحلي لجهاز الماستر ليتم تصدير البيانات الجديدة إليه فور الاتصال بنفس شبكة الواي فاي.",
            style = MaterialTheme.typography.bodySmall
        )

        OutlinedTextField(
            value = masterIp,
            onValueChange = { masterIp = it },
            label = { Text("عنوان IP جهاز الماستر (مثال: 192.168.1.100)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = masterPort,
                onValueChange = { masterPort = it },
                label = { Text("المنفذ (Port)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = databaseName,
                onValueChange = { databaseName = it },
                label = { Text("اسم القاعدة الرئيسية") },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
        }

        OutlinedTextField(
            value = deviceName,
            onValueChange = { deviceName = it },
            label = { Text("اسم هاتف المندوب") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("مزامنة تلقائية عند الاتصال بشبكة الماستر")
            Switch(checked = autoSync, onCheckedChange = { autoSync = it })
        }

        Button(
            onClick = {
                scope.launch {
                    val next = MasterSyncSettings(
                        masterIp = masterIp,
                        masterPort = masterPort,
                        databaseName = databaseName,
                        deviceName = deviceName,
                        autoSyncOnLan = autoSync
                    )
                    settingsStore.save(next)
                    statusText = "تم حفظ إعدادات الماستر بنجاح."
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("حفظ إعدادات IP الماستر")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        testing = true
                        val ping = MasterSyncApi().pingMaster(
                            MasterSyncSettings(masterIp = masterIp, masterPort = masterPort, databaseName = databaseName)
                        )
                        statusText = ping.message
                        testing = false
                    }
                },
                enabled = !testing,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(if (testing) "جارٍ الاختبار..." else "اختبار الاتصال")
            }

            Button(
                onClick = {
                    LanSyncWorker.triggerImmediate(context)
                    statusText = "بدأ تصدير $pendingCount سجل إلى جهاز الماستر..."
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("تصدير الآن ($pendingCount)")
            }
        }

        if (statusText != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = statusText!!,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}