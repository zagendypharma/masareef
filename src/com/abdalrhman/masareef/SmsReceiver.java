package com.abdalrhman.masareef;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;

/** Catches a new bank SMS the moment it arrives. */
public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }
        SmsMessage[] msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (msgs == null || msgs.length == 0) return;
        String address = msgs[0].getOriginatingAddress();
        StringBuilder body = new StringBuilder();
        for (SmsMessage m : msgs) {
            if (m != null && m.getMessageBody() != null) body.append(m.getMessageBody());
        }
        long date = msgs[0].getTimestampMillis();
        Db db = new Db(c);
        boolean added = SmsImporter.addFromSms(c, db, address, body.toString(), date);
        if (!added) return;
        SmsParser.Parsed p = SmsParser.parse(address, body.toString(), date);
        if (p.cash && p.debit) {
            ReminderReceiver.notify(c, "سحبت كاش " + Money.fmtEg(p.amount),
                    "صرفتها في إيه؟ افتح التطبيق وصنّفها في ثانية.", 5);
        }
    }
}
