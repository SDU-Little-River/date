package cn.dayleaf.plan;

import java.time.*;

class Rule {
  static boolean matches(LocalDate start, int type, long days, LocalDate date) {
    if (date.isBefore(start)) return false;
    switch (type) {
      case 0:
        return start.equals(date);
      case 1:
        return true;
      case 2:
        return (days & (1L << date.getDayOfWeek().getValue())) != 0;
      case 3:
        return (days & (1L << date.getDayOfMonth())) != 0
            || ((days & 1) != 0 && date.getDayOfMonth() == date.lengthOfMonth());
      case 4:
        return Holiday.work(date);
      case 5:
        return days > 0 && (date.toEpochDay() - start.toEpochDay()) % days == 0;
      case 6:
        return (date.getDayOfMonth() - 1) / 7 + 1 == days / 10
            && date.getDayOfWeek().getValue() == days % 10;
      case 7:
        return MonthDay.from(start).equals(MonthDay.from(date));
      default:
        return false;
    }
  }

  static String key(String id, LocalDate date) {
    return id + "@" + date;
  }

  static class Window {
    LocalDate missed;
    long next;
  }

  static Window schedule(
      String id,
      LocalDate start,
      int type,
      long days,
      LocalTime time,
      ZoneId zone,
      long last,
      long now,
      java.util.function.Predicate<String> completed) {
    LocalDate today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
    long next = Long.MAX_VALUE;
    LocalDate base = today.minusDays(1);
    if (start.isAfter(base)) base = start;
    LocalDate missed = null;
    for (int i = 0; i < 70; i++) {
      LocalDate d = base.plusDays(i);
      if (!Rule.matches(start, type, days, d)) continue;
      long at = d.atTime(time).atZone(zone).toInstant().toEpochMilli();
      if (at > now) {
        next = Math.min(next, at);
        break;
      }
      if (at > last && !completed.test(key(id, d))) missed = d;
    }

    Window result = new Window();
    result.next = next;
    result.missed = missed;
    return result;
  }

  static final String[] durations = {"30 秒", "1 分钟", "2 分钟", "5 分钟"};

  static int durationMs(int index) {
    return new int[] {30000, 60000, 120000, 300000}[index];
  }

  static LocalDate begin(LocalDate d, boolean month) {
    return begin(d, month, false);
  }

  static LocalDate begin(LocalDate d, boolean month, boolean sunday) {
    LocalDate first = month ? d.withDayOfMonth(1) : d;
    return first.minusDays((first.getDayOfWeek().getValue() + (sunday ? 0 : 6)) % 7);
  }

  static int rows(LocalDate d, boolean month) {
    return rows(d, month, false);
  }

  static int rows(LocalDate d, boolean month, boolean sunday) {
    if (!month) return 1;
    int offset = (int) (d.withDayOfMonth(1).toEpochDay() - begin(d, true, sunday).toEpochDay());
    return (d.lengthOfMonth() + offset + 6) / 7;
  }

  static java.util.List<LocalDate> upcoming(LocalDate start, int type, long days, LocalDate today) {
    java.util.List<LocalDate> out = new java.util.ArrayList<>();
    LocalDate from = start.isAfter(today) ? start : today;
    for (int i = 0; i < 5000 && out.size() < 3; i++) {
      LocalDate day = from.plusDays(i);
      if (matches(start, type, days, day)) out.add(day);
    }
    return out;
  }

  static long nextBell(
      String id,
      LocalDate start,
      int type,
      long days,
      LocalTime time,
      ZoneId zone,
      long now,
      java.util.function.Predicate<String> done) {
    LocalDate d = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
    if (d.isBefore(start)) d = start;
    if (type == 0 && d.isAfter(start)) return Long.MAX_VALUE;
    if ((type == 2 || type == 3 || type == 5 || type == 6) && days == 0) return Long.MAX_VALUE;
    for (int i = 0; i < 6000; i++) {
      if (matches(start, type, days, d)) {
        long at = d.atTime(time).atZone(zone).toInstant().toEpochMilli();
        if (at > now && !done.test(key(id, d))) return at;
      }
      if (type == 0) return Long.MAX_VALUE;
      d = d.plusDays(1);
    }
    return Long.MAX_VALUE;
  }

  static boolean canSwipe(boolean manage, boolean monthly, boolean atTop, boolean onCalendar) {
    return !manage && (monthly ? onCalendar : atTop);
  }

  static boolean swipe(boolean monthly, float dx, float dy, int distance) {
    return (monthly ? -dy : dy) >= distance && Math.abs(dy) > Math.abs(dx);
  }
}
