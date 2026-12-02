# معماريّة التطبيق / Architecture

## العربية

### نظرة عامة

«مصاريفي» تطبيق أندرويد كامل بالجافا، من غير أي مكتبات خارجية ولا Gradle. بيتبنى بسكربت `build.sh` واحد بيستخدم `javac` و`d8` و`aapt2` مباشرة. الفكرة كلها إن التطبيق يشتغل أوفلاين 100%: كل البيانات على الموبايل في SQLite، ومفيش أي حاجة بتتبعت لأي سيرفر، باستثناء ميزة اختيارية (ممكن تتقفل من الإعدادات) بتدور على اسم التاجر على الإنترنت عشان تظبط التصنيف.

### خط سير الرسالة (Pipeline)

```
SMS واصلة (BroadcastReceiver)  أو  استيراد يدوي من صندوق الرسايل
        │
        ▼
SmsReceiver / SmsImporter          ← استقبال أو قراءة دفعة واحدة
        │
        ▼
SenderFilter + Sources             ← هل المرسل متفعّل عند المستخدم؟
        │                          (قايمة البنوك والمحافظ في Sources.java)
        ▼
SmsParser                          ← استخراج: مبلغ، عملة، نوع (خصم/إيداع/تحويل)،
        │                            تاجر، رصيد، رقم بطاقة، تاريخ
        │                            + فلترة الإعلانات والعروض
        ▼
Categorizer                        ← تحديد الفئة:
        │                            1. قاعدة متعلّمة من المستخدم (جدول rule)
        │                            2. قاموس البراندات BRANDS (ليه أولوية)
        │                            3. قواعد عامة على الكلمات
        ▼
Db (SQLite, الإصدار 7)             ← تخزين العملية (مرة واحدة بـ hash)
        │
        ▼
Recurring                          ← اكتشاف الالتزامات المتكررة تلقائيًا
        │
        ▼
الشاشات (Screens/Ui + Activities)  ← الرئيسية، الداشبورد، التفاصيل، الإعدادات
```

### المكوّنات

| الملف | الدور |
|---|---|
| `SmsReceiver` | يستقبل رسايل SMS الجديدة في الخلفية |
| `SmsImporter` | استيراد مجمّع لرسايل قديمة من صندوق الرسايل |
| `Sources` | قايمة المصادر المعروفة (بنوك ومحافظ مصر والسعودية، 50 مصدر) مع حالة تشغيل/إيقاف افتراضية لكل واحد |
| `SenderFilter` | قرار واحد: هل الرسالة دي من مرسل متفعّل؟ |
| `SmsParser` | قلب التحليل. أنماط regex عربي/إنجليزي للمبالغ والعملات، كلمات الخصم/الإيداع/التحويل، كلمات العروض والإعلانات (PROMO/OFFER/CONDITIONAL)، استخراج اسم التاجر، وفحص منطقية الرصيد. `MIN_AMOUNT`/`MAX_AMOUNT` بيمنعوا أرقام مستحيلة (زي أرقام التليفونات) من إنها تتحسب فلوس |
| `Categorizer` | التصنيف: قواعد المستخدم المتعلّمة أولًا، بعدين قاموس البراندات، بعدين القواعد العامة |
| `Cat` | تعريف الفئات (اسم، أيقونة، لون) + منطق «سحب كاش» المنفصل |
| `Recurring` | اكتشاف الاشتراكات والالتزامات: نفس المبلغ (فرق ≤2%) مرتين كفاية، مبلغ متقارب (≤25%) لازم 3 مرات. الفاصل الشهري 25–35 يوم، الأسبوعي 6–8 أيام |
| `Db` | SQLite إصدار 7. الجداول: `txn` (العمليات)، `rule` (قواعد تعلّمها المستخدم)، `budget`، `sender`، `kv` (إعدادات)، `recurring`، `excluded` (رسايل مستبعدة بـ hash عشان متتكررش)، `source`، `category`، `webcat` (كاش نتايج البحث عن التجار) |
| `WebLookup` | بحث اختياري على الإنترنت عن اسم تاجر غير معروف عشان يقترح فئة. بيشتغل بس لما `web_lookup=1` في الإعدادات، ونتايجه بتتخزن محلي في `webcat` |
| `Accounts` | إدارة الحسابات/البطاقات المتعددة |
| `Money` / `ArDate` / `Calc` | تنسيق الفلوس، التواريخ بالعربي، وحسابات الملخصات |
| `Charts` / `Icons` / `Ui` | رسم بياني مرسوم بالكود (من غير مكتبات)، أيقونات الفئات، ومكوّنات الواجهة الزجاجية + التوقيع في آخر كل شاشة |
| `Screens` | بناء الشاشات المشتركة والإعدادات (البلد، تفعيل المصادر، سحب كاش، البحث الأونلاين) |
| `MainActivity` | الرئيسية: زرار الدخل وزرار المصروفات بيبدّلوا الملخص في مكانه، وزرار الداشبورد بيفتح الصفحة الكاملة |
| `DashActivity` | الداشبورد الكامل مع أزرار الكل/الدخل/المصروفات |
| `CategoryActivity` / `MonthActivity` / `DrillActivity` | تفصيلة فئة، ملخص شهر، وتعمّق في العمليات |
| `ReviewActivity` | قايمة مراجعة صغيرة للرسايل اللي محتاجة تأكيد |
| `ManualActivity` | إضافة عملية باليد |
| `SenderActivity` | إدارة المصادر المفعّلة |
| `BootReceiver` / `ReminderReceiver` | إعادة التشغيل والتذكيرات |

### قواعد ثابتة

- **مفيش إعلانات تتحسب أبدًا**: رسالة فيها كلمات عرض أو نسبة خصم أو لينك من غير عبارة عملية مكتملة → مستبعدة وتتسجّل في `excluded`.
- **قايمة المراجعة صغيرة**: أي رسالة مش متأكد منها تدخل قايمة مراجعة بدل ما تبوّظ الأرقام.
- **المصادر قابلة للتخصيص لكل شخص**: القايمة الافتراضية في `Sources.java`، والمستخدم يشغّل/يطفّي من الإعدادات.
- **التوقيع**: كل شاشة بتنتهي بـ `Ui.footer()`، وكل نص ملخص مُشارك بيخلص بجملة الشكر.

### البلد والعملة

الإعداد `country` في جدول `kv` (`eg` افتراضي، و`sa` للسعودية). بيحدد العملة (جنيه/ريال) وقايمة المصادر الافتراضية المفعّلة.

---

## English

### Overview

Masareef is a pure-Java Android app with no external libraries and no Gradle. A single `build.sh` compiles it with `javac`, `d8` and `aapt2` directly. It is fully offline: all data lives in an on-device SQLite database, and nothing is sent anywhere, except one optional feature (toggleable in Settings) that looks up unknown merchant names online to improve categorization.

### Message pipeline

Incoming SMS (`SmsReceiver`) or a manual bulk import (`SmsImporter`) → sender allow-list (`SenderFilter` + the `Sources` catalogue of 50 Egyptian and Saudi banks/wallets) → parsing (`SmsParser`: amount, currency, debit/credit/transfer, merchant, balance, date, plus ad/promo filtering) → categorization (`Categorizer`: learned user rules first, then the brand dictionary, then generic keyword rules) → storage (`Db`, SQLite v7) → recurring-expense detection (`Recurring`) → UI.

### Key rules

- Ads and promos are never counted; anything containing offer wording, a percentage, or a link without a completed-transaction phrase is excluded and hashed in the `excluded` table so it is never double-processed.
- Unsure messages go to a small review queue instead of polluting the totals.
- Learned user rules (`rule` table) always win; then the brand dictionary; then generic rules.
- The source catalogue is per-user configurable so the app can be reused by other people.
- Every screen ends with the `Ui.footer()` signature; every shared summary ends with the thank-you line.

See the Arabic section above for the full component table and module descriptions.
