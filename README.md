# جيبتي · Jeebty

تطبيق أندرويد لتتبّع المصاريف بالليرة السورية والدولار: ظروف (ميزانيات)، تصريف عملة بسعرك الفعلي، سعر صرف حي من SYPNow (واحتياطي sp-today)، قراءة الفواتير بالكاميرا، إدخال صوتي، تقارير بفترات مرنة، ومزامنة اختيارية مع ظرف مشترك للعيلة. بدون إعلانات.

Android expense tracker for Syrian pound & USD users: envelopes, real-rate currency exchange, live FX rates, receipt scanning, voice entry, flexible reports and optional sync with a shared family envelope. Arabic + English UI. No ads.

## التثبيت / Install
نزّل آخر APK من [Releases](../../releases/latest) وثبّته. التحديثات لاحقاً من داخل التطبيق: الإعدادات ← التحديث.

## البناء / Build
1. انسخ AiConfig.kt.example إلى AiConfig.kt وFxConfig.kt.example إلى FxConfig.kt (بنفس المجلد pp/src/main/java/com/jeebty/app/data/) وحط مفاتيحك (Gemini من Google AI Studio، وsp-today اختياري).
2. JDK 17 + Android SDK، ثم gradle assembleDebug.

المزامنة بتستعمل Supabase (جدول records + جداول الظرف المشترك مع RLS). المفتاح المضمّن مفتاح عام (publishable).

## الرخصة / License
MIT © Tarek Nahas