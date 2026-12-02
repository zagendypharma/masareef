# مصاريفي | Masareef

<div dir="rtl">

## بالعربي

**مصاريفي** تطبيق أندرويد مجاني بيقرأ رسائل البنوك والمحافظ الإلكترونية على موبايلك، ويحوّلها لمصاريف ودخل مصنّفة، ويعرضلك لوحة بيانات كاملة وملخصات تقدر تبعتها على واتساب. كل حاجة بتحصل على الموبايل نفسه.

### الخصوصية (مهم)
- **كل البيانات بتفضل على الجهاز.** مفيش سيرفر، مفيش حساب، مفيش تحليلات.
- التطبيق مابيبعتش رسائلك ولا مبالغك لأي مكان.
- الشيء الوحيد اللي بيطلع على الإنترنت هو **البحث الاختياري عن اسم المحل** (بيبعت اسم المحل بس، مش الرسالة ولا المبلغ ولا الرقم، لخدمة OpenStreetMap Nominatim المجانية). تقدر توقفه بالكامل، وهو مفعّل افتراضيًا (بموافقة صاحب التطبيق) وبيتوقف بالكامل من الإعدادات.
- الصلاحيات المطلوبة: **قراءة الرسائل (READ_SMS)** و**استقبال الرسائل (RECEIVE_SMS)** عشان الحركات الجديدة تتسجل لوحدها، وإشعارات (POST_NOTIFICATIONS) للتذكير، وتشغيل عند الإقلاع (RECEIVE_BOOT_COMPLETED) لإعادة جدولة التذكير، وإنترنت (INTERNET) للبحث الاختياري فقط. التطبيق **لا يرسل رسائل** ولا يقرأ جهات الاتصال.

### إيه اللي بيعمله
- **قراءة رسائل البنوك والمحافظ:** بيقرأ آخر 12 شهر ويلتقط الرسائل الجديدة أول بأول.
- **تصنيف تلقائي:** سوبر ماركت، مطاعم، كافيهات، صيدلية، بنزين، مواصلات، موبايل وإنترنت، فواتير، إيجار، صحة، تعليم، ملابس، ترفيه، البيت، اشتراكات، تحويلات، صدقة، سحب كاش، أخرى. وتقدر تضيف فئات بنفسك.
- **لوحة البيانات (الداشبورد):** إجمالي المصروف والدخل والفاضل، توزيع الفئات، البنوك والمحافظ، أعلى التجار، المصاريف المتكررة، الميزانية، شهر بشهر.
- **كل رقم بيفتح اللي وراه:** أي كارت أو رقم أو شريط بيفتح قائمة الحركات اللي وراه، وكل حركة تتعدّل (الفئة، اسم المحل، المبلغ، التاريخ، ملاحظة) أو تتستبعد.
- **زرارين الدخل والمصروفات** في الرئيسية بيبدّلوا العرض في نفس الشاشة، وزرار الداشبورد الكامل بيفتح الصفحة الكاملة.
- **ملخصات يومية وأسبوعية وشهرية** بتتبعت نص على واتساب، وبتنتهي بسطر التوقيع.
- **تذكيرات** بالسحب الكاش اللي لسه ماتصنّفش.

### إزاي بيقرأ الرسائل
1. **فلتر المرسل:** بيقبل بس المرسلين اللي مفعّلين في قائمة المصادر (`Sources.java`). أي رسالة من مرسل تاني بتتجاهل خالص، فالإعلانات مابتدخلش.
2. **فلتر الإعلانات:** أي رسالة فيها عرض أو نسبة خصم أو رابط من غير عبارة إتمام عملية بتترفض.
3. **المحلل (`SmsParser`):** بيطلع المبلغ، اتجاه الحركة (خصم/إيداع)، آخر 4 أرقام الكارت، الرصيد بعد الحركة، اسم المحل، وتاريخ الحركة. بيدعم صيغ إنجليزي وعربي، منها صيغة QNB اللي فيها اسم المحل بعد `@` وبينتهي عند الفاصلة.
4. **تفادي التكرار:** كل رسالة ليها بصمة (hash) فمابتتسجلش مرتين.

### البنوك والمحافظ المدعومة
**مصر (مفعّلة افتراضيًا):** QNB، بنك القاهرة، بنك مصر، HDB، تيلدا، فوري، فودافون كاش، اتصالات كاش، أمان، فاليو، كونتاكت.
**مصر (موجودة وتتفعّل من الإعدادات):** CIB، البنك الأهلي NBE، AAIB، بنك الإسكندرية، ADIB، FAB، بنك فيصل، البركة، KFH، EG Bank، SAIB، Attijariwafa، Crédit Agricole، HSBC، أورنج كاش، WE Pay، إنستاباي، Paymob، ميزة، كاشات، Sympl، سهولة، فرصة، سروة، خزنة، تسهيل.
**السعودية:** الراجحي، الأهلي السعودي SNB، بنك الرياض، ساب، السعودي الفرنسي، SAIB، الإنماء، البلاد، ANB، السعودي الأول SAB، STC Pay، urpay، Mobily Pay.
القائمة قابلة للتعديل في `Sources.java`.

### قاموس المحلات
قاموس مدمج (`BRANDS` في `Categorizer.java`) بيربط أسماء محلات معروفة بفئتها (مثلاً BIM وكازيون وكارفور = سوبر ماركت، العزبي والطرشوبي = صيدلية). القاموس **بيكسب على أي قاعدة عامة**، وبيدوّر على اسم المحل في الرسالة كلها مش في خانة الاسم بس. الأسماء القصيرة (4 حروف أو أقل) بتتطابق ككلمة كاملة بس، والأطول بتتطابق كجزء من النص. اختيارك اليدوي لفئة محل بيتحفظ كقاعدة وبيتقدّم على القاموس.

### سحب الكاش
أي حركة نصها فيها ATM أو cash withdrawal أو cash advance أو CASH WDL أو سحب نقدي أو ماكينة صراف أو صراف آلي بتتصنّف **"سحب كاش"** في فئة مستقلة. من الإعدادات تقدر تختار:
- **افصل السحب (الافتراضي):** السحب بيتعرض لوحده ومش بيتحسب في إجمالي المصروف، عشان مايتحسبش مرتين لما تصرف الكاش.
- **احسبه مصروف:** السحب بيتحسب مصروف عادي.
التطبيق بيسألك "السحب ده صرفته في إيه؟"، ولما تختار فئة المبلغ بيتحسب مرة واحدة فيها.

### المصاريف المتكررة
بتتكتشف تلقائيًا من التاريخ: نفس التاجر على الأقل مرتين، والمبلغ ثابت (فرق لا يزيد عن 2%) أو متقارب (فرق لا يزيد عن 25% وعلى الأقل 3 مرات)، والفاصل بين المرات حوالي شهر (25 إلى 35 يوم) أو أسبوع (6 إلى 8 أيام). بتتسمّى تلقائيًا (إيجار، قسط، اشتراك) وبتتذكّر.

### اختيار البلد
من الإعدادات: مصر أو السعودية. الاختيار بيغيّر قائمة البنوك والمحافظ وقاموس المحلات والعملة (جنيه أو ريال).

### التوقيع
كل شاشة بتنتهي بسطر توقيع، وكل ملخص مشترك بيختم بسطر شكر. ثابتهم في `Ui.java` و`SummaryText.java`.

### البناء
المشروع بيتبني من غير Gradle بسكريبت `build.sh`: `aapt2` ثم `javac` ثم `d8` ثم `zipalign` ثم `apksigner`.
المتطلبات: JDK 17، وAndroid SDK (المنصة 34 وأدوات البناء 34.0.0). ظبّط `JAVA_HOME` و`ANDROID_SDK`.
```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK=/path/to/android-sdk
# مفتاح التوقيع بتاعك أنت (مش جوه المشروع):
export KEYSTORE=/path/to/your.jks
export KS_PASS=your-password
./build.sh
```
السكريبت بيطلّع `build/masareef.apk`. لو ماحطّيتش `KEYSTORE`، بيعمل مفتاح تجريبي مؤقت برقم سري عشوائي في مجلد البناء (للتجربة فقط).

### تثبيت الـAPK
1. انسخ الـAPK للموبايل.
2. فعّل "التثبيت من مصادر غير معروفة" للتطبيق اللي هتفتح منه الملف.
3. افتح الملف وثبّته، وامنح صلاحية الرسائل.
تحديث نسخة قديمة بيحتاج نفس مفتاح التوقيع، فلو بنيت بمفتاحك أنت لازم تفك النسخة القديمة الأول.

### الاختبارات
```bash
javac -encoding UTF-8 -d /tmp/t src/com/abdalrhman/masareef/{Money,Cat,Txn,SmsParser,SenderFilter,Sources,Categorizer,ArDate,SummaryText,Recurring,Calc,Accounts}.java test/TestMain.java
java -Dfile.encoding=UTF-8 -cp /tmp/t TestMain
```
الرسائل في الاختبارات أمثلة مصطنعة بأرقام وهمية.

### المزيد
[الهيكل](docs/ARCHITECTURE.md) | [المساهمة](docs/CONTRIBUTING.md) | [سجل التغييرات](docs/CHANGELOG.md) | الترخيص: MIT

</div>

---

## English

**Masareef** ("my expenses") is a free Android app that reads your bank and e-wallet SMS messages, turns them into categorised spending and income, and shows a full dashboard plus daily, weekly and monthly summaries you can share on WhatsApp. The UI is Arabic (right to left, Egyptian dialect).

### Privacy
- **Everything stays on the device.** No server, no account, no analytics.
- Your messages and amounts are never sent anywhere.
- The only network use is the **optional merchant-name lookup**. It sends only the shop name (not the message, amount or number) to the free OpenStreetMap Nominatim service. It can be turned off and is on by default (the owner approved it); it can be switched off completely in Settings.
- Permissions: `READ_SMS` and `RECEIVE_SMS` (read existing and new bank messages), `POST_NOTIFICATIONS` (reminders), `RECEIVE_BOOT_COMPLETED` (reschedule reminders), `INTERNET` (optional lookup only). The app never sends SMS and does not read contacts.

### Features
- **SMS import:** the last 12 months, then new messages as they arrive.
- **Automatic categories:** groceries, restaurants, cafes, pharmacy, fuel, transport, telecom, utilities, rent, health, education, clothing, entertainment, home, subscriptions, transfers, charity, cash withdrawal, other. You can add your own.
- **Dashboard:** spent, income, net, category split, banks and wallets, top merchants, recurring payments, budgets, month by month.
- **Every number opens its data:** each card, number and bar opens the movements behind it. Each movement is editable (category, merchant name, amount, date, note) or can be excluded.
- **Income and Expenses buttons** on the home screen swap the cards in place. The full dashboard button opens the full page, whose three buttons (All / Income / Expenses) switch the view.
- **Summaries** (day, week, month) shared as text, ending with the signature line.
- **Reminders** for cash withdrawals you have not labelled yet.

### How SMS parsing works
1. **Sender filter:** only senders switched on in the source catalogue (`Sources.java`) count. Anything else is ignored, so ads never enter.
2. **Ad filter:** messages with offer wording, percentages or links and no completed-transaction phrase are rejected.
3. **Parser (`SmsParser`):** extracts amount, direction (debit or credit), card last four digits, balance after, merchant and transaction date. English and Arabic formats are supported, including QNB's `@MERCHANT,` format.
4. **De-duplication:** each message gets a hash, so it is stored once.

### Supported banks and wallets
**Egypt (on by default):** QNB, Banque du Caire, Banque Misr, HDB, Telda, Fawry, Vodafone Cash, Etisalat Cash, Aman, valU, Contact.
**Egypt (available, enable in Settings):** CIB, NBE, AAIB, AlexBank, ADIB, FAB, Faisal, Al Baraka, KFH, EG Bank, SAIB, Attijariwafa, Crédit Agricole, HSBC, Orange Cash, WE Pay, InstaPay, Paymob, Meeza, Kashat, Sympl, Souhoola, Forsa, Sarwa, Khazna, Tasaheel.
**Saudi Arabia:** Al Rajhi, SNB, Riyad Bank, SABB, Banque Saudi Fransi, SAIB, Alinma, Albilad, ANB, SAB, STC Pay, urpay, Mobily Pay.
The list is editable in `Sources.java`.

### Merchant dictionary
A built-in dictionary (`BRANDS` in `Categorizer.java`) maps known shops to categories (for example BIM, Kazyon and Carrefour are groceries; El Ezaby and El Tarshoubi are pharmacies). The dictionary **beats every generic rule** and searches the whole message, not only the merchant field. Brands of 4 characters or fewer match as whole words only; longer ones match as substrings. A category you pick by hand is saved as a rule and wins over the dictionary.

### Cash withdrawals
A movement whose text mentions ATM, cash withdrawal, cash advance, CASH WDL, or the Arabic equivalents goes to its own **"سحب كاش"** category. A Settings switch chooses:
- **Separate (default):** withdrawals are shown on their own line and not counted in total spending, so spending is not counted twice when you spend the cash.
- **Count as spending:** withdrawals count like any other expense.
The app asks what each withdrawal was spent on; once you pick a category the amount is counted once, there.

### Recurring payment detection
Detected from history: the same merchant at least twice, with a fixed amount (spread up to 2%) or a close amount (spread up to 25% and at least 3 times), spaced about a month (25 to 35 days) or a week (6 to 8 days). Items are labelled automatically (rent, instalment, subscription).

### Country selector
Settings: Egypt or Saudi Arabia. It drives the bank list, the merchant dictionary and the currency (EGP or SAR).

### Signature footer
Every screen ends with a signature line and every shared summary ends with a thank-you line. See `Ui.java` and `SummaryText.java`.

### Build
No Gradle. `build.sh` runs `aapt2`, `javac`, `d8`, `zipalign`, `apksigner`.
Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).
```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK=/path/to/android-sdk
export KEYSTORE=/path/to/your.jks   # your own key, kept outside the repo
export KS_PASS=your-password
./build.sh
```
Output: `build/masareef.apk`. Without `KEYSTORE` the script makes a throwaway key with a random password in the build folder (testing only).

### Install the APK
1. Copy the APK to your phone.
2. Allow installing from unknown sources for the app you open it from.
3. Open and install it, then grant the SMS permission.
Updating an existing install needs the same signing key, so a build made with your own key requires uninstalling the older one first.

### Tests
```bash
javac -encoding UTF-8 -d /tmp/t src/com/abdalrhman/masareef/{Money,Cat,Txn,SmsParser,SenderFilter,Sources,Categorizer,ArDate,SummaryText,Recurring,Calc,Accounts}.java test/TestMain.java
java -Dfile.encoding=UTF-8 -cp /tmp/t TestMain
```
Test messages are synthetic with fake numbers.

### More
[Architecture](docs/ARCHITECTURE.md) | [Contributing](docs/CONTRIBUTING.md) | [Changelog](docs/CHANGELOG.md) | License: MIT
