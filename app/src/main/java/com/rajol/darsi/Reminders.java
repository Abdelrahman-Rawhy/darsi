package com.rajol.darsi;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** Daily study reminder + "focus session finished" notification. Also re-arms the reminder after a reboot. */
public class Reminders extends BroadcastReceiver {
    static final String CHANNEL = "study";
    static final String ACTION_DAILY = "com.rajol.darsi.DAILY";
    static final String ACTION_FOCUS = "com.rajol.darsi.FOCUS_DONE";

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            SharedPreferences p = prefs(c);
            if (p.getBoolean("on", false)) scheduleDaily(c, p.getInt("h", 20), p.getInt("m", 0));
            return;
        }
        if (ACTION_FOCUS.equals(a)) {
            notify(c, 2, "Focus session done 🎉", "Great work. Open Darsi to collect your XP.");
        } else if (ACTION_DAILY.equals(a)) {
            notify(c, 1, "Time to study 🔥", "Your focus session and today's cards are waiting.");
            SharedPreferences p = prefs(c);
            if (p.getBoolean("on", false)) scheduleDaily(c, p.getInt("h", 20), p.getInt("m", 0)); // next day
        }
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("reminder", Context.MODE_PRIVATE); }

    static void channel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm.getNotificationChannel(CHANNEL) == null)
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    static void notify(Context c, int id, String title, String text) {
        try {
            channel(c);
            PendingIntent open = PendingIntent.getActivity(c, 0,
                    new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_notify).setColor(0xFFF2B632).setContentTitle(title).setContentText(text)
                    .setContentIntent(open).setAutoCancel(true);
            c.getSystemService(NotificationManager.class).notify(id, b.build());
        } catch (Exception ignored) {}
    }

    static PendingIntent pi(Context c, String action, int code) {
        return PendingIntent.getBroadcast(c, code, new Intent(c, Reminders.class).setAction(action),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void scheduleDaily(Context c, int h, int m) {
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, h); t.set(Calendar.MINUTE, m); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis() + 30000) t.add(Calendar.DAY_OF_MONTH, 1);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi(c, ACTION_DAILY, 1));
    }

    static void setDaily(Context c, boolean on, int h, int m) {
        prefs(c).edit().putBoolean("on", on).putInt("h", h).putInt("m", m).apply();
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pi(c, ACTION_DAILY, 1));
        if (on) scheduleDaily(c, h, m);
    }

    static void focusAt(Context c, long whenMs) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pi(c, ACTION_FOCUS, 2));
        if (whenMs > System.currentTimeMillis()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi(c, ACTION_FOCUS, 2));
    }
}
