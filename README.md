<!-- TANA-LAB-BRAND-V2-START -->
<p align="center">
  <img src="https://raw.githubusercontent.com/tareknahas85-star/tareknahas85-star/main/assets/banners/jeebty.png" alt="Jeebty — TaNa Lab" width="100%">
</p>

<p align="center">
  <a href="https://github.com/tareknahas85-star"><img src="https://img.shields.io/badge/TaNa_Lab-Open_Source-0B192C?style=for-the-badge&logo=github&logoColor=00B4D8" alt="TaNa Lab"></a>
  <a href="https://www.youtube.com/playlist?list=PLJmf7gtkFeW8"><img src="https://img.shields.io/badge/YouTube-Playlist-F15A24?style=for-the-badge&logo=youtube&logoColor=white" alt="YouTube Playlist"></a>
  <a href="https://github.com/tareknahas85-star/jeebty/releases/latest"><img src="https://img.shields.io/badge/Download-Latest_Release-00B4D8?style=for-the-badge&logo=github&logoColor=white" alt="Latest Release"></a>
</p>
<!-- TANA-LAB-BRAND-V2-END -->

# Jeebty (جيبتي)

**An Android expense tracker for people who live between the Syrian pound and the dollar: envelopes, real-rate exchange, live rates.**
**تطبيق أندرويد لمصاريفك بالليرة والدولار: ظروف، تصريف بسعرك الفعلي، وسعر صرف حي.**

![Jeebty poster](docs/Jeebty-poster.png)

**[⬇️ Download latest APK](https://github.com/tareknahas85-star/jeebty/releases/latest)** &nbsp;|&nbsp; **[⬇️ حمّل آخر نسخة APK](https://github.com/tareknahas85-star/jeebty/releases/latest)**

[English](#in-english) &nbsp;·&nbsp; [بالعربي](#بالعربي)

> **Keys:** sync uses a free Supabase project (the public key is already inside the app, sign-in is optional). To build the app yourself, add your own Gemini key, see [How to build it](#how-to-build-it).
> **المفاتيح:** المزامنة بتستعمل مشروع Supabase مجاني (المفتاح العام موجود بالتطبيق، وتسجيل الدخول اختياري). إذا بدك تبني التطبيق بنفسك، ضيف مفتاح Gemini الخاص فيك، شوف [كيف بتبنيه](#كيف-بتبنيه).

## Download · التحميل

| 📱 App · التطبيق | 🔄 Updates · التحديثات |
|---|---|
| [⬇️ Jeebty APK · ملف التطبيق](https://github.com/tareknahas85-star/jeebty/releases/latest) | From inside the app: Settings, then Updates · من جوا التطبيق: الإعدادات، بعدين التحديث |

The app is a debug build for trying out. Each release page shows the file's SHA-256.
التطبيق نسخة تجريبية (debug) للتجربة. بصفحة كل إصدار بتلاقي الـ SHA-256 تبع الملف.

---

## In English

Jeebty is an Android app that keeps your money in envelopes, in Syrian pounds and in dollars. You add your income, split it between envelopes (food, transport, rent and so on), and the app shows what is left in each one. It is in Arabic and English, and works without an account and without internet.

### What it does

- Envelopes with a monthly budget, one line per currency. Envelopes with the same name are shown in one row. Long-press an envelope to delete it
- Currency exchange at your real rate: say how many dollars you exchanged and how many pounds you got, and the app remembers your rate
- Live dollar rate from SYPNow, with sp-today as a backup. The app shows which source it used and when it was updated, and you can type your own rate
- Add an expense by photo: the camera reads the receipt and lists the items (uses a Gemini key, with a daily limit per phone)
- Add an expense by voice, for example "paid 100 pounds for bread"
- Reports for one month, 3 months, 6 months, a year, everything, or dates you pick
- Debt book, fixed monthly expenses, income sources
- Optional account (email and password) to sync between your phones, and a shared envelope for your family with an invite code
- Export and import everything as Excel
- Arabic or English, right to left or left to right
- Update from inside the app (Settings, Updates): it checks the Releases page, downloads the new APK and starts the install

### What you need

- Android 7 or newer
- Permissions: microphone (voice), camera (receipts), notifications, and internet. The app asks for each one only when you use it.

### How to build it

1. Copy `AiConfig.kt.example` to `AiConfig.kt`, and `FxConfig.kt.example` to `FxConfig.kt`, in `app/src/main/java/com/jeebty/app/data/`, and put your own keys (a Gemini key from Google AI Studio, sp-today is optional). These two files are in `.gitignore` on purpose.
2. Build:

```bash
gradle assembleDebug
```

The app file comes out at `app/build/outputs/apk/debug/app-debug.apk`. You need JDK 17 and the Android SDK. You can also let GitHub Actions check that it builds (`.github/workflows/build.yml`).

### How it works

The app is written in Kotlin with Jetpack Compose. Your data is stored on the phone in a Room database. If you sign in, a small sync copies your records to Supabase (last change wins), and the shared envelope uses its own tables with row-level security. Exchange rates come from public APIs. The English screens are made by replacing the Arabic text when it is drawn (`Tr.kt` and `TrDict.kt`), so any word that is not in the dictionary stays in Arabic.

More details are in [docs/FEATURES.md](docs/FEATURES.md) and [docs/SPEC.md](docs/SPEC.md).

---

## بالعربي

جيبتي تطبيق أندرويد بيحطلك مصرياتك بظروف، بالليرة السورية وبالدولار. بتضيف دخلك، وبتوزعو عالظروف (أكل، مواصلات، إيجار وغيرها)، والتطبيق بيقلك قديش باقي بكل ظرف. بالعربي والإنكليزي، وبيشتغل بلا حساب وبلا نت.

### شو بيعمل

- ظروف بميزانية شهرية، وسطر لكل عملة. الظروف اللي بنفس الاسم بتطلع بصف واحد. دوس مطوّل عالظرف لتحذفو
- تصريف عملة بسعرك الفعلي: قلو كم دولار صرّفت وكم ليرة استلمت، والتطبيق بيحفظ سعرك
- سعر الدولار الحي من SYPNow، وsp-today احتياطي. التطبيق بيقلك أي مصدر استعمل ومتى انحدّث، وبتقدر تكتب سعرك أنت
- ضيف مصروف بصورة: الكاميرا بتقرا الفاتورة وبتطلعلك الأصناف (بيستعمل مفتاح Gemini، وفي حد يومي لكل جهاز)
- ضيف مصروف بصوتك، مثلًا «دفعت 100 ليرة سعر خبز»
- تقارير لشهر، أو 3 شهور، أو 6، أو سنة، أو كل شي، أو تواريخ بتختارها
- دفتر ديون، ومصاريف ثابتة كل شهر، ومصادر دخل
- حساب اختياري (إيميل وكلمة سر) لتتزامن بيناتك بين تلفوناتك، وظرف مشترك للعيلة برمز دعوة
- تصدير واستيراد كل شي بملف Excel
- عربي أو إنكليزي، من اليمين لليسار أو بالعكس
- تحديث من جوا التطبيق (الإعدادات، بعدين التحديث): بيفحص صفحة الإصدارات، وبينزّل الـ APK الجديد وبيبلّش التثبيت

### شو بتحتاج

- أندرويد 7 أو أحدث
- الصلاحيات: الميكروفون (للصوت)، والكاميرا (للفواتير)، والإشعارات، والإنترنت. التطبيق بيطلب كل وحدة بس لما تستعملها.

### كيف بتبنيه

1. انسخ `AiConfig.kt.example` لـ `AiConfig.kt`، و`FxConfig.kt.example` لـ `FxConfig.kt`، بمجلد `app/src/main/java/com/jeebty/app/data/`، وحط مفاتيحك (مفتاح Gemini من Google AI Studio، وsp-today اختياري). هالملفين بـ `.gitignore` عن قصد.
2. ابنيه:

```bash
gradle assembleDebug
```

ملف التطبيق بيطلع بـ `app/build/outputs/apk/debug/app-debug.apk`. بتحتاج JDK 17 و Android SDK. وبتقدر تخلّي GitHub Actions يتأكد إنو البناء ماشي (`.github/workflows/build.yml`).

### كيف بيشتغل

التطبيق مكتوب بـ Kotlin مع Jetpack Compose. بياناتك بتنحفظ عالتلفون بقاعدة Room. إذا سجّلت دخول، مزامنة صغيرة بتنسخ سجلاتك لـ Supabase (آخر تعديل بيغلب)، والظرف المشترك إلو جداول خاصة فيو مع حماية عالصفوف. أسعار الصرف بتجي من واجهات عامة. الشاشات الإنكليزية بتنعمل بتبديل النص العربي وقت الرسم (`Tr.kt` و`TrDict.kt`)، فأي كلمة مو موجودة بالقاموس بتضل بالعربي.

تفاصيل أكتر بـ [docs/FEATURES.md](docs/FEATURES.md) و[docs/SPEC.md](docs/SPEC.md).

## Credits · الشكر

Made by Tarek Nahas and AI. · من شغل طارق نحاس والذكاء الاصطناعي.

## Contribute · ساهم معنا

Want to help? Read [CONTRIBUTING.md](CONTRIBUTING.md). Issues labelled [`good first issue`](../../labels/good%20first%20issue) are an easy start, and questions or ideas are welcome in [Discussions](../../discussions).

بدك تساعد؟ اقرا [CONTRIBUTING.md](CONTRIBUTING.md). المهام اللي عليها [`good first issue`](../../labels/good%20first%20issue) بداية سهلة، وأي سؤال أو فكرة احكيها بـ [Discussions](../../discussions).
