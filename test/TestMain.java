import com.abdalrhman.masareef.*;
import java.util.*;

public class TestMain {
    static int pass = 0, fail = 0;

    static void check(String name, boolean ok, String got) {
        if (ok) { pass++; System.out.println("PASS  " + name); }
        else { fail++; System.out.println("FAIL  " + name + "   got: " + got); }
    }

    static long ts = 1796148000000L;   // 1 Dec 2026, 20:00 EET

    public static void main(String[] a) {
        Map<String,String> learned = new HashMap<>();

        SmsParser.Parsed p = SmsParser.parse("CIB",
            "CIB: Purchase of EGP 250.00 on card ending 1234 at CARREFOUR MAADI on 01/12/2026 20:15. Avl Bal EGP 4,500.00", ts);
        check("cib purchase txn", p.isTxn, "" + p.isTxn);
        check("cib purchase amount 250.00", p.amount == 25000, "" + p.amount);
        check("cib purchase debit", p.debit, "" + p.debit);
        check("cib merchant", p.merchant.toUpperCase().contains("CARREFOUR"), p.merchant);
        check("cib card 1234", "1234".equals(p.card), p.card);
        check("cib balance 4500", p.balance == 450000, "" + p.balance);
        check("cib not cash", !p.cash, "" + p.cash);
        check("cib date dec 1", ArDate.dayMonth(p.ts).equals("1 ديسمبر"), ArDate.dayMonth(p.ts));
        check("cib category groceries", Categorizer.categorize(p.merchant, learned).equals(Cat.GROCERIES),
            Categorizer.categorize(p.merchant, learned));

        p = SmsParser.parse("CIB",
            "CIB: Cash Withdrawal of EGP 1,000.00 on card ending 1234 at ATM CAIRO FESTIVAL on 01/12/2026 21:40. Avl Bal EGP 3,500.00", ts);
        check("atm txn", p.isTxn, "" + p.isTxn);
        check("atm amount 1000", p.amount == 100000, "" + p.amount);
        check("atm cash flag", p.cash, "" + p.cash);
        check("atm debit", p.debit, "" + p.debit);

        p = SmsParser.parse("NBE",
            "NBE: Card No. XXXX1234 has been used for a purchase of EGP 350.00 at SPINNEYS on 2026-12-01 13:22", ts);
        check("nbe txn", p.isTxn, "" + p.isTxn);
        check("nbe amount 350", p.amount == 35000, "" + p.amount);
        check("nbe merchant spinneys", p.merchant.toUpperCase().contains("SPINNEYS"), p.merchant);
        check("nbe card", "1234".equals(p.card), p.card);

        p = SmsParser.parse("BanqueMisr",
            "تم خصم 250.00 جنيه من حسابك 1234 لدى كارفور. رصيدك 5000.00 جنيه", ts);
        check("bm txn", p.isTxn, "" + p.isTxn);
        check("bm amount", p.amount == 25000, "" + p.amount);
        check("bm debit", p.debit, "" + p.debit);
        check("bm merchant", p.merchant.contains("كارفور"), p.merchant);
        check("bm balance", p.balance == 500000, "" + p.balance);
        check("bm category groceries", Categorizer.categorize(p.merchant, learned).equals(Cat.GROCERIES),
            Categorizer.categorize(p.merchant, learned));

        p = SmsParser.parse("QNB",
            "QNB: EGP 200.00 debited from card ****5678 at TALABAT on 01/12/26. Balance EGP 3,200.00", ts);
        check("qnb amount 200", p.amount == 20000, "" + p.amount);
        check("qnb merchant talabat", p.merchant.toUpperCase().contains("TALABAT"), p.merchant);
        check("qnb category restaurants", Categorizer.categorize(p.merchant, learned).equals(Cat.RESTAURANTS),
            Categorizer.categorize(p.merchant, learned));
        check("qnb card 5678", "5678".equals(p.card), p.card);

        p = SmsParser.parse("InstaPay",
            "تم تحويل ٥٠٠ جنيه من ٠١٠١٥٢٥٤٦٤٧ إلى محفظتك. رصيدك ١٢٠٠ جنيه", ts);
        check("ar digits txn", p.isTxn, "" + p.isTxn);
        check("ar digits amount 500", p.amount == 50000, "" + p.amount);

        p = SmsParser.parse("CIB",
            "CIB: Your OTP for online purchase is 123456. Do not share it with anyone.", ts);
        check("otp ignored", !p.isTxn, "isTxn=" + p.isTxn);

        p = SmsParser.parse("CIB",
            "CIB: Enjoy 20% discount at CARREFOUR until 30/12/2026. Terms apply.", ts);
        check("promo ignored", !p.isTxn, "isTxn=" + p.isTxn);

        p = SmsParser.parse("NBE",
            "NBE: EGP 15,000.00 credited to your account 1234 salary November. Balance EGP 20,000.00", ts);
        check("salary credit", p.isTxn && !p.debit, "debit=" + p.debit + " amt=" + p.amount);
        check("salary amount", p.amount == 1500000, "" + p.amount);

        p = SmsParser.parse("123456",
            "تم سحب ٢٠٠٠ جنيه من ماكينة الصراف الآلي ببطاقة تنتهي بـ ٤٥٦٧، رصيدك ١٠٠٠ جنيه", ts);
        check("arabic atm cash", p.isTxn && p.cash, "cash=" + p.cash + " amt=" + p.amount);
        check("arabic atm amount", p.amount == 200000, "" + p.amount);
        check("arabic atm card", "4567".equals(p.card), p.card);

        p = SmsParser.parse("InstaPay",
            "InstaPay: تم استلام ٣٠٠ جنيه من أحمد في محفظتك. رصيدك ١٥٠٠", ts);
        check("instapay receive credit", p.isTxn && !p.debit, "debit=" + p.debit);

        p = SmsParser.parse("VodafoneCash",
            "Vodafone Cash: تم خصم 50 جنيه لشراء باقة. رصيدك 120", ts);
        check("wallet package", p.isTxn && p.debit && p.amount == 5000, "" + p.amount);

        p = SmsParser.parse("CIB",
            "CIB: Transfer of EGP 75.00 to 01000000000 on 01/12/2026. Avl Bal EGP 900.00", ts);
        check("phone not amount", p.amount == 7500, "" + p.amount);

        String[][] catTests = {
            {"SPINNEYS", Cat.GROCERIES}, {"صيدلية العزبي", Cat.PHARMACY},
            {"KFC CITY STARS", Cat.RESTAURANTS}, {"MOBIL STATION", Cat.FUEL},
            {"UBER TRIP", Cat.TRANSPORT}, {"VODAFONE EGYPT", Cat.TELECOM},
            {"NETFLIX.COM", Cat.SUBSCRIPTIONS}, {"ZARA CAIRO", Cat.CLOTHING},
            {"IKEA", Cat.HOME}, {"VOX CINEMAS", Cat.ENTERTAINMENT},
            {"مستشفى كليوباترا", Cat.HEALTH}, {"TALABAT", Cat.RESTAURANTS},
            {"SECO", Cat.GROCERIES}, {"CILANTRO", Cat.CAFES},
            {"XZQ UNKNOWN SHOP", Cat.UNCATEGORIZED}
        };
        for (String[] t : catTests) {
            String got = Categorizer.categorize(t[0], learned);
            check("cat " + t[0], got.equals(t[1]), got);
        }
        learned.put(Categorizer.normalize("XZQ UNKNOWN SHOP"), Cat.OTHER);
        check("learned rule", Categorizer.categorize("XZQ UNKNOWN SHOP", learned).equals(Cat.OTHER),
            Categorizer.categorize("XZQ UNKNOWN SHOP", learned));

        List<Txn> list = new ArrayList<>();
        list.add(mk(25000, true, "كارفور", Cat.GROCERIES, 0));
        list.add(mk(120000, true, "كارفور", Cat.GROCERIES, 0));
        list.add(mk(85000, true, "طلبات", Cat.RESTAURANTS, 0));
        list.add(mk(50000, true, "سحب ATM", Cat.CASH, 1));
        list.add(mk(1500000, false, "راتب", Cat.OTHER, 0));
        SummaryText.Stats st = SummaryText.compute(list, 7);
        check("stats spent", st.spent == 230000, "" + st.spent);
        check("stats income", st.income == 1500000, "" + st.income);
        check("stats untagged cash", st.untaggedCash == 50000, "" + st.untaggedCash);
        check("stats biggest", st.biggest == 120000, "" + st.biggest);
        check("stats bycat first groceries", st.byCat.keySet().iterator().next().equals(Cat.GROCERIES),
            st.byCat.toString());
        String text = SummaryText.build("الأسبوع", "29 نوفمبر - 5 ديسمبر", st, 5, 3);
        System.out.println("---- summary ----\n" + text + "\n-----------------");
        check("summary has total", text.contains("2,300"), text);

        check("money fmt", Money.fmt(123456).equals("1,234.56"), Money.fmt(123456));
        check("money fmt whole", Money.fmt(120000).equals("1,200"), Money.fmt(120000));
        check("money parse", Money.parse("1,234.56") == 123456, "" + Money.parse("1,234.56"));
        check("money parse int", Money.parse("75") == 7500, "" + Money.parse("75"));

        check("sender cib", SenderFilter.known("CIB"), "cib");
        check("sender shortcode needs bank words", SenderFilter.isFinancial("123456", "بطاقتك"), "sc");
        check("sender person", !SenderFilter.isFinancial("+201001234567", "بطاقة"), "person");

        // ---- only banks, wallets and finance companies may create a transaction
        check("person sender ignored", !SmsParser.parse("+201001234567",
            "تحويل 500 جنيه من أحمد", ts).isTxn, "person");
        check("shop sender ignored", !SmsParser.parse("Carrefour",
            "Purchase of EGP 250.00", ts).isTxn, "shop");
        check("shortcode without bank words ignored", !SmsParser.parse("123456",
            "خصم 50 جنيه", ts).isTxn, "sc");
        check("known shortcode accepted", SmsParser.parse("123456",
            "تم خصم 50 جنيه من بطاقتك. رصيدك 900 جنيه", ts).isTxn, "sc-bank");
        check("promo with money ignored", !SmsParser.parse("Vodafone",
            "عرض: 1000 دقيقة بـ 50 جنيه", ts).isTxn, "promo");

        // ---- sanity limits on amounts
        check("absurd amount rejected", !SmsParser.parse("CIB",
            "CIB: Purchase of EGP 250,000,000.00 on card ending 1234 at X", ts).isTxn, "huge");
        check("balance only rejected", !SmsParser.parse("CIB",
            "CIB: Avl Bal EGP 4,500.00 on card ending 1234", ts).isTxn, "bal");
        p = SmsParser.parse("CIB",
            "CIB: Purchase Ref 987654321 of EGP 320.50 on card ending 1234 at SPINNEYS", ts);
        check("ref number not amount", p.amount == 32050, "" + p.amount);
        p = SmsParser.parse("CIB",
            "CIB: Purchase of EGP 250.00 on card ending 1234. Avl Bal EGP 4,500.00", ts);
        check("balance not amount", p.amount == 25000 && p.balance == 450000,
            p.amount + "/" + p.balance);
        p = SmsParser.parse("CIB",
            "CIB: Purchase of EGP 0.10 at X", ts);
        check("tiny amount rejected", !p.isTxn, "" + p.amount);
        p = SmsParser.parse("CIB", "CIB: Service fee of EGP 0.75 on your card", ts);
        check("small fee accepted", p.isTxn && p.amount == 75, "" + p.amount);
        p = SmsParser.parse("بنك مصر", "عمولة 5 جنيه على الحساب. رصيدك 900 جنيه", ts);
        check("arabic fee accepted", p.isTxn && p.amount == 500, "" + p.amount);

        // ---- installment and consumer finance companies
        p = SmsParser.parse("valU", "valU: Installment of EGP 1,250.00 debited from your card", ts);
        check("valu installment", p.isTxn && p.debit && p.amount == 125000, "" + p.amount);
        p = SmsParser.parse("ContactNow", "Contact: Payment of EGP 900.00 received. Thank you", ts);
        check("contact payment", p.isTxn && p.amount == 90000, "" + p.amount);
        p = SmsParser.parse("Aman", "Aman: تم سداد قسط 700 جنيه. رصيدك 0 جنيه", ts);
        check("aman installment", p.isTxn && p.amount == 70000, "" + p.amount);

        // ---- Arabic sender names are accepted too
        p = SmsParser.parse("بنك مصر", "تم خصم 150 جنيه من حسابك لدى كارفور. رصيدك 2000 جنيه", ts);
        check("arabic sender bank", p.isTxn && p.amount == 15000, "" + p.amount);
        check("arabic person ignored", !SmsParser.parse("أحمد", "خصم 150 جنيه", ts).isTxn, "person");

        // ---- ads are never counted
        check("promo percent rejected", !SmsParser.parse("CIB",
            "CIB: خصم 15% على المشتريات من كارفور", ts).isTxn, "percent");
        check("wallet ad rejected", !SmsParser.parse("VodafoneCash",
            "Vodafone Cash: عرض خاص خصم 20 جنيه على باقة الإنترنت. اشترك دلوقتي", ts).isTxn, "ad");
        check("english ad rejected", !SmsParser.parse("QNB",
            "QNB: Special offer! Save up to 300 EGP at SPINNEYS. Terms apply", ts).isTxn, "ad");
        p = SmsParser.parse("CIB", "CIB: Purchase of EGP 250.00 on card ending 1234 at CARREFOUR", ts);
        check("real purchase still counted", p.isTxn && p.amount == 25000, "" + p.amount);

        // ---- links: an ad that is only a link is dropped, a real message with a footer stays
        check("link ad rejected", !SmsParser.parse("VodafoneCash",
            "Vodafone Cash: كسبت 500 جنيه! سجل من هنا https://bit.ly/xyz", ts).isTxn, "link");
        p = SmsParser.parse("CIB",
            "CIB: Purchase of EGP 250.00 at CARREFOUR. Details www.cibeg.com", ts);
        check("real message with link kept", p.isTxn && p.amount == 25000, "" + p.amount);

        // ---- a sender the user added himself is trusted
        check("manual sender untrusted", !SmsParser.parse("ZedStore",
            "تم خصم 150 جنيه من حسابك. رصيدك 2000 جنيه", ts).isTxn, "no");
        p = SmsParser.parse("ZedStore", "تم خصم 150 جنيه من حسابك. رصيدك 2000 جنيه", ts, true);
        check("manual sender trusted", p.isTxn && p.amount == 15000, "" + p.amount);

        // ---- income stays separate from spending
        p = SmsParser.parse("CIB", "CIB: Salary of EGP 12,000.00 credited to your account 1234", ts);
        check("salary is income", p.isTxn && !p.debit && p.amount == 1200000, "" + p.debit);
        check("income category exists", Cat.INCOME.equals(Cat.INCOME) && Cat.label(Cat.INCOME).equals("دخل"),
            Cat.label(Cat.INCOME));
        SummaryText.Stats st2 = SummaryText.compute(list, 30);
        check("stats income count", st2.incomeCount == 1, "" + st2.incomeCount);

        // ---- the institution catalogue decides what may count
        check("src vodafone", "vodafone".equals(id(Sources.find("Vodafone Cash"))), id(Sources.find("Vodafone Cash")));
        check("src vodafone shortcode", "vodafone".equals(id(Sources.find("VodafoneCash"))), id(Sources.find("VodafoneCash")));
        check("src e& money", "etisalat".equals(id(Sources.find("e& money"))), id(Sources.find("e& money")));
        check("src etisalat", "etisalat".equals(id(Sources.find("Etisalat"))), id(Sources.find("Etisalat")));
        check("src qnb", "qnb".equals(id(Sources.find("QNB"))), id(Sources.find("QNB")));
        check("src hdb", "hdb".equals(id(Sources.find("HDB"))), id(Sources.find("HDB")));
        check("src telda", "telda".equals(id(Sources.find("Telda"))), id(Sources.find("Telda")));
        check("src fawry", "fawry".equals(id(Sources.find("Fawry"))), id(Sources.find("Fawry")));
        check("src banque misr", "bm".equals(id(Sources.find("Banque Misr"))), id(Sources.find("Banque Misr")));
        check("src banque du caire", "bdc".equals(id(Sources.find("Banque du Caire"))), id(Sources.find("Banque du Caire")));
        check("src contact", "contact".equals(id(Sources.find("Contact Now"))), id(Sources.find("Contact Now")));
        check("src aman", "aman".equals(id(Sources.find("Aman"))), id(Sources.find("Aman")));
        check("src valu", "valu".equals(id(Sources.find("valU"))), id(Sources.find("valU")));
        check("src cib off", Sources.find("CIB") != null && !Sources.find("CIB").on, "cib");
        check("src orange off", Sources.find("Orange Cash") != null && !Sources.find("Orange Cash").on, "orange");
        check("src wepay off", Sources.find("WE Pay") != null && !Sources.find("WE Pay").on, "we");
        check("src stranger", Sources.find("+201001234567") == null, "stranger");

        // ---- POS merchant names from Egyptian shops
        String[][] pos = {
            {"BIM Supermarket", Cat.GROCERIES},
            {"Kazyon Supermarket", Cat.GROCERIES},
            {"Carrefour Maadi", Cat.GROCERIES},
            {"Metro Market", Cat.GROCERIES},
            {"El Tarshoubi Pharmacy", Cat.PHARMACY},
            {"El Ezaby Pharmacy", Cat.PHARMACY},
            {"Roslidy Pharmacy", Cat.PHARMACY},
            {"19011 Pharmacy", Cat.PHARMACY},
            {"Cook Door", Cat.RESTAURANTS},
            {"Buffalo Burger", Cat.RESTAURANTS},
            {"Mo'men", Cat.RESTAURANTS},
            {"Pizza Hut", Cat.RESTAURANTS},
            {"Abou Tarek", Cat.RESTAURANTS},
            {"Cilantro Cafe", Cat.CAFES},
            {"Starbucks", Cat.CAFES},
            {"Beanos", Cat.CAFES},
            {"Chillout", Cat.FUEL},
            {"Wataniya", Cat.FUEL},
            {"Vodafone", Cat.TELECOM},
            {"Etisalat", Cat.TELECOM},
            {"InstaPay", Cat.TRANSFERS},
            {"Fawry", Cat.TRANSFERS},
            {"B.TECH", Cat.HOME},
            {"Decathlon", Cat.CLOTHING},
            {"VOX Cinema", Cat.ENTERTAINMENT},
            {"Netflix", Cat.SUBSCRIPTIONS},
            {"صيدلية العزبي", Cat.PHARMACY},
            {"كازيون", Cat.GROCERIES},
            {"أولاد رجب", Cat.GROCERIES},
            {"بوفلو برجر", Cat.RESTAURANTS},
            {"كشري أبو طارق", Cat.RESTAURANTS},
            {"سيلانترو", Cat.CAFES},
            {"مصر للبترول", Cat.FUEL},
            {"فودافون كاش", Cat.TRANSFERS}
        };
        for (String[] row : pos) {
            String got = Categorizer.categorize(row[0], null);
            check("pos " + row[0], row[1].equals(got), got);
        }
        String[][] broad = {
            {"CARREFOURS MAADI", Cat.GROCERIES},
            {"KAZYON SUPERMARKET", Cat.GROCERIES},
            {"BIM SUPERMARKET MAADI", Cat.GROCERIES},
            {"EL TARSHOUBY PHARMACY", Cat.PHARMACY},
            {"EL EZABY PHARMACY", Cat.PHARMACY},
            {"مخبز الفرن", Cat.GROCERIES},
            {"سوبر ماركت الأمانة", Cat.GROCERIES},
            {"محطة بنزين المعادي", Cat.FUEL},
            {"حلاق محمد", Cat.HEALTH},
            {"عيادة أسنان النور", Cat.HEALTH},
            {"محل ملابس", Cat.CLOTHING},
            {"كشري هند", Cat.RESTAURANTS},
            {"بي تك", Cat.HOME},
            {"ورشة صيانة", Cat.HOME},
            {"كافيه سيلان", Cat.CAFES},
            {"مطعم الشبراوي", Cat.RESTAURANTS},
            {"صيدلية 19011", Cat.PHARMACY},
            {"محطة وطنية", Cat.FUEL},
            {"شركة الكهرباء", Cat.UTILITIES},
            {"اشتراك نتفليكس", Cat.SUBSCRIPTIONS},
            {"مصاريف مدرسة", Cat.EDUCATION},
            {"توك توك", Cat.TRANSPORT},
            {"مكتبة الأنجلو", Cat.EDUCATION},
            {"محل هدايا", Cat.HOME}
        };
        for (String[] row : broad) {
            String got = Categorizer.categorize(row[0], null);
            check("broad " + row[0], row[1].equals(got), got);
        }
        check("typo near miss", Cat.GROCERIES.equals(Categorizer.categorize("KARREFOUR MAADI", null)),
            Categorizer.categorize("KARREFOUR MAADI", null));
        check("pos unknown stays uncategorized",
            Cat.UNCATEGORIZED.equals(Categorizer.categorize("Random Shop 9911", null)),
            Categorizer.categorize("Random Shop 9911", null));

        // ---- POS sms text end to end
        SmsParser.Parsed pp = SmsParser.parse("QNB",
            "QNB: Purchase POS at BIM Supermarket, EGP 250.00, Card 1234, Balance EGP 1000.00",
            ts);
        check("pos sms txn", pp.isTxn, "" + pp.isTxn);
        check("pos sms merchant", pp.merchant.toUpperCase().contains("BIM"), pp.merchant);
        check("pos sms category", Cat.GROCERIES.equals(Categorizer.categorize(pp.merchant, null)),
            Categorizer.categorize(pp.merchant, null));

        // ---- user-made categories
        java.util.List<Cat.Custom> mine = new java.util.ArrayList<>();
        mine.add(new Cat.Custom("c1", "مصاريف العربية", Cat.TRANSPORT, 0xFF2E9E6B));
        Cat.setCustoms(mine);
        check("custom label", "مصاريف العربية".equals(Cat.label("c1")), Cat.label("c1"));
        String[] ord = Cat.order();
        boolean hasC1 = false;
        for (String k : ord) if ("c1".equals(k)) hasC1 = true;
        check("custom in order", hasC1, java.util.Arrays.toString(ord));
        check("custom before other", Cat.OTHER.equals(ord[ord.length - 1]), java.util.Arrays.toString(ord));
        check("custom sits before other", "c1".equals(ord[ord.length - 2]), java.util.Arrays.toString(ord));
        java.util.Map<String, String> taught = new java.util.HashMap<>();
        taught.put(Categorizer.normalize("ورشة العربية"), "c1");
        check("custom categorize", "c1".equals(Categorizer.categorize("ورشة العربية", taught)),
            Categorizer.categorize("ورشة العربية", taught));
        check("other still available", "أخرى".equals(Cat.label(Cat.OTHER)), Cat.label(Cat.OTHER));
        Cat.setCustoms(new java.util.ArrayList<Cat.Custom>());

        // ---- promotions must never become spending (real phone examples)
        String adA = "إستمتع بكاش باك لحد 100 جنيه فلوس على محفظتك لما تشحن كارت الكهرباء بفودافون كاش قبل 30/12/2026. للدفع دوس على https://vf.eg/pay واختار خدمة كارت الكهرباء";
        String adB = "ليك لحد 100 جنيه كاش باك تستخدمها دقائق وميجابيتس لما تدفع اقساطك بفودافون كاش قبل 30/12/2026. لدفع الأقساط زور https://vf.eg/inst";
        SmsParser.Parsed a1 = SmsParser.parse("VodafoneCash", adA, ts);
        check("cashback ad A is not a movement", !a1.isTxn, "" + a1.isTxn);
        SmsParser.Parsed a2 = SmsParser.parse("VodafoneCash", adB, ts);
        check("cashback ad B is not a movement", !a2.isTxn, "" + a2.isTxn);
        SmsParser.Parsed adEn = SmsParser.parse("QNB",
            "Get up to 100 EGP cashback when you pay your bills before 30/12/2026. Visit https://qnb.example/x",
            ts);
        check("english cashback ad", !adEn.isTxn, "" + adEn.isTxn);
        SmsParser.Parsed adEn2 = SmsParser.parse("HDB",
            "Enjoy 100 EGP cash back when you shop at any supermarket before 30/12/2026. Click here: https://hdb.example/offers",
            ts);
        check("english enjoy ad", !adEn2.isTxn, "" + adEn2.isTxn);
        SmsParser.Parsed adAr = SmsParser.parse("VodafoneCash",
            "عرض خاص: خصم حتى 50 جنيه على باقة النت. اشترك الآن قبل 30/12/2026", ts);
        check("offer ad", !adAr.isTxn, "" + adAr.isTxn);
        SmsParser.Parsed adLink = SmsParser.parse("VodafoneCash",
            "للدفع دوس على https://vf.eg/pay واختار خدمة كارت الكهرباء", ts);
        check("link only is not a movement", !adLink.isTxn, "" + adLink.isTxn);

        // ---- real wallet movements still count, and are not called ATM
        SmsParser.Parsed real = SmsParser.parse("VodafoneCash",
            "تم تحويل 250 جنيه من محفظتك إلى 01012345678. رقم العملية 123456. رصيدك الحالي: 1500 جنيه.",
            ts);
        check("real wallet transfer is a movement", real.isTxn, "" + real.isTxn);
        check("wallet transfer amount", real.amount == 25000, "" + real.amount);
        check("wallet transfer is debit", real.debit, "" + real.debit);
        check("wallet transfer is not atm cash", !real.cash, "" + real.cash);
        check("wallet transfer merchant not atm", !"سحب ATM".equals(real.merchant), real.merchant);
        SmsParser.Parsed cashIn = SmsParser.parse("VodafoneCash",
            "تم استلام 500 جنيه في محفظتك من 01098765432. رصيدك الحالي 2000 جنيه.", ts);
        check("wallet cash-in is a movement", cashIn.isTxn, "" + cashIn.isTxn);
        check("wallet cash-in is income", !cashIn.debit, "" + cashIn.debit);
        check("wallet cash-in is not atm", !cashIn.cash, "" + cashIn.cash);
        SmsParser.Parsed atm = SmsParser.parse("QNB",
            "تم سحب مبلغ 1000 جنيه من ماكينة الصرف الآلي. رصيدك الحالي: 500 جنيه.", ts);
        check("real atm withdrawal", atm.isTxn && atm.cash, "" + atm.cash);
        check("atm label", "سحب ATM".equals(atm.merchant), atm.merchant);
        SmsParser.Parsed atmEn = SmsParser.parse("QNB",
            "Cash withdrawal of EGP 1000.00 from ATM. Available balance EGP 500.00", ts);
        check("english atm withdrawal", atmEn.isTxn && atmEn.cash, "" + atmEn.cash);
        SmsParser.Parsed card = SmsParser.parse("QNB",
            "Purchase of EGP 250.00 at CARREFOUR with card 1234. Available balance EGP 4500.00", ts);
        check("english purchase still counts", card.isTxn && !card.cash, "" + card.cash);

        // ---- QNB wording: the shop name must survive, and the category must land
        SmsParser.Parsed q1 = SmsParser.parse("QNB",
            "QNB: Purchase of EGP 32.10 at BIM Supermarket with card 1234 on 01/12/26. Available Balance EGP 5000.00",
            ts);
        check("qnb en merchant", q1.merchant.toUpperCase().contains("BIM"), q1.merchant);
        check("qnb en category", Cat.GROCERIES.equals(Categorizer.categorize(q1.merchant, null)),
            Categorizer.categorize(q1.merchant, null));
        SmsParser.Parsed q2 = SmsParser.parse("QNB",
            "عزيزي العميل، تم خصم مبلغ 120.75 جنيه من بطاقتكم لدى كازيون ماركت بتاريخ 01/12/2026. الرصيد الحالي 5000 جنيه.",
            ts);
        check("qnb ar merchant", q2.merchant.contains("كازيون"), q2.merchant);
        check("qnb ar category", Cat.GROCERIES.equals(Categorizer.categorize(q2.merchant, null)),
            Categorizer.categorize(q2.merchant, null));
        SmsParser.Parsed q3 = SmsParser.parse("QNB",
            "تم خصم 250.00 جنيه من بطاقتك من صيدلية العزبي. الرصيد 2000 جنيه.", ts);
        check("qnb ar pharmacy merchant", q3.merchant.contains("العزبي"), q3.merchant);
        check("qnb ar pharmacy category",
            Cat.PHARMACY.equals(Categorizer.categorize(q3.merchant, null)),
            Categorizer.categorize(q3.merchant, null));
        SmsParser.Parsed q4 = SmsParser.parse("QNB",
            "EGP 150.00 was debited from your card ending 1234 at CARREFOUR MAADI on 01/12/26", ts);
        check("qnb debited merchant", q4.merchant.toUpperCase().contains("CARREFOUR"), q4.merchant);
        SmsParser.Parsed q5 = SmsParser.parse("QNB",
            "تم خصم 100 جنيه من بطاقتك. كافيه سيلانترو. الرصيد 500 جنيه.", ts);
        check("category from the whole message",
            Cat.CAFES.equals(Categorizer.categorize(q5.raw, null)),
            Categorizer.categorize(q5.raw, null));
        check("qnb not generic merchant", !SmsParser.isGenericMerchant(q1.merchant), q1.merchant);

        // ---- the real QNB card format: the shop follows @ and ends at a comma
        String qnb = "Your Debit Card **4242 had a Successful transaction of EGP 250.00 "
                + "@BIM10PRIMERA,your available bal.EGP5555.55 for lost/stolen card call 17000";
        SmsParser.Parsed qr = SmsParser.parse("QNB", qnb, ts);
        check("qnb @ is a movement", qr.isTxn, "" + qr.isTxn);
        check("qnb @ amount", qr.amount == 25000, "" + qr.amount);
        check("qnb @ debit", qr.debit, "" + qr.debit);
        check("qnb @ merchant", "BIM10PRIMERA".equals(qr.merchant), qr.merchant);
        check("qnb @ balance", qr.balance == 555555, "" + qr.balance);
        check("qnb @ card", "4242".equals(qr.card), qr.card);
        check("qnb @ category", Cat.GROCERIES.equals(Categorizer.categorize(qr.merchant, null)),
            Categorizer.categorize(qr.merchant, null));
        SmsParser.Parsed qr2 = SmsParser.parse("QNB",
            "Your Debit Card **4242 had a Successful transaction of EGP 32.10 @ELTARSHOUBI PHARMACY,"
            + "your available bal.EGP5555.55", ts);
        check("qnb pharmacy merchant", qr2.merchant.contains("TARSHOUBI"), qr2.merchant);
        check("qnb pharmacy category", Cat.PHARMACY.equals(Categorizer.categorize(qr2.merchant, null)),
            Categorizer.categorize(qr2.merchant, null));
        SmsParser.Parsed qr3 = SmsParser.parse("QNB",
            "Your Debit Card **4242 had a Successful transaction of EGP 120.75 @KAZYON,"
            + "your available bal.EGP500.00", ts);
        check("qnb kazyon category", Cat.GROCERIES.equals(Categorizer.categorize(qr3.merchant, null)),
            Categorizer.categorize(qr3.merchant, null));

        // ---- repeated payments are recognised without asking
        java.util.List<Txn> rec = new java.util.ArrayList<>();
        for (int m = 0; m < 3; m++) {
            Txn t = mk(650000, true, "ايجار الشقة", Cat.RENT, 0);
            t.ts = ts - m * 30L * 86400000L;
            t.raw = "";
            rec.add(t);
        }
        java.util.List<Recurring.Item> items = Recurring.detect(rec, null);
        check("rent detected", items.size() == 1, "" + items.size());
        check("rent labelled", "إيجار".equals(items.get(0).label), items.get(0).label);
        check("rent monthly", items.get(0).periodDays == 30, "" + items.get(0).periodDays);

        java.util.List<Txn> inst = new java.util.ArrayList<>();
        for (int m = 0; m < 3; m++) {
            Txn t = mk(120000, true, "VALU", Cat.TRANSFERS, 0);
            t.ts = ts - m * 30L * 86400000L;
            t.raw = "";
            inst.add(t);
        }
        java.util.List<Recurring.Item> ii = Recurring.detect(inst, null);
        check("instalment detected", ii.size() == 1, "" + ii.size());
        check("instalment labelled", "قسط".equals(ii.get(0).label), ii.get(0).label);

        java.util.List<Txn> twice = new java.util.ArrayList<>();
        for (int m = 0; m < 2; m++) {
            Txn t = mk(300000, true, "شركة النت", Cat.UTILITIES, 0);
            t.ts = ts - m * 30L * 86400000L;
            t.raw = "";
            twice.add(t);
        }
        check("same amount twice counts", Recurring.detect(twice, null).size() == 1, "twice");

        java.util.List<Txn> loose = new java.util.ArrayList<>();
        long[] amounts = {300000, 350000};
        for (int m = 0; m < 2; m++) {
            Txn t = mk(amounts[m], true, "سوبر ماركت", Cat.GROCERIES, 0);
            t.ts = ts - m * 30L * 86400000L;
            t.raw = "";
            loose.add(t);
        }
        check("loose amount twice is not recurring", Recurring.detect(loose, null).isEmpty(), "loose");

        java.util.Map<String, Recurring.Saved> muted = new java.util.HashMap<>();
        Recurring.Saved mute = new Recurring.Saved();
        mute.label = "";
        mute.remind = false;
        muted.put(Categorizer.normalize("ايجار الشقة"), mute);
        check("muted stays muted", Recurring.detect(rec, muted).isEmpty(), "muted");

        // ---- the same shop is found in an Arabic and in an English message
        String[][] brandsBoth = {
            {"BIM SUPERMARKET", Cat.GROCERIES}, {"بيم", Cat.GROCERIES},
            {"KAZYON", Cat.GROCERIES}, {"كازيون", Cat.GROCERIES},
            {"CARREFOUR", Cat.GROCERIES}, {"كارفور", Cat.GROCERIES},
            {"SEOUDI MARKET", Cat.GROCERIES}, {"سعودي", Cat.GROCERIES},
            {"AWLAD RAGAB", Cat.GROCERIES}, {"اولاد رجب", Cat.GROCERIES},
            {"FATHALLA", Cat.GROCERIES}, {"فتح الله", Cat.GROCERIES},
            {"TARSHOUBI PHARMACY", Cat.PHARMACY}, {"الطرشوبي", Cat.PHARMACY},
            {"EL EZABY", Cat.PHARMACY}, {"العزبي", Cat.PHARMACY},
            {"TALABAT", Cat.RESTAURANTS}, {"طلبات", Cat.RESTAURANTS},
            {"UBER", Cat.TRANSPORT}, {"اوبر", Cat.TRANSPORT},
            {"VODAFONE", Cat.TELECOM}, {"فودافون", Cat.TELECOM},
            {"WE", Cat.TELECOM},
            {"FAWRY", Cat.TRANSFERS}, {"فوري", Cat.TRANSFERS},
            {"VALU", Cat.TRANSFERS}, {"فاليو", Cat.TRANSFERS},
            {"AMAZON.EG", Cat.HOME}, {"امازون", Cat.HOME},
            {"NOON", Cat.HOME}, {"نون", Cat.HOME},
            {"B.TECH", Cat.HOME}, {"بي تك", Cat.HOME},
            {"RAYA", Cat.HOME}, {"راية", Cat.HOME},
            {"2B", Cat.HOME}, {"ETISALAT", Cat.TELECOM}, {"اتصالات", Cat.TELECOM}
        };
        for (String[] row : brandsBoth) {
            String got = Categorizer.categorize(row[0], null);
            check("brand " + row[0], row[1].equals(got), got);
        }

        // ---- Saudi Arabia works too
        check("sa sender rajhi", SenderFilter.known("AlRajhiBank"), "rajhi");
        check("sa sender snb", SenderFilter.known("SNB"), "snb");
        check("sa sender riyad", SenderFilter.known("RiyadBank"), "riyad");
        check("sa sender stcpay", SenderFilter.known("STC Pay"), "stcpay");
        check("sa sender urpay", SenderFilter.known("urpay"), "urpay");
        check("sa source rajhi", "rajhi".equals(id(Sources.find("Al Rajhi"))),
            id(Sources.find("Al Rajhi")));
        check("sa source stcpay", "stcpay".equals(id(Sources.find("STC Pay"))),
            id(Sources.find("STC Pay")));
        SmsParser.Parsed sa1 = SmsParser.parse("AlRajhiBank",
            "Purchase of SAR 250.00 at PANDA with card 1234. Available balance SAR 4500.00", ts);
        check("sa english txn", sa1.isTxn, "" + sa1.isTxn);
        check("sa english amount", sa1.amount == 25000, "" + sa1.amount);
        check("sa english merchant", sa1.merchant.toUpperCase().contains("PANDA"), sa1.merchant);
        check("sa english category", Cat.GROCERIES.equals(Categorizer.categorize(sa1.merchant, null)),
            Categorizer.categorize(sa1.merchant, null));
        SmsParser.Parsed sa2 = SmsParser.parse("AlRajhiBank",
            "تم خصم مبلغ 250 ريال من بطاقتكم لدى بنده. الرصيد 4500 ريال", ts);
        check("sa arabic txn", sa2.isTxn, "" + sa2.isTxn);
        check("sa arabic amount", sa2.amount == 25000, "" + sa2.amount);
        check("sa arabic category", Cat.GROCERIES.equals(Categorizer.categorize(sa2.merchant, null)),
            Categorizer.categorize(sa2.merchant, null));
        check("sa brand othaim", Cat.GROCERIES.equals(Categorizer.categorize("العثيم", null)),
            Categorizer.categorize("العثيم", null));
        check("sa brand jarir", Cat.CLOTHING.equals(Categorizer.categorize("JARIR", null))
                || Cat.HOME.equals(Categorizer.categorize("JARIR", null)),
            Categorizer.categorize("JARIR", null));
        check("sa brand herfy", Cat.RESTAURANTS.equals(Categorizer.categorize("HERFY", null)),
            Categorizer.categorize("HERFY", null));

        // ---- currency follows the chosen country
        Money.setCountry("sa");
        check("sa currency symbol", "ر.س".equals(Money.symbol()), Money.symbol());
        check("sa amount text", Money.fmtEg(25000).endsWith("ر.س"), Money.fmtEg(25000));
        Money.setCountry("eg");
        check("eg currency symbol", "ج.م".equals(Money.symbol()), Money.symbol());

        // ---- the share text carries the signature
        String share = SummaryText.build("ملخص", "ديسمبر", SummaryText.compute(list, 30), 5, 3);
        check("share signature", share.contains("خالص شكري وتقديري الدكتور عبد الرحمن نبيل الجندي"),
            share.substring(Math.max(0, share.length() - 60)));
        check("share signature last line",
            share.trim().endsWith("خالص شكري وتقديري الدكتور عبد الرحمن نبيل الجندي"), "tail");

        {
            String[] cashTexts = {
                "ATM WITHDRAWAL EGP 1000.00 from card **4242, available bal EGP 500.00",
                "Cash advance of EGP 2000.00 on your card **1234",
                "CASH WDL EGP 500.00 card **1111 bal EGP 900.00",
                "تم سحب مبلغ 1000 جنيه من ماكينة صراف آلي بطاقة 2222 الرصيد 5000",
                "سحب نقدي 700 جنيه من البطاقة 3333"};
            for (String c : cashTexts) {
                SmsParser.Parsed q = SmsParser.parse("QNB", c, ts);
                check("cash detect: " + c, q.isTxn && q.cash && q.debit, q.isTxn + "/" + q.cash + "/" + q.debit);
            }
            SmsParser.Parsed q = SmsParser.parse("QNB", "Your Debit Card **4242 had a Successful transaction of EGP 250.00 @BIM10PRIMERA,your available bal.EGP5555.55 for lost/stolen card call 17000", ts);
            check("purchase is not cash", !q.cash, "" + q.cash);
            java.util.List<Txn> l = new java.util.ArrayList<>();
            l.add(mk(10000, true, "BIM", Cat.GROCERIES, 0));
            l.add(mk(100000, true, "سحب ATM", Cat.CASH, 1));
            Cat.separateCash = true;
            SummaryText.Stats ss = SummaryText.compute(l, 1);
            check("separated: spent excludes cash", ss.spent == 10000 && ss.cashOut == 100000 && ss.cashOutCount == 1, ss.spent + "/" + ss.cashOut);
            check("separated: no cash in byCat", !ss.byCat.containsKey(Cat.CASH), ss.byCat.toString());
            check("summary text shows cash line", SummaryText.build("t", "", ss, 5, 3).contains("سحب كاش"), "");
            Cat.separateCash = false;
            ss = SummaryText.compute(l, 1);
            check("not separated: cash counted", ss.spent == 110000 && ss.cashOut == 0, ss.spent + "/" + ss.cashOut);
            Cat.separateCash = true;
            check("label", "سحب كاش".equals(Cat.label(Cat.CASH)), Cat.label(Cat.CASH));
        }
        System.out.println("\n" + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }

    static String id(Sources.Item it) {
        return it == null ? "null" : it.id;
    }

    static Txn mk(long amount, boolean debit, String merchant, String cat, int cash) {
        Txn t = new Txn();
        t.amount = amount; t.debit = debit; t.merchant = merchant; t.category = cat;
        t.cash = cash == 1; t.cashTagged = cash != 1; t.ts = ts;
        return t;
    }
}
