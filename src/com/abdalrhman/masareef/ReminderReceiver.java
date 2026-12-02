package com.abdalrhman.masareef;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/** Daily checks: untagged cash in the evening, recurring payments on their usual date. */
public class ReminderReceiver extends BroadcastReceiver {
    static final String CHANNEL = "masareef";

    static PendingIntent pi(Context c, int code, String kind) {
        Intent i = new Intent(c, ReminderReceiver.class);
        i.putExtra("kind", kind);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, code, i, flags);
    }

    public static void schedule(Context c, boolean cashReminder) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pi(c, 1, "cash"));
        am.cancel(pi(c, 2, "rec"));
        if (cashReminder) {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, nextAt(21, 0),
                    AlarmManager.INTERVAL_DAY, pi(c, 1, "cash"));
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, nextAt(10, 0),
                AlarmManager.INTERVAL_DAY, pi(c, 2, "rec"));
    }

    static long nextAt(int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return c.getTimeInMillis();
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        String kind = intent.getStringExtra("kind");
        Db db = new Db(c);
        if ("cash".equals(kind)) {
            List<Txn> pending = db.pendingCash();
            if (pending.isEmpty()) return;
            long sum = 0;
            for (Txn t : pending) sum += t.amount;
            notify(c, "كاش محتاج تصنيف",
                    "عندك " + pending.size() + " سحب كاش (" + Money.fmtEg(sum)
                            + ") — صرفتها في إيه؟", 1);
        } else {
            if (db.kvInt("rec_reminder", 1) != 1) return;
            long now = System.currentTimeMillis();
            List<Txn> all = db.list(ArDate.addDays(now, -150), now);
            Money.setCountry(db.kv("country", "eg"));
        List<Recurring.Item> items = Recurring.detect(all, db.recurring());
            String today = "";
            String tomorrow = "";
            for (Recurring.Item it : items) {
                if (!it.remind) continue;
                int d = Recurring.dueInDays(it, now);
                if (d == 0) {
                    today += "\n• " + it.label + " — " + Money.fmtEg(it.amount);
                } else if (d == 1) {
                    tomorrow += "\n• " + it.label + " — " + Money.fmtEg(it.amount);
                }
            }
            if (!today.isEmpty()) notify(c, "دفعة مستحقة النهاردة", "متوقع تدفع:" + today, 2);
            else if (!tomorrow.isEmpty()) notify(c, "دفعة بكرة", "متوقع تدفع بكرة:" + tomorrow, 2);
        }
    }

    static void notify(Context c, String title, String body, int id) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "تذكيرات مصاريفي",
                    NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent p = PendingIntent.getActivity(c, 90 + id, open, flags);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(c, CHANNEL);
        else b = new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat)
         .setContentTitle(title)
         .setContentText(body)
         .setStyle(new Notification.BigTextStyle().bigText(body))
         .setContentIntent(p)
         .setAutoCancel(true);
        nm.notify(id, b.build());
    }
}
