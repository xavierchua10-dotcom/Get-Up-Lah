package com.savior.getuplah;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import androidx.core.app.NotificationCompat;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Schedules the nags and shows them. Everything stays on the phone. */
public class Nag {
    static final String FIRE = "com.savior.getuplah.FIRE";
    static final String DONE = "com.savior.getuplah.DONE";
    static final String SNOOZE = "com.savior.getuplah.SNOOZE";
    private static final int IMMUTABLE = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("nag", Context.MODE_PRIVATE); }

    private static JSONArray array(Context c, String name) {
        try { return new JSONArray(prefs(c).getString(name, "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }

    static JSONObject habit(Context c, String id) {
        JSONArray all = array(c, "habits");
        for (int i = 0; i < all.length(); i++) {
            JSONObject h = all.optJSONObject(i);
            if (h != null && id.equals(h.optString("id"))) return h;
        }
        return null;
    }

    /** Ticked in the app, or with "I did it" and not yet read by the app. */
    private static Set<String> doneDates(Context c, JSONObject h) {
        Set<String> out = new HashSet<>();
        JSONArray a = h.optJSONArray("done");
        for (int i = 0; a != null && i < a.length(); i++) out.add(a.optString(i));
        JSONArray pending = array(c, "pending");
        for (int i = 0; i < pending.length(); i++) {
            JSONObject p = pending.optJSONObject(i);
            if (p != null && p.optString("id").equals(h.optString("id"))) out.add(p.optString("date"));
        }
        return out;
    }

    /** The app sends the full list of habits that have Nag me on. */
    static synchronized void sync(Context c, JSONArray habits) {
        JSONArray old = array(c, "habits");
        prefs(c).edit().putString("habits", habits.toString()).commit();
        for (int i = 0; i < old.length(); i++) {
            String id = old.optJSONObject(i).optString("id");
            if (habit(c, id) == null) remove(c, id);
        }
        for (int i = 0; i < habits.length(); i++) {
            JSONObject h = habits.optJSONObject(i);
            String id = h.optString("id");
            String showing = prefs(c).getString("show_" + id, null);
            if (showing != null && doneDates(c, h).contains(showing)) clear(c, id);
            schedule(c, id, System.currentTimeMillis());
        }
    }

    static synchronized void scheduleAll(Context c) {
        JSONArray all = array(c, "habits");
        for (int i = 0; i < all.length(); i++) schedule(c, all.optJSONObject(i).optString("id"), System.currentTimeMillis());
    }

    private static Intent intent(Context c, String action, String id) {
        return new Intent(c, NagReceiver.class).setAction(action)
                .setData(Uri.parse("nag:" + Uri.encode(id))).putExtra("id", id);
    }

    static void schedule(Context c, String id, long now) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        Intent fire = intent(c, FIRE, id);
        am.cancel(PendingIntent.getBroadcast(c, 0, fire, IMMUTABLE));
        JSONObject h = habit(c, id);
        if (h == null) return;
        String[] time = h.optString("time").split(":");
        if (time.length != 2) return;
        Set<Integer> days = new HashSet<>();
        JSONArray d = h.optJSONArray("days");
        for (int i = 0; d != null && i < d.length(); i++) days.add(d.optInt(i));
        String snooze = prefs(c).getString("snooze_" + id, null);
        long snoozeUntil = 0;
        String snoozeDate = null;
        if (snooze != null) {
            String[] s = snooze.split("\\|");
            snoozeUntil = Long.parseLong(s[0]);
            snoozeDate = s[1];
        }
        NagTimes.Next n = NagTimes.next(h.optString("from"), days, Integer.parseInt(time[0]),
                Integer.parseInt(time[1]), doneDates(c, h), now, TimeZone.getDefault(), snoozeUntil, snoozeDate);
        if (n == null) return;
        fire.putExtra("date", n.date).putExtra("index", n.index);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, fire, IMMUTABLE);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(n.at, openApp(c)), pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, pi);
        }
    }

    private static PendingIntent openApp(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), IMMUTABLE);
    }

    private static void channels(NotificationManager nm) {
        NotificationChannel nag = new NotificationChannel("nag", "Nags", NotificationManager.IMPORTANCE_HIGH);
        nag.enableVibration(true);
        NotificationChannel alarm = new NotificationChannel("alarm", "Alarm nags", NotificationManager.IMPORTANCE_HIGH);
        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        alarm.setSound(sound, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        alarm.enableVibration(true);
        alarm.setVibrationPattern(new long[]{0, 700, 500, 700});
        nm.createNotificationChannel(nag);
        nm.createNotificationChannel(alarm);
    }

    static synchronized void fire(Context c, String id, String date, int index) {
        JSONObject h = habit(c, id);
        if (h != null && !doneDates(c, h).contains(date)) show(c, h, date, index);
        schedule(c, id, System.currentTimeMillis() + 1000);
    }

    private static void show(Context c, JSONObject h, String date, int index) {
        String id = h.optString("id"), name = h.optString("name");
        boolean ring = index >= NagTimes.ALARM_FROM;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        channels(nm);
        String title = index == 0 ? "Time for " + name + "." : index == 1 ? "Still sitting there?" : "GET. UP. LAH.";
        String text = index == 0 ? "Don't just look. Do." : name + " is still not done.";
        Intent done = intent(c, DONE, id).putExtra("date", date);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, ring ? "alarm" : "nag")
                .setSmallIcon(R.drawable.ic_nag)
                .setColor(0xffe5322d)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(c))
                .setAutoCancel(true)
                .addAction(0, "I did it", PendingIntent.getBroadcast(c, 0, done, IMMUTABLE));
        if (ring) {
            Intent full = new Intent(c, AlarmActivity.class)
                    .setData(Uri.parse("nag:" + Uri.encode(id)))
                    .putExtra("id", id).putExtra("date", date)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            b.setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setFullScreenIntent(PendingIntent.getActivity(c, 0, full, IMMUTABLE), true)
                    .setTimeoutAfter(60000)
                    .addAction(0, "Give me 10 min", PendingIntent.getBroadcast(c, 0,
                            intent(c, SNOOZE, id).putExtra("date", date), IMMUTABLE));
        }
        Notification n = b.build();
        if (ring) n.flags |= Notification.FLAG_INSISTENT;   // keeps ringing until touched
        nm.cancel(id, 1);
        nm.notify(id, 1, n);
        prefs(c).edit().putString("show_" + id, date).apply();
    }

    private static void clear(Context c, String id) {
        c.getSystemService(NotificationManager.class).cancel(id, 1);
        prefs(c).edit().remove("show_" + id).remove("snooze_" + id).commit();
    }

    private static void remove(Context c, String id) {
        clear(c, id);
        schedule(c, id, System.currentTimeMillis());   // habit is gone, so this only cancels
    }

    static synchronized void done(Context c, String id, String date) {
        JSONArray pending = array(c, "pending");
        try { pending.put(new JSONObject().put("id", id).put("date", date)); }
        catch (JSONException e) { return; }
        prefs(c).edit().putString("pending", pending.toString()).commit();
        clear(c, id);
        schedule(c, id, System.currentTimeMillis());
    }

    static synchronized void snooze(Context c, String id, String date) {
        clear(c, id);
        prefs(c).edit().putString("snooze_" + id, (System.currentTimeMillis() + NagTimes.GAP) + "|" + date).commit();
        schedule(c, id, System.currentTimeMillis());
    }

    static synchronized JSONArray takeDone(Context c) {
        JSONArray pending = array(c, "pending");
        prefs(c).edit().remove("pending").commit();
        return pending;
    }
}
