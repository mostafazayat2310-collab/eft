# eF-Turbo — eFootball Performance Optimizer (Android / Kotlin)

تطبيق أندرويد مفتوح المصدر ومخصص للعبة **eFootball (`jp.konami.pesam`)**، مبني بلغة **Kotlin** وواجهة **Jetpack Compose** مع بناء تلقائي للـ `APK` عبر **GitHub Actions** من غير الحاجة لـ `Android Studio`.

## المميزات الرئيسية

- **دعم `Shizuku` بدون روت:** تنفيذ أوامر `ADB` مباشرة من الموبايل عبر `Wireless Debugging`.
- **أوضاع الأداء الرسمية للألعاب (`Game Mode API`):** تفعيل `cmd game mode performance jp.konami.pesam` وتعديل دقة الرندر (`downscale`) وتثبيت `60 FPS`.
- **تثبيت تردد الشاشة (`Refresh Rate`):** قفل `peak_refresh_rate` و`min_refresh_rate` على `60Hz` أو `120Hz` أثناء اللعب واستعادة الإعدادات الافتراضية بضغطة زر.
- **نافذة مراقبة عائمة (`Floating HUD`):** تعرض لايف فوق اللعبة معدل الإطارات (`FPS`)، حرارة البطارية مع تنبيه حراري، الرام المتاحة، وأعلى تردد للمعالج.
- **تنظيف وتهيئة الخلفية:** إغلاق التطبيقات الثقيلة في الخلفية عبر `am kill-all` وتقليل سرعة الأنيميشن وتفعيل `Do Not Disturb`.
- **فحص الشبكة (`Ping & Jitter`):** اختبار سريع للاستقرار قبل دخول المباريات الأونلاين.
- **سجل أوامر حي (`Live Terminal Log`):** يعرض كل أمر تم تنفيذه على النظام ونتيجته بشفافية كاملة.
- **وضع `Root` اختياري:** للتحكم في `CPU Governor` (`schedutil` / `performance`) لو الجهاز مروت مستقبلاً.

## طريقة بناء ملف `APK` على `GitHub`

1. أنشئ مستودع (`Repository`) جديد على `GitHub`.
2. ارفع محتويات هذا المجلد كاملة إلى فرع `main`.
3. ادخل على تبويب **Actions** وشاهد سير عمل **Build eF-Turbo APK**.
4. بعد انتهاء البناء (حوالي 3–5 دقائق)، نزّل ملف `eF-Turbo-debug-apk` من قسم **Artifacts**.

## طريقة التفعيل على الموبايل بدون روت

1. ثبّت تطبيق **Shizuku** من متجر Google Play أو GitHub.
2. فعّل **خيارات المطور (`Developer Options`)** ثم **تصحيح الأخطاء اللاسلكي (`Wireless Debugging`)**.
3. اربط **Shizuku** وشغّله.
4. افتح **eF-Turbo**، اضغط **منح صلاحية Shizuku**، ثم اختر البروفايل المناسب واضغط **تفعيل وتشغيل eFootball**.

## تنبيه تقني

لا يمكن لأي تطبيق بدون `Root` عمل `Overclock` للمعالج أو تعديل كيرنل الجهاز، لكن **eF-Turbo** يقدم التحسينات الحقيقية المتاحة في نظام `Android 14 / HyperOS` لتثبيت الـ `Frame Pacing` وتقليل الحرارة والـ `Thermal Throttling`.
