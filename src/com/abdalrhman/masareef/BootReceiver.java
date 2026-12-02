package com.abdalrhman.masareef;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Puts the daily reminders back after the phone restarts. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Db db = new Db(c);
        ReminderReceiver.schedule(c, db.kvInt("reminder", 1) == 1);
    }
}
