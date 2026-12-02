# المساهمة / Contributing

## العربية

أهلًا بيك! التطبيق اتبنى لاستخدام شخصي واتفتح مصدرو عشان أي حد يستفيد أو يطوّر. دي القواعد اللي بنمشي عليها.

### قبل ما تبدأ

- افتح Issue الأول واعرض الفكرة، خصوصًا لو هتغيّر منطق التحليل أو التصنيف.
- المشروع مصمم يفضل بسيط: **ممنوع إضافة مكتبات خارجية أو Gradle**. كل حاجة جافا صافية + أندرويد SDK.

### البيئة

1. نزّل JDK 17 و Android SDK (platform 34 + build-tools 34.0.0).
2. عدّل المتغيرات في أول `build.sh` (`JAVA_HOME`, `ANDROID_SDK`) حسب جهازك.
3. ابنِ: `./build.sh` — الناتج `masareef.apk`.
   - لو عندك keystore خاص بيك: `KEYSTORE=/path/to.jks KS_PASS=secret ./build.sh`
   - من غيره، السكربت بيعمل مفتاح مؤقت للتجربة (متستخدمش المفتاح ده للنشر).

### الاختبارات

- الاختبارات كلها جافا صافية من غير جهاز: منطق التحليل والتصنيف والتكرار في `test/TestMain.java`.
- شغّلها بالطريقة اللي في ملف الاختبار (javac للكلاسات النقية + تشغيل TestMain بترميز UTF-8).
- أي تغيير في `SmsParser` أو `Categorizer` أو `Recurring` **لازم** ييجي معاه اختبارات جديدة.

### قواعد مهمة جدًا (متتكسرش)

1. **الإعلانات ممنوعة من الحساب**: أي نمط جديد للعروض لازم يدخل قوائم الاستبعاد في `SmsParser` مع اختبار.
2. **قاموس البراندات له أولوية** على أي قاعدة عامة.
3. **الخصوصية أولًا**: ممنوع أي كود يبعت رسايل أو مبالغ أو أرقام لأي سيرفر. `WebLookup` اختياري وواضح ويمكن إيقافه.
4. **ممنوع تسريب بيانات**: متضيفش رسايل حقيقية فيها أرقام تليفونات أو حسابات للاختبارات — استخدم أرقام وهمية.
5. **الواجهة عربي RTL** باللهجة المصرية، أزرار كبيرة وواضحة.
6. أي تعديل في قاعدة البيانات يزوّد `V` في `Db.java` ويضيف ترقية (migration) من غير فقدان بيانات.

### أسلوب الكود

- جافا بسيطة، أسماء إنجليزية قصيرة، تعليقات عربية في الأماكن غير الواضحة (أنماط التحليل، قواعد التصنيف، حدود التكرار).
- التزم بأسلوب الملفات الموجودة.

### Pull Requests

- PR واحد = تغيير واحد مفهوم.
- وضّح في الوصف: المشكلة، الحل، وإن الاختبارات خضرا.

---

## English

Welcome! The app was built for personal use and open-sourced so anyone can benefit or improve it.

- Open an issue first before changing parsing or categorization logic.
- No external libraries and no Gradle, by design: pure Java + Android SDK, built with `build.sh`.
- Tests are pure Java (`test/TestMain.java`); any change to `SmsParser`, `Categorizer`, or `Recurring` must come with new tests.
- Hard rules: ads never count, the brand dictionary wins over generic rules, privacy first (no data ever leaves the device; `WebLookup` is optional and can be disabled), never commit real SMS samples with phone/account numbers, the UI stays Arabic RTL in Egyptian dialect with big clear buttons, and any schema change bumps `V` in `Db.java` with a lossless migration.
- One PR = one understandable change, with green tests.
