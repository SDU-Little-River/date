package cn.dayleaf.plan;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import java.time.*;
import java.util.*;

public class Reminder extends BroadcastReceiver {
  static final String CHANNEL = "deadlines";

  static boolean exact(Context c) {
    return Build.VERSION.SDK_INT < 31
        || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
  }

  static boolean enabled(Context c) {
    NotificationManager n = c.getSystemService(NotificationManager.class);
    NotificationChannel ch = n.getNotificationChannel(CHANNEL);
    return n.areNotificationsEnabled() && (ch == null || ch.getImportance() != 0);
  }

  static void clear(Context c, String id) {
    NotificationManager manager = c.getSystemService(NotificationManager.class);
    manager.cancel(id, 1);
    for (android.service.notification.StatusBarNotification item :
        manager.getActiveNotifications()) {
      String tag = item.getTag();
      if (tag != null && tag.startsWith(id + "@")) manager.cancel(tag, 1);
    }
  }

  static void clearOne(Context c, String key) {
    NotificationManager manager = c.getSystemService(NotificationManager.class);
    manager.cancel(key, 1);
    String id = key.split("@")[0];
    if (key.equals(id + "@" + c.getSharedPreferences("plans", 0).getString(id + "shown", "")))
      manager.cancel(id, 1);
  }

  static PendingIntent action(Context c, String key, String action) {
    Intent intent =
        new Intent(c, Reminder.class)
            .setData(Uri.parse("dayleaf://task/" + key))
            .setAction(action)
            .putExtra("key", key);
    return PendingIntent.getBroadcast(c, 0, intent, Bell.FLAGS);
  }

  public void onReceive(Context c, Intent i) {
    String key = i.getStringExtra("key");
    SharedPreferences p = c.getSharedPreferences("plans", 0);
    if (key != null) {
      String[] parts = key.split("@");
      Entry task = new Entry(p, parts[0], LocalDate.now());
      LocalDate day = LocalDate.parse(parts[1]);
      if (!p.getStringSet("ids", Collections.emptySet()).contains(task.id)
          || !task.occurs(day)
          || task.done(day)) {
        clearOne(c, key);
        return;
      }
      if ("done".equals(i.getAction())) Entry.mark(c, key, true);
      if ("later".equals(i.getAction()))
        p.edit().putLong(key + "later", System.currentTimeMillis() + 300000).apply();
      clearOne(c, key);
    }
    sync(c, i.getAction() == null || "dayleaf.RING".equals(i.getAction()));
  }

  static boolean quiet(SharedPreferences p) {
    String a = p.getString("quietFrom", ""), b = p.getString("quietTo", "");
    if (a.isEmpty() || b.isEmpty()) return false;
    String t = LocalTime.now().toString().substring(0, 5);
    return a.compareTo(b) < 0
        ? t.compareTo(a) >= 0 && t.compareTo(b) < 0
        : t.compareTo(a) >= 0 || t.compareTo(b) < 0;
  }

  static void notify(
      Context c, String id, LocalDate d, String title, String text, boolean actions) {
    Notification.Builder b =
        new Notification.Builder(c, CHANNEL)
            .setSmallIcon(Bell.icon(c))
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(Bell.open(c, d.toString()))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER);
    String tag = actions ? Rule.key(id, d) : id;
    if (c.getSharedPreferences("private", 0).getBoolean("lock", false)) {
      b.setContentTitle("日叶清单").setContentText("打开应用查看提醒");
      actions = false;
    }
    if (actions) {
      String key = Rule.key(id, d);
      b.addAction(
          new Notification.Action.Builder(
                  (android.graphics.drawable.Icon) null, "完成", action(c, key, "done"))
              .build());
      b.addAction(
          new Notification.Action.Builder(
                  (android.graphics.drawable.Icon) null, "5 分钟后提醒", action(c, key, "later"))
              .build());
    }
    c.getSystemService(NotificationManager.class).notify(tag, 1, b.build());
  }

  static void sync(Context c) {
    sync(c, true);
  }

  static void sync(Context c, boolean ring) {
    Bell.sync(c, ring);
    SharedPreferences p = c.getSharedPreferences("plans", 0);
    NotificationManager n = c.getSystemService(NotificationManager.class);
    n.createNotificationChannel(
        new NotificationChannel(CHANNEL, "未完成日程", NotificationManager.IMPORTANCE_HIGH));
    boolean allowed = enabled(c), silent = quiet(p);
    long now = System.currentTimeMillis();
    ZoneId zone = ZoneId.systemDefault();
    LocalDate today = LocalDate.now();
    long next = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
    SharedPreferences.Editor changes = p.edit();
    int count = 0, done = 0;
    List<Entry> all = Entry.all(p);
    for (Entry a : all) {
      String id = a.id;
      if (a.occurs(today)) {
        count++;
        if (a.done(today)) done++;
      }
      if (a.time.isEmpty()) continue;
      long last = Math.min(now, p.getLong(id + "last", now));
      Planner.Alerts alerts = new Planner.Alerts(a, zone, now, last);
      next = Math.min(next, alerts.next);
      if (allowed) {
        if (!silent)
          for (Map.Entry<LocalDate, String> alert : alerts.due.entrySet()) {
            notify(c, id, alert.getKey(), a.title + " 尚未完成", alert.getValue(), true);
          }
        changes.putLong(id + "last", now);
      }
    }
    Map<String, Entry> index = new HashMap<>();
    for (Entry a : all) index.put(a.id, a);
    for (android.service.notification.StatusBarNotification note : n.getActiveNotifications()) {
      String tag = note.getTag();
      if (tag == null || note.getId() != 1) continue;
      String[] parts = tag.split("@");
      Entry a = index.get(parts[0]);
      if (parts.length == 1 && (a == null || a.str("shown").isEmpty())) continue;
      LocalDate d = LocalDate.parse(parts.length == 1 ? a.str("shown") : parts[1]);
      if (a == null || !a.occurs(d) || a.done(d) || a.time.isEmpty()) n.cancel(tag, 1);
    }
    for (String which : new String[] {"morning", "evening"}) {
      String h = p.getString(which, "");
      if (h.isEmpty()) continue;
      long t = today.atTime(LocalTime.parse(h)).atZone(zone).toInstant().toEpochMilli();
      if (t > now) next = Math.min(next, t);
      else if (p.getLong(which + "Last", now) < t) {
        if (allowed && !silent)
          notify(
              c,
              which,
              today,
              which.equals("morning") ? "今日日程早报" : "今日日程晚报",
              "共 " + count + " 项，已完成 " + done + " 项，还剩 " + (count - done) + " 项",
              false);
        changes.putLong(which + "Last", now);
      }
    }
    long focus = p.getLong("focusUntil", 0);
    if (focus > now) next = Math.min(next, focus);
    else if (focus > 0) {
      String key = p.getString("focusKey", "");
      changes
          .remove("focusUntil")
          .putInt(key + "focus", p.getInt(key + "focus", 0) + p.getInt("focusMinutes", 25));
      if (allowed && !silent) notify(c, "focus", today, "专注结束", "休息一下吧", false);
    }
    changes.apply();
    Widgets.update(c);
    Archive.auto(c);
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent pi =
        PendingIntent.getBroadcast(
            c, 0, new Intent(c, Reminder.class), PendingIntent.FLAG_IMMUTABLE);
    if (exact(c))
      try {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        return;
      } catch (SecurityException ignored) {
      }
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
  }
}
