# نسخة الأندرويد — منظومة المبيعات (Offline Room SQLite + LAN Sync)

## أولاً: أسهل طريقتين لاستخراج ملف APK أو تثبيت التطبيق على هاتفك

### الطريقة 1 (سحابياً بدون تثبيت Android Studio): بناء ملف APK عبر GitHub Actions
يحتوي هذا المشروع على ملف `.github/workflows/build-apk.yml` الجاهز لبناء ملف `app-debug.apk` تلقائياً مجاناً:
1. أنشئ مستودعاً (Repository) على حسابك في GitHub وارفع إليه جميع ملفات هذا المجلد.
2. افتح تبويب **Actions** داخل المستودع واضغط **Build Android APK -> Run workflow**.
3. بعد ~3 دقائق ستجد ملف **SalesERP-Android-APK** جاهزاً للتحميل في قسم Artifacts؛ فك الضغط وثبّت `app-debug.apk` مباشرة على هاتفك الأندرويد.

### الطريقة 2 (محلياً على الكمبيوتر): Android Studio أو سكربت build-apk.bat
1. افتح المجلد في **Android Studio** (JDK 17 / Android SDK 34).
2. انتظر انتهاء Gradle Sync ثم من القائمة العلوية اختر:
   **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
3. أو شغّل ملف `build-apk.bat` على Windows وسيتم إخراج الملف في:
   `app/build/outputs/apk/debug/app-debug.apk`.

---

## كيف يعمل التطبيق على الهاتف؟
1. **قاعدة بيانات محلية مستقلة (Room SQLite):**
   يحفظ التطبيق العملاء والأصناف والفواتير محلياً على الهاتف (`sales_android_local.db`) بدون الحاجة للإنترنت أثناء جولات البيع.
2. **طابور المزامنة الذكي (Sync Outbox):**
   أي فاتورة أو عميل جديد يُسجل بحالة `PENDING`.
3. **شاشة إعدادات IP جهاز الماستر (`MasterIpSettingsScreen.kt`):**
   تتيح تحديد عنوان IP جهاز الكمبيوتر الرئيسي (مثلاً `192.168.1.100`) والمنفذ (`5050`)، واختبار الوصول إليه عبر الواي فاي.
4. **التصدير التلقائي للقاعدة الرئيسية (`cheese_db`):**
   بمجرد اتصال الهاتف بنفس شبكة الواي فاي المتصل عليها جهاز الماستر (الذي يشغّل برنامج WPF و `MasterLanSyncServer.cs`)، يقوم `LanSyncWorker` بإرسال البيانات الجديدة وحفظها في قاعدة PostgreSQL الرئيسية.

## إعداد كمبيوتر الماستر (Windows)
1. شغّل برنامج WPF ثم نفّذ `ipconfig` لمعرفة الـ IP المحلي للماستر.
2. من داخل تطبيق الأندرويد افتح تبويب **إعدادات الماستر** وأدخل IP جهاز الماستر واضغط **اختبار الاتصال**.
3. افتح المنفذ `5050` في جدار حماية Windows بالأمر:
   ```cmd
   netsh advfirewall firewall add rule name="SalesERP Master Sync" dir=in action=allow protocol=TCP localport=5050
   ```
