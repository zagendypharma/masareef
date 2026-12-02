package com.abdalrhman.masareef;

import java.util.Locale;
import java.util.Map;

/** Maps a merchant name to a category, first from what the user taught the app, then
 *  from a keyword table of shops and services common in Egypt. */
public final class Categorizer {
    private Categorizer() {}

    /** Well-known Egyptian shops and chains, Arabic and Latin spellings as aliases.
     *  A brand word beats every general rule, so "BIM10PRIMERA" is a supermarket and
     *  never a subscription, and the same shop is found in an Arabic or English message. */
    private static final String[][] BRANDS = {
        {Cat.GROCERIES,
            "bim|بيم|كازيون|kazyon|kazyoun|كارفور|carrefour|مترو ماركت|metro market"
            + "|سبينس|spinneys|سيكو|seco|سعودي|seoudi|اولاد رجب|awlad ragab|فتح الله|fathalla"
            + "|عطا الله|خير زمان|جملة|ابو عوف|abu auf|جورميه|gourmet|هايبر وان|hyperone"
            + "|بنده|بندة|الاهالي|الاهلى ماركت|الفا ماركت|بست ماركت|سلتك|الاسره|الطازج"
            + "|خضروات|سوق الخضار"},
        {Cat.PHARMACY,
            "العزبي|ezaby|الطرشوبي|tarshoubi|tarshouby|رشدي|roshdy|19011|سيف|seif"
            + "|المختار|mokhtary|خطاب|khattab|النهدي|nahdi|ابن سينا|ibnsina|بيت الدواء"
            + "|الشماع|صيدليات مصر|دواء"},
        {Cat.RESTAURANTS,
            "kfc|كنتاكي|ماكدونالد|mcdonald|هارديز|hardee|بيتزا هت|pizza hut|دومينوز|domino"
            + "|كوك دور|cook door|بافلو|buffalo|بوفلو|مؤمن|momen|ابو طارق|كشري|koshary"
            + "|جاد|gad|صبحي|sobhy|بسطاوي|فلفله|فلفلة|ابو شقره|abou shakra|الشبراوي"
            + "|ابو حنفي|طلبات|talabat|بريدفاست|breadfast|هند|العمده|بابا عبده|اوبر ايتس"
            + "|uber eats|الطيب|شاورما|مشويات"},
        {Cat.CAFES,
            "سيلانترو|cilantro|ستاربكس|starbucks|كوستا|costa|دانكن|dunkin|بيانوس|beanos"
            + "|لافازا|lavazza|سيلان|كافيه|كوفي شوب"},
        {Cat.FUEL,
            "موبيل|mobil|توتال|total|وطنيه|wataniya|تشيل اوت|chillout|توكيل|tawakol"
            + "|مصر للبترول|ادنوك|adnoc|امارات مصر|emarat|تعاون|co op|كوبترا"},
        {Cat.TRANSPORT,
            "اوبر|uber|كريم|careem|سويفل|swvl|ان درايف|indrive|ديدي|didi|بولت|bolt"
            + "|مترو الانفاق"},
        {Cat.TRANSFERS,
            "فودافون كاش|vodafone cash|اتصالات كاش|etisalat cash|وي كاش|we pay|انستاباي|instapay"
            + "|فوري|fawry|ميزه|meeza|تيلدا|telda|فاليو|valu|امان|aman|كونتاكت|contact"
            + "|بايموب|paymob|سيمبل|sympl|سهوله|souhoola"},
        {Cat.TELECOM,
            "فودافون|vodafone|اورنج|orange|اتصالات|etisalat|e&|تي اي داتا|te data|وي|we egypt"},
        {Cat.CLOTHING,
            "زارا|zara|اتش اند ام|h&m|ديكاتلون|decathlon|اديداس|adidas|نايك|nike|شي ان|shein"
            + "|يونيكلو|uniqlo|ديفاكتو|defacto|قطونيل|cottonil|موباكو|mobaco|رافين|ravin"
            + "|تاون تيم|town team|ساكور|sacoor|كونكريت|concrete"},
        {Cat.HOME,
            "ايكيا|ikea|بي تك|b tech|btech|راي|raya|الكتروستار|electrostar|سامسونج|samsung"
            + "|شارب|sharp|هوم سنتر|home centre|home center|2b|امازون|amazon|نون|noon"
            + "|جوميا|jumia|سوق.كوم|souq"},
        {Cat.ENTERTAINMENT,
            "فوكس|vox|سينما|cinema|بلايستيشن|playstation|كيدزانيا|kidzania"},
        {Cat.SUBSCRIPTIONS,
            "نتفليكس|netflix|سبوتيفاي|spotify|شاهد|shahid|انغامي|anghami|osn|chatgpt"
            + "|canva|adobe|dropbox|github|notion"},
        {Cat.EDUCATION,
            "كورسيرا|coursera|يوديمي|udemy"},
        {Cat.HEALTH,
            "57357|كليوباترا|cleopatra|اندلسيه|andalusia"},
        // ---- Saudi shops and chains
        {Cat.GROCERIES,
            "بنده|panda|العثيم|othaim|التميمي|tamimi|المراعي|almarai|سار|sary|الدانوب"
            + "|danube|لولو|lulu|كارفور|carrefour|هايبر بنده|hyper panda|بين داود|bin dawood"},
        {Cat.RESTAURANTS,
            "هرفي|herfy|البيك|al baik|albaik|كودو|kudu|الطازج|altazaj|بيت الشاورما"
            + "|شاورما|مطعم|restaurant|ماكدونالدز|mcdonald|كنتاكي|kfc|بيتزا|pizza"},
        {Cat.CAFES,
            "د كيف|dr cafe|dr. cafe|بارنز|barns|كافيه|كوفي|ستاربكس|starbucks|دانكن|dunkin"},
        {Cat.FUEL,
            "ارامكو|aramco|ساسكو|sasco|الدريس|aldrees|نفط|بترول|محطه|station|بنزين"},
        {Cat.TELECOM,
            "stc|موبايلي|mobily|زين|zain|سلام|salam|انترنت|internet"},
        {Cat.TRANSFERS,
            "stc pay|stcpay|urpay|ur pay|mobily pay|محفظه|halala|enjaz|تحويل"},
        {Cat.CLOTHING,
            "جرير|jarir|اكسترا|extra|سوق|noon|نون|امازون|amazon|اتش اند ام|h&m|زارا|zara"},
        {Cat.HOME,
            "ايكيا|ikea|ساكو|saco|جرير|jarir|اكسترا|extra|الكترو|electro|المنيع|al manea"}
    };

    private static final String[][] RULES = {
        {Cat.GROCERIES,
            "carrefour|كارفور|كارت فور|metro market|مترو ماركت|spinneys|سبينس|seco|سيكو"
            + "|bim|بي ام|كازيون|kazyon|kazyoun|اولاد رجب|سعودي|هايبر وان|hyper one|hyperone"
            + "|فتح الله|عطا الله|عطالله|خير زمان|الفتح|العربيه|جملة|ابو عوف|abu auf|gourmet|جورميه"
            + "|دكان|سوبر ماركت|سوبرماركت|سوبرماركيت|هايبر|هايبرماركت|market|ماركت|بقاله|خضار"
            + "|فاكهه|جزار|لحوم|supermarket|grocery|mini market|ميني ماركت|الاسره|الطازج|سوق"
            + "|fresh food|city market|family market|othaimart|el fawal|الفوال|مخبز|حلواني"
            + "|تموين|سلع غذائيه|مواد غذائيه|عطاره|اسماك|سمك|جمبري|فراخ|طيور|البان|جبن|معلبات"
            + "|بسكوت|شيبسي|مياه معدنيه|بيض|رز|زيت طعام|سكر|مواد تموينيه|منظفات|ادوات نظافه"
            + "|بنده|بندة|المتحدون|الاهالي|الاهلى ماركت|سلة|سلتك|نون ماركت|fresh market"
            + "|فريش ماركت|الفا ماركت|الفاماركت|alpha market|best market|بست ماركت|ابو ذكرى"},
        {Cat.PHARMACY,
            "pharmacy|pharmacies|صيدليه|صيدليات|el ezaby|ezaby|عزبي|seif pharmacy|صيدليات سيف"
            + "|seif pharm|roshdy|رشدي|19011|el mokhtary|المختار|khattab|خطاب|الطرشوبي|tarshoubi"
            + "|tarshouby|صيدليات مصر|مصر للادويه|pharma|فارماسي|دواء|دوا|ادويه|مستلزمات طبيه"
            + "|مستلزمات طبيه|نهدي|nahdi|العربي للادويه|صيدلي|دليفري ادويه|ibnsina|ابن سينا"
            + "|بيت الدواء|صيدليه 19011|الشماع|فارماسي|الوفاء|الامل|الشروق للادويه|سالم|care pharmacy"},
        {Cat.RESTAURANTS,
            "kfc|كنتاكي|mcdonald|ماكدونالد|hardee|هارديز|pizza|بيتزا|domino|دومينوز"
            + "|cook door|كوك دور|burger|برجر|buffalo|بافلو|بوفلو|mo men|مؤمن|momen|talabat|طلبات"
            + "|elmenus|otlob|اطلب|breadfast|بريدفاست|abou tarek|ابو طارق|koshary|كشري|gad|جاد"
            + "|zoba|زوبا|tbs|chili|taco|باستا|kazoku|sultan|سلطان|abou el sid|sobhy|صبحي"
            + "|restaurant|مطعم|grill|مشويات|feteer|فطير|shawarma|شاورما|chicken|فراخ"
            + "|فول وطعميه|طعميه|فلافل|ساندوتش|سندوتش|sandwich|تيك اواي|takeaway|دليفري|دليفرى"
            + "|بسطاوي|bastawisy|الدهان|felfela|فلفله|abou shakra|ابو شقره|nagib mahfouz"
            + "|كبابجي|مشوي|اسماك|سمك|بوفيه|سوري|شيش طاووق|بيتزا هت|pizza hut|بابا جونز"
            + "|papa john|تاكو بل|فرايد تشيكن|وجبات|وجبه|اكل|fast food|meal|food court|كافيتيريا"
            + "|كبد|كبده|حواوشي|مكرونه|شبراوي|ابو حنفي|هند|الطيب|العمده|بابا عبده|شعراوي"
            + "|الرومي|بروست|broast|دجاج|مطاعم|مطعم|البرنس|الشامي|شامي|لبناني|خليجي|سناك|snack"},
        {Cat.CAFES,
            "cafe|كافيه|كافي|coffee|قهوه|مقهي|espresso|starbucks|ستاربكس|costa|كوستا|dunkin|دانكن"
            + "|tim horton|cilantro|سيلانترو|شيلانترو|beanos|بيانوس|شاي|حلويات|patisserie"
            + "|dessert|تسالي|juice|عصير|lavazza|لافازا|لاڤازا|بيت القهوه|كوفي|كوفي شوب|coffee shop"
            + "|شوكولاته|bakery|مخبز وحلويات|gelato|ايس كريم|ice cream|جاتو|تورت|كيك|بسكوت"
            + "|كافيهات|مقهى|سيلان|بيت الكيك|دانكن دونتس|كريب|crepe|وافل|waffle"},
        {Cat.FUEL,
            "mobil|موبيل|total|توتال|wataniya|وطنيه|chillout|تشيل اوت|tawakol|توكيل"
            + "|petrotrade|مصر للبترول|gas|بنزين|fuel|محطه|محطه بنزين|taqa|طاقه|adnoc|ادنوك"
            + "|circle k|امارات مصر|emarat|نفط|بترول|تعاون|co op|misr petroleum|غاز السيارات|وقود"
            + "|كاوتش|اطارات|زيت سيارات|غسيل سيارات|مغسله|خدمه سريعه|car wash|محطة وقود"},
        {Cat.TRANSPORT,
            "uber|اوبر|careem|كريم|swvl|سويفل|didi|ديدي|indrive|halalt|taxi|تاكسي|parking"
            + "|انتظار|مترو الانفاق|railway|سكه حديد|قطار|تذكره|ميكروباص|اتوبيس|bus|mwasalat"
            + "|نقل|بولت|bolt|توك توك|سرفيس|مواصلات|مخالفه|مخالفات|مرور|تراخيص|toll|كوبري"
            + "|اوبر ايتس|uber eats|نقل عام|مواصله|بترولين|صيانه سيارات|ميكانيكي|كهرباء سيارات"
            + "|قطع غيار|spare parts|رخصه|تجديد رخصه|فحص سيارات|نقل ملكيه"},
        {Cat.TRANSFERS,
            "instapay|انستاباي|insta pay|تحويل|transfer|paymob|فوري|fawry|meeza|ميزه|telda"
            + "|تيلدا|valu|value|western union|حواله|من حسابك|الى حساب|محفظه|wallet"
            + "|فودافون كاش|اتصالات كاش|etisalat cash|aman|امان|contact|كونتاكت|سداد|اقساط|قسط"
            + "|installment|تقسيط|دفع الكتروني|شيك|cheque|ايداع|cash in|cash out|دفع فاتوره"
            + "|محفظه الكترونيه|تسويه|تحويل بنكي|حواله بنكيه|paypal|wise|remittance"},
        {Cat.TELECOM,
            "vodafone|فودافون|orange|اورنج|etisalat|اتصالات|te data|te_data|noor|نور|adsl"
            + "|internet|انترنت|data bundle|باقه|موبايل|landline|تليفون|telecom|we egypt"
            + "|weinternet|we telecom|تي اي داتا|فايبر|راوتر|router|شحن رصيد|كروت شحن"
            + "|خط ارضي|باقه نت|اشتراك انترنت|وي|we|داتا|شحن خط|فليكس|flex"},
        {Cat.UTILITIES,
            "electricity|كهربا|شركه الكهرباء|eetc|egas|غاز|water|مياه|فاتوره|bill|utility"
            + "|خدمات|مياه الشرب|صرف صحي|الصرف|تدفئه|عداد|كهرباء المنزل|قراءه عداد|مياه الشرب"
            + "|شركه المياه|شركه الغاز|مخالفات كهرباء|تسويه مياه"},
        {Cat.RENT,
            "rent|ايجار|شقه|عقار|مالك العقار|ايجار الشقه|ايجار منزل|ايجار محل|سكن|سكن طلبه"
            + "|مدينه جامعيه|ايجار سياره|car rental|hire"},
        {Cat.HEALTH,
            "hospital|مستشفي|clinic|عياده|عيادات|lab|معمل|معامل|مختبر|doctor|دكتور|طبيب"
            + "|dental|اسنان|57357|cleopatra|كليوباترا|andalusia|اندلسيه|scan|اشعه"
            + "|pharmacare|medical|صحه|تامين صحي|نظارات|بصريات|optics|جيم|gym|fitness|نادي رياضي"
            + "|تحاليل|تحليل|علاج طبيعي|physio|حلاق|كوافير|صالون|باربر|barber|spa|مساج|massage"
            + "|عطور|برفانات|مكياج|تجميل|beauty|مستشفيات|مركز طبي|عياده اسنان|اسعاف|تمريض"
            + "|علاج|دكتوره|اطفال|نساء وتوليد|باطنه|اسنان|تقويم اسنان|زراعه اسنان"},
        {Cat.EDUCATION,
            "school|مدرسه|university|جامعه|course|كورس|coursera|udemy|تعليم|nursery|حضانه"
            + "|books|كتب|مذكرات|lesson|درس|اكاديميه|academy|معهد|تدريب|training|stationery"
            + "|مكتبه|ادوات مدرسيه|مصاريف دراسيه|كليه|مدرسه خاصه|دروس خصوصيه|سنتر|center"
            + "|لغات|انجليزي|تطوير|workshop|ورشه تعليميه|كورسات|شهاده|امتحان|مصاريف جامعيه"},
        {Cat.CLOTHING,
            "h&m|zara|زارا|decathlon|ديكاتلون|adidas|nike|shein|شي ان|uniqlo|defacto"
            + "|lc waikiki|sacoor|concrete|ملابس|clothes|fashion|shoes|احذيه|town team|timberland"
            + "|قطونيل|cottonil|موباكو|mobaco|رافين|ravin|ديفاكتو|تيشيرت|بنطلون|جزمه|شنطه"
            + "|حقائب|bags|sportswear|بيجاما|عبايه|حجاب|اكسسوار|محل ملابس|بوتيك|boutique|جينز"
            + "|جاكيت|قميص|فستان|طرحه|احزمه|ساعات|watch|نظاره شمسيه|sunglasses|شنط|توكه"},
        {Cat.ENTERTAINMENT,
            "cinema|سينما|vox|فوكس|cineplex|playstation|بلايستيشن|steam games|gaming|game"
            + "|ترفيه|imax|bowling|kidzania|متحف|museum|concert|حفله|ملاهي|مدينه الملاهي|العاب"
            + "|stadium|استاد|ماتش|بلاي ستيشن|بولينج|بلايستيشن ستور|بلاي ستيشن|ترفيهي|نادي سينما"
            + "|سينما مصر|مسرح|theater|حفلات|مهرجان|العاب فيديو|games|psn|اكسبوكس|xbox"},
        {Cat.SUBSCRIPTIONS,
            "netflix|نتفليكس|spotify|سبوتيفاي|youtube|google one|icloud|apple|anghami|انغامي"
            + "|shahid|شاهد|tod tv|osn|prime|chatgpt|openai|subscription|اشتراك|canva|adobe"
            + "|microsoft 365|office 365|notion|github|dropbox|vpn|hosting|استضافه|سيرفر"
            + "|استضافة|دومين|domain|اشتراك شهري|سنوي|تطبيق|app store|google play|play store"
            + "|اشتراكات|باقة ترفيه|disney|amazon prime|hbo|max|crunchyroll|تليجرام بريميوم"
            + "|telegram|vercel|cloudflare|namecheap|godaddy"},
        {Cat.HOME,
            "ikea|ايكيا|home centre|home center|b tech|بي تك|toshiba|clean|تنظيف|ادوات منزليه"
            + "|furniture|اثاث|سباك|كهربائي|نجار|راي|raya|الكتروستار|electrostar|شارب|sharp"
            + "|سامسونج|samsung|اجهزه منزليه|مطبخ|ادوات مطبخ|مفروشات|سجاد|ستائر|لمبات|ديكور"
            + "|صيانه|اصلاح|حداد|الوميتال|زجاج|محل ادوات|مستلزمات منزليه|اجهزه كهربائيه|تلفزيون"
            + "|غساله|ثلاجه|بوتاجاز|تكييف|مروحه|سخان|ميكروويف|خلاط|ادوات كهربائيه|خرده"
            + "|هدايا|gift|هديه|لعب اطفال|toys|مستلزمات اطفال|بيبي|baby|نباتات|زهور|flowers"},
        {Cat.CHARITY,
            "sadaka|صدقه|resala|رساله|maan|معا|donation|تبرع|charity|misr el kheir|مصر الخير"
            + "|orphan|ايتام|زكاه|zakat|وقف|جمعيه خيريه|اغاثه|كفاله|صدقات|مسجد|جامع|كنيسه"
            + "|church|mosque|جمعيه|خيريه|هلال احمر|red crescent"}
    };

    public static String normalize(String s) {
        if (s == null) return "";
        String t = s.toUpperCase(Locale.US);
        t = t.replaceAll("[\u064B-\u0652\u0670\u06D6-\u06ED]", "");
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا');
        t = t.replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي');
        StringBuilder b = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (Character.isLetterOrDigit(c)) b.append(c);
            else b.append(' ');
        }
        return b.toString().replaceAll("\\s{2,}", " ").trim();
    }

    public static String categorize(String merchant, Map<String, String> learned) {
        String n = normalize(merchant);
        if (n.isEmpty()) return Cat.UNCATEGORIZED;
        if (learned != null) {
            String hit = learned.get(n);
            if (hit != null && !hit.isEmpty()) return hit;
        }
        // ترتيب الأولوية: اللي علّمه المستخدم، ثم القاموس، ثم القواعد العامة بالنقاط.
        String brand = brandHit(n);
        if (brand != null) return brand;
        String[] toks = n.split(" ");
        String best = Cat.UNCATEGORIZED;
        int bestScore = 0;
        for (String[] rule : RULES) {
            int score = score(rule[1], n, toks);
            if (score > bestScore) {
                bestScore = score;
                best = rule[0];
            }
        }
        return best;
    }

    // قاموس العلامات التجارية بيكسب على القواعد العامة دايمًا (مثلاً BIM سوبر ماركت
    // حتى لو الكلمة شبه حاجة تانية). الكلمة القصيرة (أقل من 5 حروف) لازم تظهر ككلمة
    // كاملة، والأطول بتتدوّر عليها كجزء من النص.
    /** The first known brand in the text, or null. */
    static String brandHit(String n) {
        if (n.isEmpty()) return null;
        for (String[] b : BRANDS) {
            for (String k : b[1].split("\\|")) {
                String kn = normalize(k);
                if (kn.isEmpty()) continue;
                if (kn.length() >= 5 ? n.contains(kn) : wordHit(n, kn)) return b[0];
            }
        }
        return null;
    }

    // الرقم بعد الكلمة بيعتبر نهاية لها: BIM10PRIMERA تتعرف على BIM.
    /** A short brand must stand as its own word, so "سيف" is not found inside "سيفتي". */
    static boolean wordHit(String n, String kn) {
        int i = n.indexOf(kn);
        while (i >= 0) {
            boolean left = i == 0 || !Character.isLetter(n.charAt(i - 1));
            int end = i + kn.length();
            boolean right = end >= n.length() || !Character.isLetter(n.charAt(end));
            if (left && right) return true;
            // a digit right after the brand still ends it: BIM10PRIMERA
            if (left && end < n.length() && Character.isDigit(n.charAt(end))) return true;
            i = n.indexOf(kn, i + 1);
        }
        return false;
    }

    /** How strongly a keyword list fits the merchant: whole phrase beats a word, a word
     *  beats a near miss. The strongest rule wins, so a weak fuzzy hit never overrides
     *  an exact shop name. */
    private static int score(String keys, String n, String[] toks) {
        int best = 0;
        for (String k : keys.split("\\|")) {
            String kn = normalize(k);
            if (kn.isEmpty()) continue;
            int sc = 0;
            if (kn.indexOf(' ') >= 0) {
                if (n.contains(kn)) sc = 130 + kn.length();
            } else if (kn.length() < 3) {
                for (String t : toks) if (t.equals(kn)) { sc = 100; break; }
            } else if (n.contains(kn)) {
                sc = 100 + kn.length();
            } else if (kn.length() >= 6) {
                for (String t : toks) {
                    if (near(t, kn)) { sc = 45 + kn.length(); break; }
                }
            }
            if (sc > best) best = sc;
        }
        return best;
    }

    /** True for a misspelling or a short form of a long keyword: one letter off, or one
     *  is a prefix of the other (CARREFOURS / CARREFOUR, SUPERMA / SUPERMARKET). */
    private static boolean near(String t, String k) {
        if (t.length() < 4) return false;
        if (Math.abs(t.length() - k.length()) > 1) {
            return t.startsWith(k) || k.startsWith(t);
        }
        if (t.startsWith(k) || k.startsWith(t)) return true;
        return oneOff(t, k);
    }

    private static boolean oneOff(String a, String b) {
        int la = a.length(), lb = b.length();
        if (la == lb) {
            int d = 0;
            for (int i = 0; i < la; i++) {
                if (a.charAt(i) != b.charAt(i)) {
                    d++;
                    if (d > 1) return false;
                }
            }
            return d <= 1;
        }
        String s1 = la < lb ? a : b;
        String s2 = la < lb ? b : a;
        int i = 0, j = 0, d = 0;
        while (i < s1.length() && j < s2.length()) {
            if (s1.charAt(i) == s2.charAt(j)) { i++; j++; }
            else {
                d++;
                if (d > 1) return false;
                j++;
            }
        }
        return true;
    }
}
