package com.savior.getuplah;

import java.util.Calendar;
import java.util.Set;
import java.util.TimeZone;

/** When should a habit nag next? Plain Java so it can be tested on a computer. */
public class NagTimes {
    public static final int COUNT = 5;          // nags per day
    public static final int ALARM_FROM = 2;     // the 3rd nag rings like an alarm
    public static final long GAP = 10 * 60000L;

    public static class Next {
        public final long at;
        public final int index;
        public final String date;
        Next(long at, int index, String date) { this.at = at; this.index = index; this.date = date; }
    }

    public static String key(Calendar c) {
        return String.format(java.util.Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /** days: 0=Mon .. 6=Sun. snoozeDate is null when nothing is snoozed. */
    public static Next next(String from, Set<Integer> days, int hour, int minute, Set<String> done,
                            long now, TimeZone zone, long snoozeUntil, String snoozeDate) {
        Next snooze = null;
        if (snoozeDate != null && snoozeUntil > now && !done.contains(snoozeDate))
            snooze = new Next(snoozeUntil, ALARM_FROM, snoozeDate);
        for (int offset = -1; offset <= 8; offset++) {
            Calendar c = Calendar.getInstance(zone);
            c.setTimeInMillis(now);
            c.add(Calendar.DAY_OF_MONTH, offset);
            c.set(Calendar.HOUR_OF_DAY, hour);
            c.set(Calendar.MINUTE, minute);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            String date = key(c);
            int weekday = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if (!days.contains(weekday) || date.compareTo(from) < 0 || done.contains(date)) continue;
            for (int i = 0; i < COUNT; i++) {
                long t = c.getTimeInMillis() + i * GAP;
                if (t <= now || (date.equals(snoozeDate) && t <= snoozeUntil)) continue;
                return snooze != null && snooze.at <= t ? snooze : new Next(t, i, date);
            }
        }
        return snooze;
    }
}
