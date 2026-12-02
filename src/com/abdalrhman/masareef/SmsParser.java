package com.abdalrhman.masareef;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a bank / wallet SMS into a transaction. No Android dependencies, so it can be
 * unit tested on a plain JVM. Handles English and Arabic bank messages, Arabic-Indic
 * digits, card last-4, balance, ATM withdrawals and the usual Egyptian wording.
 *
 * Two hard rules keep the totals honest:
 *  - only senders accepted by {@link SenderFilter} (banks, wallets, finance companies)
 *    are parsed at all;
 *  - an amount must sit next to a currency, must not be a date, a card, an account, a
 *    reference or a balance, and must fall between {@link #MIN_AMOUNT} and
 *    {@link #MAX_AMOUNT}.
 */
public final class SmsParser {
    private SmsParser() {}

    public static final class Parsed {
        public boolean isTxn;
        public long ts;
        public long amount;
        public boolean debit = true;
        public String merchant = "";
        public String card = "";
        public long balance = -1;
        public boolean cash;
        public String raw = "";
        public String sender = "";
    }

    /** Smallest and largest single amount accepted from an SMS, in piasters. */
    public static final long MIN_AMOUNT = 50;               // 0.50 EGP
    public static final long MAX_AMOUNT = 100000000L;       // 1,000,000 EGP
    public static final int MAX_AMOUNT_DIGITS = 9;

    private static final Pattern AMOUNT = Pattern.compile(
            "(\\d{1,3}(?:,\\d{3})+(?:\\.\\d{1,2})?|\\d+(?:\\.\\d{1,2})?)");
    private static final Pattern CURRENCY = Pattern.compile(
            "egp|e\\.g\\.p|l\\.e\\.|le\\b|جنيه|جنيها|ج\\.م|pounds?|usd|\\$"
            + "|sar|s\\.a\\.r|ر\\.س|ريال|درهم|aed",
            Pattern.CASE_INSENSITIVE);

    private static final String[] DEBIT_WORDS = {
        "purchase", "purchased", "debit", "debited", "withdrawal", "withdrawn",
        "cash withdrawal", "cash advance", "wdl", "atm", "payment", "paid", "pos ", "charge", "charged", "spent",
        "deducted", "outgoing", "transfer out", "fee", "fees", "commission",
        "service charge", "installment", "instalment", "successful transaction",
        "transaction of",
        "تم خصم", "خصم", "مدين", "سحب", "شراء", "مشتريات", "دفع", "سداد", "استخدام",
        "حوالة صادرة", "مسحوب", "قسط", "أقساط", "اقساط", "عمولة", "رسوم", "مصاريف", "ضريبة"
    };
    private static final String[] CREDIT_WORDS = {
        "credit", "credited", "deposit", "deposited", "received", "refund",
        "reversal", "salary", "incoming", "transfer in", "cashback",
        "إيداع", "دائن", "راتب", "استرداد", "أضيف", "تم إضافة", "وارد", "قبض", "استلمت",
        "استلام", "دخل", "تم استلام"
    };
    /** Direction-neutral verbs. Used only to allow a message that says "transfer". */
    private static final String[] TRANSFER_WORDS = {
        "transfer", "تحويل", "حوالة"
    };
    /** Phrases that settle the direction of a transfer. */
    private static final String[] INTO_YOURS = {
        "إلى محفظتك", "الى محفظتك", "إلى حسابك", "الى حسابك", "لمحفظتك",
        "to your account", "to your wallet", "to your card"
    };
    private static final String[] OUT_OF_YOURS = {
        "من محفظتك", "من حسابك", "من بطاقتك", "from your account",
        "from your wallet", "from your card"
    };
    /** Advertising wording: a message that talks like an ad is never a movement. */
    private static final String[] PROMO_WORDS = {
        "% off", "%off", "discount", "promo", "voucher", "coupon", "winner",
        "congrats", "congratulation", "subscribe now", "download our app", "click here",
        "limited time", "terms apply", "t&c apply", "cashback offer", "win up to",
        "0% interest", "install our app", "offer valid", "special offer", "save up to",
        "تخفيض", "خصم يصل", "خصم حتى", "عرض", "عروض", "كوبون", "قسيمة", "اربح",
        "مبروك", "مجانا", "اشترك", "حمل التطبيق", "لفترة محدودة", "للمزيد", "بخصم",
        "وفر", "هدية", "اتصل بنا"
    };
    /** Offer wording: a message that offers something is not a movement unless it also
     *  reports a completed transaction. */
    private static final String[] OFFER_WORDS = {
        "\u0643\u0627\u0634 \u0628\u0627\u0643", "cashback", "cash back", "\u0644\u062d\u062f",
        "\u0627\u0633\u062a\u0645\u062a\u0639", "\u0627\u0633\u062a\u0641\u064a\u062f",
        "\u0627\u0633\u062a\u0641\u062f", "\u0644\u064a\u0643", "\u0632\u0648\u0631",
        "\u062f\u0648\u0633", "\u0627\u0636\u063a\u0637", "\u0627\u062e\u062a\u0627\u0631 \u062e\u062f\u0645",
        "\u0627\u0637\u0644\u0628", "\u0627\u062d\u062c\u0632", "\u062c\u0631\u0628",
        "\u0639\u0631\u0636", "\u0639\u0631\u0648\u0636", "\u0648\u0641\u0631",
        "\u062e\u0635\u0645 \u062d\u062a\u0649", "\u062e\u0635\u0645 \u064a\u0635\u0644",
        "\u0628\u062e\u0635\u0645", "\u0647\u062f\u064a\u0647", "\u0645\u062c\u0627\u0646",
        "\u0627\u0634\u062a\u0631\u0643", "\u062d\u0645\u0644 \u0627\u0644\u062a\u0637\u0628\u064a\u0642",
        "\u0644\u0641\u062a\u0631\u0647 \u0645\u062d\u062f\u0648\u062f\u0647",
        "\u0644\u0644\u0645\u0632\u064a\u062f", "\u0643\u0648\u0628\u0648\u0646",
        "\u0642\u0633\u064a\u0645\u0647", "\u0627\u0631\u0628\u062d", "\u0645\u0628\u0631\u0648\u0643",
        "up to", "enjoy", "visit", "click", "choose", "apply now", "subscribe",
        "limited time", "offer", "discount", "voucher", "coupon", "save up", "win "
    };
    /** Wording that promises something in the future or under a condition. */
    private static final String[] CONDITIONAL_WORDS = {
        "\u0644\u0645\u0627", "\u0639\u0646\u062f", "\u0642\u0628\u0644", "\u0644\u0648 ",
        "when you", "if you", "before", "once you", "until"
    };
    /** A completed transaction: money that already moved, or a balance that proves it. */
    private static final String[] DONE_WORDS = {
        "\u062a\u0645 \u062e\u0635\u0645", "\u062a\u0645 \u0633\u062d\u0628",
        "\u062a\u0645 \u062f\u0641\u0639", "\u062a\u0645 \u062a\u062d\u0648\u064a\u0644",
        "\u062a\u0645 \u0627\u0633\u062a\u0644\u0627\u0645", "\u062a\u0645 \u0627\u064a\u062f\u0627\u0639",
        "\u062a\u0645 \u0625\u064a\u062f\u0627\u0639", "\u062a\u0645 \u0634\u0631\u0627\u0621",
        "\u062a\u0645 \u0634\u062d\u0646", "\u062a\u0645\u062a \u0627\u0644\u0639\u0645\u0644\u064a\u0647",
        "\u062a\u0645 \u062a\u0646\u0641\u064a\u0630", "\u062a\u0645 \u0627\u0636\u0627\u0641\u0629",
        "\u062a\u0645 \u0625\u0636\u0627\u0641\u0629", "\u062a\u0645 \u0631\u062f",
        "\u062a\u0645 \u0627\u0633\u062a\u0631\u062f\u0627\u062f", "\u062a\u0645 \u0635\u0631\u0641",
        "\u062a\u0645 \u0633\u062f\u0627\u062f", "\u0631\u0635\u064a\u062f\u0643",
        "\u0631\u0635\u064a\u062f \u0627\u0644\u062d\u0633\u0627\u0628", "\u0627\u0644\u0631\u0635\u064a\u062f \u0627\u0644\u062d\u0627\u0644\u064a",
        "debited", "credited", "purchase", "withdrawn", "withdrawal", "cash advance", "wdl", "has been",
        "successfully", "avl", "available balance", "your balance", "you have",
        "paid", "received", "transaction of"
    };
    private static final Pattern PERCENT = Pattern.compile("\\d+\\s*%");
    private static final String[] SKIP_WORDS = {
        "otp", "one time password", "verification code", "do not share", "رمز التحقق",
        "كود التحقق", "لا تشارك", "كلمة المرور", "رمز الدخول", "verification"
    };
    /** Numbers that follow these words are references, not money. */
    private static final String[] REF_WORDS = {
        "ref", "reference", "trx", "trans id", "transaction id", "serial", "otp",
        "رقم العمليه", "رقم العملية", "مرجع", "كود", "رقم الفاتوره", "رقم الفاتورة"
    };
    /** Numbers that follow these words are account or card digits, not money. */
    private static final String[] ACCOUNT_WORDS = {
        "حساب", "account", "بطاق", "كارت", "card", "ending", "ends", "****", "xxxx"
    };

    private static final Pattern P_DMY = Pattern.compile("(\\d{1,2})/(\\d{1,2})/(\\d{2,4})");
    private static final Pattern P_ISO = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");
    private static final Pattern P_TIME = Pattern.compile("(\\d{1,2}):(\\d{2})");
    private static final Pattern P_CARD = Pattern.compile(
            "(?:ending|ends|no\\.?|رقم|بطاقة|card)\\D{0,12}([\\*xX]{2,})?(\\d{4})(?!\\d)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_BAL = Pattern.compile(
            "(?:avl\\.?\\s*bal|available\\s*balance|balance|bal\\.?|رصيد(?:ك)?(?:\\s*الحالي)?)\\D{0,18}"
            + "(\\d{1,3}(?:,\\d{3})+(?:\\.\\d{1,2})?|\\d+(?:\\.\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE);

    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0660' && c <= '\u0669') b.append((char) ('0' + (c - '\u0660')));
            else if (c >= '\u06F0' && c <= '\u06F9') b.append((char) ('0' + (c - '\u06F0')));
            else if (c == '\u066B') b.append('.');
            else if (c == '\u066C' || c == '\u060C') b.append(',');
            else if (c == '\u00A0') b.append(' ');
            else b.append(c);
        }
        return b.toString();
    }

    public static Parsed parse(String sender, String body, long smsTs) {
        return parse(sender, body, smsTs, false);
    }

    /**
     * @param trusted true when the user added this sender himself in Settings, so the
     *                bank / wallet filter is skipped for it.
     */
    public static Parsed parse(String sender, String body, long smsTs, boolean trusted) {
        Parsed p = new Parsed();
        p.sender = sender == null ? "" : sender;
        p.raw = body == null ? "" : body;
        p.ts = smsTs;
        String text = normalize(body);
        if (text.isEmpty()) return p;
        String low = text.toLowerCase(Locale.US);

        for (String w : SKIP_WORDS) {
            if (low.contains(w)) return p;
        }

        // 0. only banks, e-wallets and finance companies may create a transaction
        if (!trusted && !SenderFilter.isFinancial(p.sender, text)) return p;

        // 0b. advertising is never a movement
        if (isPromo(low, text)) return p;

        // 1. direction: a message with no debit / credit / transfer word is not a movement
        int deb = 0, cre = 0;
        for (String w : DEBIT_WORDS) if (low.contains(w)) deb++;
        for (String w : CREDIT_WORDS) if (low.contains(w)) cre++;
        for (String w : OUT_OF_YOURS) if (low.contains(w)) deb += 2;
        for (String w : INTO_YOURS) if (low.contains(w)) cre += 2;
        if (deb == 0 && cre == 0) {
            boolean transfer = false;
            for (String w : TRANSFER_WORDS) if (low.contains(w)) transfer = true;
            if (!transfer) return p;
        }
        p.debit = !(cre > 0 && cre > deb);

        // 1b. a message with a link, no completed transaction and no balance is an ad
        //     even when its wording looks like a payment ("للدفع دوس على ...")
        if (hasLink(low) && !isCompleted(low) && !low.contains("رصيد")
                && !low.contains("balance")) {
            return p;
        }

        // 2. amount
        long amount = findAmount(text, low);
        if (amount <= 0) return p;
        p.amount = amount;
        p.isTxn = true;

        // ملاحظة: كلمة "cash" لوحدها مش سحب، لأنها اسم محفظة (فودافون كاش).
        // بنعتبر الرسالة سحب كاش بس لو فيها عبارة سحب واضحة أو ATM أو ماكينة صراف.
        // 3. cash withdrawal: only real withdrawal wording. The word "cash" alone is a
        //    wallet name (Vodafone Cash), not a withdrawal.
        p.cash = low.contains("cash withdrawal") || low.contains("withdrawal")
                || low.contains("atm") || low.contains("صراف") || low.contains("ماكينه")
                || low.contains("ماكينة") || low.contains("نقدي")
                || low.contains("تم سحب") || low.contains("سحب كاش")
                || low.contains("cash advance") || low.contains("cash wdl")
                || low.contains("atm wdl") || low.contains("cash wd")
                || low.contains("سحب نقد") || low.contains("صراف آلي") || low.contains("صراف الي");

        // الرصيد بعد الحركة بيتقرأ من عبارات زي "available bal" و"الرصيد".
        // بنرفض أي رقم أكبر من الحد الأقصى عشان رقم تليفون أو كود مايتقرأش مبلغ.
        // 4. balance snapshot
        Matcher bm = P_BAL.matcher(text);
        if (bm.find()) {
            long b = Money.parse(bm.group(1));
            if (b >= 0 && b <= MAX_AMOUNT * 100L) p.balance = b;
        }

        // 5. card last four
        Matcher cm = P_CARD.matcher(text);
        if (cm.find()) p.card = cm.group(2);

        // 6. اسم المحل: بنقرأه من بعد "@" أو "at" أو "لدى" أو "من"،
        //    وبنبعد عن أرقام الكارت والمبالغ. صيغة QNB: ما بعد @ لحد أول فاصلة.
        // 6. merchant
        p.merchant = extractMerchant(text, 0);

        // 7. transaction date, else the SMS date
        long ts = extractDate(text, smsTs);
        if (ts <= 0 || ts > smsTs + 86400000L || ts < smsTs - 400L * 86400000L) ts = smsTs;
        p.ts = ts;

        if (p.cash && p.debit && (p.merchant.isEmpty() || isGenericMerchant(p.merchant))) {
            p.merchant = "سحب ATM";
        }
        if (p.merchant.isEmpty()) p.merchant = p.debit ? "مصروف" : "دخل";
        return p;
    }

    /** True when the message reads like an advertisement rather than a bank movement.
     *  An offer is only believable as a movement when the message also reports a
     *  completed transaction, so a cashback ad can never become spending. */
    static boolean isPromo(String low, String text) {
        for (String w : PROMO_WORDS) if (low.contains(w)) return true;
        if (PERCENT.matcher(low).find()) return true;
        String folded = fold(low);
        boolean offer = containsAny(folded, OFFER_WORDS);
        boolean conditional = containsAny(folded, CONDITIONAL_WORDS);
        boolean done = isCompleted(low);
        if (offer && !done) return true;
        if (offer && conditional && hasLink(low)) return true;
        // a link on its own is an ad; a bank message that mentions a card, an account, a
        // balance or a real purchase keeps its footer link and stays
        return hasLink(low) && !SenderFilter.hasBankMarker(text) && !looksLikeMovement(low);
    }

    /** True when the message says money already moved (or shows the balance after it). */
    public static boolean isCompleted(String low) {
        return containsAny(fold(low), DONE_WORDS);
    }

    /** Arabic spellings of the same word: hamza, teh marbuta and alef maksura folded. */
    static String fold(String s) {
        if (s == null) return "";
        return s.replace('\u0623', '\u0627').replace('\u0625', '\u0627')
                .replace('\u0622', '\u0627').replace('\u0629', '\u0647')
                .replace('\u0649', '\u064a').replace('\u0624', '\u0648')
                .replace('\u0626', '\u064a');
    }

    static boolean containsAny(String low, String[] words) {
        for (String w : words) if (low.contains(w)) return true;
        return false;
    }

    /** A real movement verb, so a link in a genuine bank message does not throw it out. */
    static boolean looksLikeMovement(String low) {
        return low.contains("purchase") || low.contains("withdrawal") || low.contains("pos ")
                || low.contains("debited") || low.contains("credited") || low.contains("spent")
                || low.contains("شراء") || low.contains("سحب") || low.contains("خصم")
                || low.contains("دفع") || low.contains("سداد") || low.contains("إيداع");
    }

    static boolean hasLink(String low) {
        return low.contains("http://") || low.contains("https://") || low.contains("www.")
                || low.contains("bit.ly") || low.contains("t.me/") || low.contains(".com/")
                || low.contains(".net/") || low.contains("wa.me") || low.contains("shorturl")
                || low.contains("play.google");
    }

    /** A merchant name the app could not read: not worth asking the user about. */
    public static boolean isGenericMerchant(String m) {
        if (m == null) return true;
        String s = m.trim();
        if (s.length() < 3) return true;
        if (s.contains("ماكين") || s.contains("صراف") || s.contains("ATM")
                || s.contains("atm") || s.contains("الالي") || s.contains("الآلي")) {
            return true;
        }
        return s.equals("مصروف") || s.equals("دخل") || s.equals("سحب ATM")
                || s.equals("تحويل") || s.equals("دفع") || s.equals("شراء")
                || s.equals("حركة") || s.equals("رسائل");
    }

    /** The first number that really looks like money, or -1. */
    static long findAmount(String text, String low) {
        Matcher am = AMOUNT.matcher(text);
        while (am.find()) {
            int s = am.start();
            int e = am.end();
            String num = am.group(1);
            if (digitCount(num) > MAX_AMOUNT_DIGITS) continue;
            if (s > 0 && Character.isLetter(text.charAt(s - 1))) continue;
            if (isDateOrTime(text, s, e)) continue;
            if (isAfterWord(low, s, ACCOUNT_WORDS)) continue;
            if (isAfterWord(low, s, REF_WORDS)) continue;
            if (isBalanceNumber(low, s)) continue;
            if (!hasCurrencyNear(text, s, e)) continue;
            long v = Money.parse(num);
            if (v < MIN_AMOUNT || v > MAX_AMOUNT) continue;
            return v;
        }
        return -1;
    }

    private static int digitCount(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (Character.isDigit(s.charAt(i))) n++;
        return n;
    }

    private static boolean isDateOrTime(String t, int s, int e) {
        if (s > 0) {
            char b = t.charAt(s - 1);
            if (b == '/' || b == '-' || b == ':') return true;
        }
        if (e < t.length()) {
            char a = t.charAt(e);
            if (a == '/' || a == ':' || a == '-') return true;
        }
        return false;
    }

    /** True when one of the words sits in the 18 characters just before the number. */
    private static boolean isAfterWord(String low, int s, String[] words) {
        int from = Math.max(0, s - 18);
        String before = low.substring(from, s);
        for (String w : words) if (before.contains(w)) return true;
        return false;
    }

    private static boolean hasCurrencyNear(String t, int s, int e) {
        int from = Math.max(0, s - 18);
        int to = Math.min(t.length(), e + 12);
        return CURRENCY.matcher(t.substring(from, to)).find();
    }

    private static boolean isBalanceNumber(String low, int s) {
        int from = Math.max(0, s - 26);
        String before = low.substring(from, s);
        return before.contains("balance") || before.contains("avl") || before.contains("bal ")
                || before.matches(".*\\bbal\\.?\\s*$") || before.contains("رصيد")
                || before.contains("available");
    }

    private static String extractMerchant(String t, int amountStart) {
        String low = t.toLowerCase(Locale.US);
        String[] anchors = {" لدى ", " لدي ", " عند ", " بفرع ", " فرع ", " عبر ",
            " merchant:", " store:", " at ", " من ", " from ", " في محل ", " من محل ",
            " @"};
        String best = "";
        for (String a : anchors) {
            int i = low.indexOf(a);
            while (i >= 0) {
                String cand = t.substring(i + a.length());
                cand = cutMerchant(cand);
                cand = tidyMerchant(cand);
                if (cand.length() >= 2 && !cand.matches("[\\d\\s.,*/:-]+")
                        && !cand.contains("http") && !cand.contains("@")
                        && !cand.matches(".*[a-zA-Z]\\.[a-zA-Z]{2,4}.*")) {
                    if (best.isEmpty() || cand.length() < best.length()) best = cand;
                    break;
                }
                i = low.indexOf(a, i + 1);
            }
            if (!best.isEmpty()) break;
        }
        return best;
    }

    /** Drops the joining words a bank leaves in front of or behind a shop name. */
    private static String tidyMerchant(String s) {
        String out = s.trim();
        String[] lead = {"with ", "using ", "via ", "بواسطة ", "باستخدام ", "على ", "علي "};
        for (String w : lead) {
            if (out.toLowerCase(Locale.US).startsWith(w)) out = out.substring(w.length()).trim();
        }
        String[] tail = {" with", " using", " via", " بواسطة", " باستخدام", " علي", " على"};
        for (String w : tail) {
            String lo = out.toLowerCase(Locale.US);
            int i = lo.lastIndexOf(w);
            if (i > 0 && i > out.length() - w.length() - 2) out = out.substring(0, i).trim();
        }
        return out;
    }

    private static String cutMerchant(String s) {
        String[] stops = {" on ", " in ", " at ", " avl", " balance", " bal", " card",
            ",", " your", " for ", " call ", " had ", " with ", " is ",
            "،", " رصيد", " بتاريخ", " date", " ref", " trx", " transaction", " -",
            " 0", " 1", " 2", " 3", " 4", " 5", " 6", " 7", " 8", " 9"};
        String out = s;
        for (String st : stops) {
            int i = out.toLowerCase(Locale.US).indexOf(st);
            if (i > 0) out = out.substring(0, i);
        }
        out = out.replaceAll("[\\r\\n]+", " ");
        out = out.replaceAll("\\s{2,}", " ").trim();
        out = out.replaceAll("^[\\s.,:;\\-*#]+", "").replaceAll("[\\s.,:;\\-*#]+$", "");
        if (out.length() > 40) out = out.substring(0, 40).trim();
        return out;
    }

    private static long extractDate(String t, long fallback) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(fallback);
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);

        Matcher tm = P_TIME.matcher(t);
        while (tm.find()) {
            int h = Integer.parseInt(tm.group(1));
            int mi = Integer.parseInt(tm.group(2));
            int s = tm.start();
            if (s > 0 && Character.isDigit(t.charAt(s - 1))) continue;
            if (h <= 23 && mi <= 59) {
                hour = h;
                minute = mi;
                break;
            }
        }

        Matcher dm = P_DMY.matcher(t);
        if (dm.find()) {
            int a = Integer.parseInt(dm.group(1));
            int b = Integer.parseInt(dm.group(2));
            int y = Integer.parseInt(dm.group(3));
            if (y < 100) y += 2000;
            int day, mon;
            if (a > 12 && b <= 12) { day = a; mon = b; }
            else if (b > 12 && a <= 12) { day = b; mon = a; }
            else { day = a; mon = b; }
            if (valid(y, mon, day)) return build(y, mon, day, hour, minute);
        }
        Matcher im = P_ISO.matcher(t);
        if (im.find()) {
            int y = Integer.parseInt(im.group(1));
            int mon = Integer.parseInt(im.group(2));
            int day = Integer.parseInt(im.group(3));
            if (valid(y, mon, day)) return build(y, mon, day, hour, minute);
        }
        return fallback;
    }

    private static boolean valid(int y, int m, int d) {
        return y >= 2000 && y <= 2100 && m >= 1 && m <= 12 && d >= 1 && d <= 31;
    }

    private static long build(int y, int m, int d, int h, int mi) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, h, mi, 0);
        return c.getTimeInMillis();
    }

    /** Kept for older callers: is this sender a bank / wallet / finance company? */
    public static boolean looksLikeBank(String sender) {
        return SenderFilter.known(sender);
    }
}
