package lk.polodesk.app;

import android.app.*;
import android.content.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Reminder extends BroadcastReceiver {
    // Runs daily around 9 AM
    static void schedule(Context c) {
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, 9);
        t.set(Calendar.MINUTE, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis()) t.add(Calendar.DATE, 1);
        PendingIntent p = PendingIntent.getBroadcast(c, 0, new Intent(c, Reminder.class), PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(AlarmManager.class)
                .setInexactRepeating(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), AlarmManager.INTERVAL_DAY, p);
    }

    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) { schedule(c); return; }
        if (Calendar.getInstance().get(Calendar.DAY_OF_MONTH) < 15) return;
        SharedPreferences f = c.getSharedPreferences("fees", Context.MODE_PRIVATE);
        String month = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
        if (!month.equals(f.getString("month", ""))) show(c, "Open PoloDesk to check this month's unpaid fees.");
        else if (f.getInt("count", 0) > 0) show(c, f.getInt("count", 0) + " unpaid fee(s) for " + month);
    }

    static void show(Context c, String text) {
        NotificationManager n = c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("fees", "Fee alerts", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        n.notify(1, new Notification.Builder(c, "fees")
                .setSmallIcon(R.drawable.icon).setContentTitle("PoloDesk").setContentText(text)
                .setContentIntent(open).setAutoCancel(true).build());
    }
}
