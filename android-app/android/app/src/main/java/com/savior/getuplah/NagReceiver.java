package com.savior.getuplah;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NagReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String action = i.getAction(), id = i.getStringExtra("id"), date = i.getStringExtra("date");
        if (Nag.FIRE.equals(action)) Nag.fire(c, id, date, i.getIntExtra("index", 0));
        else if (Nag.DONE.equals(action)) Nag.done(c, id, date);
        else if (Nag.SNOOZE.equals(action)) Nag.snooze(c, id, date);
        else Nag.scheduleAll(c);   // phone restarted, app updated or clock changed
    }
}
