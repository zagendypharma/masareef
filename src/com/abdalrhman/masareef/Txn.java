package com.abdalrhman.masareef;

/** One transaction row. */
public final class Txn {
    public long id;
    public long ts;            // epoch millis of the transaction
    public long smsTs;         // when the SMS itself arrived
    public long amount;        // piasters, always positive
    public boolean debit;      // true = money out
    public String merchant = "";
    public String raw = "";
    public String sender = "";
    public String card = "";
    public String category = Cat.UNCATEGORIZED;
    public String note = "";
    public int source;         // 0 = sms, 1 = manual
    public boolean needsReview;
    public boolean cash;
    public boolean cashTagged = true;
    public long balance = -1;
    public String hash = "";
}
