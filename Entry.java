package cn.dayleaf.plan;

import android.content.*;
import java.time.*;
import java.util.*;

class Entry {
  final SharedPreferences prefs;
  String id, title, time, bell, detail, end, pause, pauseFrom;
  LocalDate start;
  int type;
  long days;

  Entry(SharedPreferences p, String key, LocalDate fallback) {
    prefs = p;
    id = key;
    title = str("t");
    time = str("h");
    bell = str("bell");
    detail = str("n");
    start = LocalDate.parse(p.getString(id + "s", fallback.toString()));
    type = num("r");
    days = p.getLong(id + "d", 0);
    end = str("end");
    pause = str("pause");
    pauseFrom = str("pauseFrom");
  }

  String str(String k) {
    return prefs.getString(id + k, "");
  }

  int num(String k) {
    return prefs.getInt(id + k, 0);
  }

  boolean occurs(LocalDate d) {
    if (!Rule.matches(start, type, days, d)) return false;
    return (end.isEmpty() || d.toString().compareTo(end) <= 0)
        && (pause.isEmpty()
            || d.toString().compareTo(pauseFrom) < 0
            || d.toString().compareTo(pause) > 0)
        && prefs.getString(Rule.key(id, d) + "skip", "").isEmpty();
  }

  boolean overdue(LocalDate day, LocalDateTime now) {
    return !time.isEmpty() && day.atTime(LocalTime.parse(time)).isBefore(now);
  }

  String firstTime() {
    if (time.isEmpty()) return bell.isEmpty() ? "99" : bell;
    return bell.isEmpty() || time.compareTo(bell) <= 0 ? time : bell;
  }

  boolean checked(LocalDate day) {
    return prefs.getBoolean(Rule.key(id, day) + "c", false);
  }

  boolean visibleInPlanList() {
    return type != 0 || !done(start);
  }

  boolean done(LocalDate d) {
    return checked(d) || prefs.getBoolean(Rule.key(id, d) + "quota", false);
  }

  long next(LocalTime t, long now) {
    ZoneId zone = ZoneId.systemDefault();
    LocalDate d = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
    if (d.isBefore(start)) d = start;
    if (!pause.isEmpty()
        && d.toString().compareTo(pauseFrom) >= 0
        && !d.isAfter(LocalDate.parse(pause))) d = LocalDate.parse(pause).plusDays(1);
    for (int i = 0; i < 6000; i++, d = d.plusDays(1)) {
      if (type == 0 && d.isAfter(start) || !end.isEmpty() && d.toString().compareTo(end) > 0) break;
      if (occurs(d) && !done(d)) {
        long at = d.atTime(t).atZone(zone).toInstant().toEpochMilli();
        if (at > now) return at;
      }
    }
    return Long.MAX_VALUE;
  }

  static void mark(Context c, String key, boolean done) {
    SharedPreferences p = c.getSharedPreferences("plans", 0);
    String id = key.split("@")[0];
    SharedPreferences.Editor e =
        p.edit()
            .remove(key + "quota")
            .putBoolean(key + "c", done)
            .putLong(key + "stamp", done ? System.currentTimeMillis() : 0);
    if (done) {
      e.remove(key + "later");
      Bell.dismiss(key);
      Reminder.clearOne(c, key);
    }
    e.apply();
  }

  static List<Entry> all(SharedPreferences p) {
    List<Entry> a = new ArrayList<>();
    for (String id : p.getStringSet("ids", Collections.emptySet()))
      a.add(new Entry(p, id, LocalDate.now()));
    return a;
  }

  static String lunar(LocalDate d) {
    android.icu.util.ChineseCalendar c = new android.icu.util.ChineseCalendar();
    c.setTimeInMillis(d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
    int m = c.get(2), day = c.get(5);
    String digits = "十一二三四五六七八九";
    String name =
        day == 10
            ? "初十"
            : day == 20
                ? "二十"
                : day == 30
                    ? "三十"
                    : new String[] {"初", "十", "廿"}[day / 10] + digits.charAt(day % 10);
    return (c.get(android.icu.util.Calendar.IS_LEAP_MONTH) == 1 ? "闰" : "")
        + "正二三四五六七八九十冬腊".charAt(m)
        + "月"
        + name;
  }
}
