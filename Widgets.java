package cn.dayleaf.plan;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

public class Widgets extends AppWidgetProvider {
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    update(c);
  }

  public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
    update(c);
  }

  static int id(Context c, String name) {
    return c.getResources().getIdentifier(name, "id", c.getPackageName());
  }

  static RemoteViews layout(Context c, String name) {
    return new RemoteViews(
        c.getPackageName(), c.getResources().getIdentifier(name, "layout", c.getPackageName()));
  }

  static void update(Context c) {
    AppWidgetManager manager = AppWidgetManager.getInstance(c);
    if (manager == null) return;
    int[] ids = manager.getAppWidgetIds(new ComponentName(c, Widgets.class));
    if (ids.length == 0) return;
    SharedPreferences p = c.getSharedPreferences("plans", 0);
    boolean dark =
        p.getInt("theme", 0) == 2
            || p.getInt("theme", 0) == 0 && (c.getResources().getConfiguration().uiMode & 48) == 32;
    int fg = dark ? -1 : 0xff163829, accent = dark ? 0xff81ffd2 : 0xff087456;
    int bg =
        (new int[] {255, 204, 128, 0}[p.getInt("opacity", 0)] << 24) | (dark ? 0x242c36 : 0xf5faf7);
    LocalDate d = LocalDate.now();
    boolean locked = c.getSharedPreferences("private", 0).getBoolean("lock", false);
    List<Entry> tasks = new ArrayList<>();
    int count = 0;
    for (Entry a : Entry.all(p))
      if (a.occurs(d)) {
        count++;
        if (!a.done(d)) tasks.add(a);
      }
    tasks.sort(Comparator.comparing(a -> a.time.isEmpty() ? "99" : a.time));
    for (int instance : ids) {
      Bundle opts = manager.getAppWidgetOptions(instance);
      int height = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150);
      boolean large =
          height >= 215 && opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) >= 220;
      RemoteViews v = layout(c, "widget");
      v.setInt(id(c, "base"), "setBackgroundColor", bg);
      PendingIntent open = Bell.open(c, d.toString());
      v.setOnClickPendingIntent(id(c, "base"), open);
      v.setTextViewText(
          id(c, "summary"), locked ? "解锁日叶" : "今日  " + (count - tasks.size()) + " / " + count);
      v.setTextColor(id(c, "summary"), fg);
      v.setTextColor(id(c, "add"), accent);
      v.setOnClickPendingIntent(
          id(c, "add"),
          PendingIntent.getActivity(
              c, 32, new Intent(c, Main.class).setAction("dayleaf.ADD"), Bell.FLAGS));
      v.setProgressBar(
          id(c, "progress"), Math.max(count, 1), locked ? 0 : count - tasks.size(), false);
      v.setViewVisibility(id(c, "week"), large ? View.VISIBLE : View.GONE);
      if (large) {
        StringJoiner week = new StringJoiner("  ");
        LocalDate first = Rule.begin(d, false, p.getInt("weekStart", 0) == 1);
        for (int j = 0; j < 7; j++) {
          LocalDate day = first.plusDays(j);
          week.add(
              (day.equals(d) ? "今" : "" + Main.week.charAt(day.getDayOfWeek().getValue()))
                  + day.getDayOfMonth());
        }
        v.setTextViewText(id(c, "week"), week.toString());
        v.setTextColor(id(c, "week"), accent);
      }
      v.removeAllViews(id(c, "items"));
      int limit = Math.min(8, (height - (large ? 98 : 60)) / 40);
      if (!locked)
        for (int j = 0; j < Math.min(tasks.size(), limit); j++) {
          Entry a = tasks.get(j);
          RemoteViews row = layout(c, "widget_item");
          row.setTextColor(id(c, "task"), fg);
          row.setTextColor(id(c, "check"), accent);
          row.setTextViewText(id(c, "task"), (a.time.isEmpty() ? "" : a.time + "  ") + a.title);
          row.setOnClickPendingIntent(
              id(c, "check"), Reminder.action(c, Rule.key(a.id, d), "done"));
          row.setOnClickPendingIntent(id(c, "task"), open);
          v.addView(id(c, "items"), row);
        }
      manager.updateAppWidget(instance, v);
    }
  }
}
