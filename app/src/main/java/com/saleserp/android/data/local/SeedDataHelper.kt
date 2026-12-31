package com.saleserp.android.data.local

import com.google.gson.Gson
import kotlinx.coroutines.flow.first

object SeedDataHelper {
    suspend fun ensureSeeded(db: AppDatabase) {
        if (db.itemDao().count() > 0) return

        val now = java.time.Instant.now().toString()
        val today = java.time.LocalDate.now().toString()
        val gson = Gson()

        val initialItems = listOf(
            LocalItemEntity(
                sku = "CH-WHT-01",
                itemName = "جبنة دمياطي إسطنبولي جردل 10 كجم",
                unit = "جردل",
                salePrice = 850.0,
                halfWholesalePrice = 815.0,
                wholesalePrice = 780.0,
                supplierPrice = 690.0,
                stock = 42.0,
                minStock = 10.0,
                cheeseColor = "بيضاء",
                cheeseTexture = "ماسكة نفسها",
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            ),
            LocalItemEntity(
                sku = "CH-YEL-02",
                itemName = "جبنة رومي قديمة بطارخ قرص 12 كجم",
                unit = "قرص",
                salePrice = 2640.0,
                halfWholesalePrice = 2520.0,
                wholesalePrice = 2400.0,
                supplierPrice = 2120.0,
                stock = 18.0,
                minStock = 5.0,
                cheeseColor = "صفراء",
                cheeseTexture = "ماسكة نفسها",
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            ),
            LocalItemEntity(
                sku = "CH-WHT-03",
                itemName = "جبنة فيتا كريمي صفيحة 16 كجم",
                unit = "صفيحة",
                salePrice = 1120.0,
                halfWholesalePrice = 1070.0,
                wholesalePrice = 1010.0,
                supplierPrice = 890.0,
                stock = 35.0,
                minStock = 8.0,
                cheeseColor = "بيضاء",
                cheeseTexture = "طرية",
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            ),
            LocalItemEntity(
                sku = "CH-YEL-04",
                itemName = "جبنة شيدر مستورد قالب 5 كجم",
                unit = "قالب",
                salePrice = 1480.0,
                halfWholesalePrice = 1420.0,
                wholesalePrice = 1360.0,
                supplierPrice = 1190.0,
                stock = 9.0,
                minStock = 10.0,
                cheeseColor = "صفراء",
                cheeseTexture = "ماسكة نفسها",
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            )
        )
        initialItems.forEach { db.itemDao().insert(it) }

        val initialParties = listOf(
            LocalPartyEntity(
                remoteCode = "CUST-101",
                partyType = "customer",
                name = "سوبر ماركت النور للتجارة",
                phone = "01012345678",
                city = "القاهرة",
                address = "14 شارع عباس العقاد، مدينة نصر، القاهرة",
                lat = 30.0561,
                lng = 31.3301,
                balance = 3250.0,
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            ),
            LocalPartyEntity(
                remoteCode = "CUST-102",
                partyType = "customer",
                name = "هايبر الدلتا للمواد الغذائية",
                phone = "01223456789",
                city = "المنصورة",
                address = "شارع الجمهورية، أمام جامعة المنصورة",
                lat = 31.0409,
                lng = 31.3785,
                balance = 1450.0,
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            ),
            LocalPartyEntity(
                remoteCode = "SUP-201",
                partyType = "supplier",
                name = "مصنع ألبان الدلتا الحديث",
                phone = "01098765432",
                city = "دمياط",
                address = "المنطقة الصناعية، دمياط الجديدة",
                lat = 31.4347,
                lng = 31.6736,
                balance = 6800.0,
                syncStatus = SyncState.SYNCED,
                updatedAtUtc = now
            )
        )
        initialParties.forEach { db.partyDao().insert(it) }

        if (db.invoiceDao().observeAll().first().isEmpty()) {
            val invItemsJson = gson.toJson(
                listOf(
                    mapOf(
                        "productId" to 1,
                        "productName" to "جبنة دمياطي إسطنبولي جردل 10 كجم",
                        "sku" to "CH-WHT-01",
                        "quantity" to 3.0,
                        "unitPrice" to 850.0,
                        "total" to 2550.0
                    )
                )
            )
            db.invoiceDao().insert(
                LocalInvoiceEntity(
                    invoiceNumber = "INV-1001",
                    invoiceDate = today,
                    invoiceType = "sale",
                    customerName = "سوبر ماركت النور للتجارة",
                    itemsJson = invItemsJson,
                    totalAmount = 2550.0,
                    paidAmount = 2550.0,
                    paymentMethod = "نقدي",
                    cheeseColor = "بيضاء",
                    salesRepName = "أحمد مندوب",
                    status = "مدفوعة",
                    deliveryAddress = "14 شارع عباس العقاد، مدينة نصر",
                    deliveryLat = 30.0561,
                    deliveryLng = 31.3301,
                    syncStatus = SyncState.SYNCED,
                    createdAtUtc = now
                )
            )
        }

        db.treasuryDao().insert(
            LocalTreasuryEntryEntity(
                entryType = "treasury_in",
                title = "رصيد افتتاحي لخزينة الهاتف والمندوب",
                partyName = "الخزينة الرئيسية",
                amount = 15000.0,
                paymentMethod = "نقدي",
                entryDate = today,
                createdAtUtc = now
            )
        )

        db.operationTaskDao().insert(
            LocalOperationTaskEntity(
                taskKind = "cold_chain",
                title = "ثلاجة سيارة التوزيع #1 — درجة حرارة 4.2°C",
                details = "فحص دوري لمبرد السيارة قبل التحرك",
                amountOrQty = 4.2,
                status = "ممتاز",
                dueDate = today,
                createdAtUtc = now
            )
        )
    }
}