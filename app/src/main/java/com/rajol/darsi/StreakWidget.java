package com.rajol.darsi;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Home screen widget: streak + today's daily minimum. The app sends the numbers with Bridge.widget(). */
public class StreakWidget extends AppWidgetProvider {
    static final String PREFS = "darsi_widget";

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static void save(Context c, String day, int streak, int q, int minQ, int min, int minMin, boolean met) {
        c.getSharedPreferences(PREFS, 0).edit()
                .putString("day", day).putInt("streak", streak).putInt("q", q).putInt("minQ", minQ)
                .putInt("min", min).putInt("minMin", minMin).putBoolean("met", met).apply();
        refresh(c);
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, StreakWidget.class));
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static RemoteViews views(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        boolean isToday = today.equals(p.getString("day", ""));
        int streak = p.getInt("streak", 0), minQ = p.getInt("minQ", 10), minMin = p.getInt("minMin", 15);
        int q = isToday ? p.getInt("q", 0) : 0, min = isToday ? p.getInt("min", 0) : 0;
        boolean met = isToday && p.getBoolean("met", false);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_streak);
        v.setTextViewText(R.id.wStreak, String.valueOf(streak));
        v.setTextViewText(R.id.wLabel, streak == 1 ? "day streak" : "day streak");
        v.setTextViewText(R.id.wToday, met ? "Minimum done ✓" : q + "/" + minQ + " q · " + min + "/" + minMin + " min");
        v.setInt(R.id.wToday, "setBackgroundResource", met ? R.drawable.widget_pill_done : R.drawable.widget_pill);
        int pct = met ? 100 : Math.min(100, Math.max(q * 100 / Math.max(1, minQ), min * 100 / Math.max(1, minMin)));
        v.setProgressBar(R.id.wBar, 100, pct, false);
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        v.setOnClickPendingIntent(R.id.wRoot, PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }
}
