package com.savior.getuplah;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** The red full screen that shows over the lock screen. */
public class AlarmActivity extends Activity {
    private static final int RED = 0xffd92f27;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(RED);
        getWindow().setNavigationBarColor(RED);

        final String id = getIntent().getStringExtra("id"), date = getIntent().getStringExtra("date");
        JSONObject h = Nag.habit(this, id);
        if (h == null) { finish(); return; }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(RED);
        root.setPadding(dp(24), dp(96), dp(24), dp(40));
        root.addView(text("GET UP LAH!", 40, true));
        root.addView(text(h.optString("name") + " · " + clock(h.optString("time")), 20, false));
        root.addView(text("You said " + said(h.optJSONArray("days")) + ". It's "
                + new SimpleDateFormat("EEEE", Locale.US).format(Calendar.getInstance().getTime()) + ".", 16, false));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        root.addView(button("I did it", true, v -> { Nag.done(this, id, date); finish(); }));
        root.addView(button("Give me 10 min", false, v -> { Nag.snooze(this, id, date); finish(); }));
        setContentView(root);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        recreate();
    }

    private static String clock(String time) {
        String[] t = time.split(":");
        int h = Integer.parseInt(t[0]);
        return (h % 12 == 0 ? 12 : h % 12) + ":" + t[1] + (h < 12 ? " AM" : " PM");
    }

    private static String said(JSONArray days) {
        String[] names = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        if (days == null || days.length() == 7) return "every day";
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < days.length(); i++) s.append(i == 0 ? "" : ", ").append(names[days.optInt(i)]);
        return s.toString();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, dp(6));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView button(String s, boolean solid, View.OnClickListener on) {
        TextView b = text(s, 18, true);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        if (solid) { bg.setColor(Color.WHITE); b.setTextColor(0xffc01f1a); }
        else { bg.setColor(Color.TRANSPARENT); bg.setStroke(dp(1), Color.WHITE); }
        b.setBackground(bg);
        b.setPadding(0, dp(18), 0, dp(18));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        b.setLayoutParams(p);
        b.setOnClickListener(on);
        return b;
    }
}
