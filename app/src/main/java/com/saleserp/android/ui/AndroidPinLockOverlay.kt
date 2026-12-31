package com.saleserp.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AndroidPinLockOverlay(
    expectedPin: String = "1234",
    onUnlock: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("شاشة الكاشير مقفولة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("أدخل رمز PIN للفتح (الافتراضي: $expectedPin)")
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "• ".repeat(pin.length).ifBlank { "_ _ _ _" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(16.dp))
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("مسح", "0", "دخول")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    row.forEach { key ->
                        FilledTonalButton(
                            onClick = {
                                when (key) {
                                    "مسح" -> { pin = ""; error = null }
                                    "دخول" -> {
                                        if (pin == expectedPin) onUnlock() else { error = "رمز PIN غير صحيح"; pin = "" }
                                    }
                                    else -> if (pin.length < 6) { pin += key; error = null }
                                }
                            },
                            modifier = Modifier.size(width = 84.dp, height = 56.dp)
                        ) { Text(key, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}