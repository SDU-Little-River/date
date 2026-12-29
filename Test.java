package cn.dayleaf.plan;

import java.time.*;

class Test {
  static LocalDate start = LocalDate.of(2024, 1, 1), d = LocalDate.of(2024, 2, 29);
  static LocalTime time = LocalTime.of(18, 0);
  static ZoneId zone = ZoneId.of("Asia/Shanghai");

  static long stamp(LocalDate day) {
    return day.atTime(time).atZone(zone).toInstant().toEpochMilli();
  }

  static void check(boolean x) {
    if (!x) throw new AssertionError();
  }

  public static void main(String[] args) {
    check(Rule.matches(start, 4, 0, LocalDate.of(2025, 9, 28)));
    check(!Rule.matches(start, 4, 0, LocalDate.of(2025, 10, 1)));
    check(
        Rule.matches(start, 5, 3, start.plusDays(6))
            && !Rule.matches(start, 5, 3, start.plusDays(7)));
    check(
        Rule.matches(start, 6, 21, start.plusDays(7))
            && !Rule.matches(start, 6, 21, start.plusDays(8)));
    check(Rule.matches(d, 7, 0, d.plusYears(4)) && !Rule.matches(d, 7, 0, d.plusYears(1)));
    check(!Rule.matches(start, 1, 0, start.minusDays(1)));
    check(Rule.matches(start, 0, 0, start) && !Rule.matches(start, 0, 0, d));
    check(
        Rule.matches(start, 2, 10, start)
            && Rule.matches(start, 2, 10, start.plusDays(2))
            && !Rule.matches(start, 2, 10, start.plusDays(1)));
    check(Rule.matches(start, 3, 1, d) && !Rule.matches(start, 3, 1, d.minusDays(1)));
    check(Rule.matches(start, 3, 1, d.plusYears(1)));
    check(!Rule.matches(start, 3, 1L << 31, d));
    for (int y = 2000; y < 2400; y++)
      for (int m = 1; m <= 12; m++) {
        LocalDate first = LocalDate.of(y, m, 1), begin = Rule.begin(first, true);
        int rows = Rule.rows(first, true);
        LocalDate sun = Rule.begin(first, true, true);
        int count = Rule.rows(first, true, true);
        check(
            sun.getDayOfWeek() == DayOfWeek.SUNDAY
                && !sun.isAfter(first)
                && sun.plusDays(7).isAfter(first));
        check(count >= 4 && count <= 6);
        check(sun.plusWeeks(count).isAfter(first.withDayOfMonth(first.lengthOfMonth())));
        check(!sun.plusWeeks(count - 1).isAfter(first.withDayOfMonth(first.lengthOfMonth())));
        check(Rule.begin(first, false, true).equals(sun));
        check(Rule.rows(first, false, true) == 1);
        check(
            begin.getDayOfWeek() == DayOfWeek.MONDAY
                && !begin.isAfter(first)
                && begin.plusDays(7).isAfter(first));
        check(rows >= 4 && rows <= 6);
        check(begin.plusDays(rows * 7).isAfter(first.withDayOfMonth(first.lengthOfMonth())));
        check(!begin.plusDays((rows - 1) * 7).isAfter(first.withDayOfMonth(first.lengthOfMonth())));
        check(Rule.upcoming(first, 3, 1L << 31, first).size() == 3);
      }
    for (int i = 1; i <= 7; i++) {
      LocalDate day = start.plusDays(i - 1);
      check(Rule.begin(day, false).equals(start));
      check(Rule.matches(start, 2, 62, day) == (i <= 5));
      check(Rule.matches(start, 2, 192, day) == (i >= 6));
      check(Rule.upcoming(start, 2, 1L << i, start).get(0).equals(day));
    }
    check(
        Rule.upcoming(start, 2, 42, start)
            .equals(java.util.Arrays.asList(start, start.plusDays(2), start.plusDays(4))));
    check(
        Rule.upcoming(start, 3, (1L << 1) | (1L << 15) | 1, d.withDayOfMonth(1))
            .equals(java.util.Arrays.asList(d.withDayOfMonth(1), d.withDayOfMonth(15), d)));
    check(Rule.swipe(false, 4, 40, 34) && Rule.swipe(true, 4, -40, 34));
    check(!Rule.swipe(true, 0, 70, 34) && !Rule.swipe(false, 0, -70, 34));
    check(!Rule.swipe(false, 70, 42, 34) && !Rule.swipe(true, 0, -12, 34));
    check(Rule.canSwipe(false, false, true, false));
    check(Rule.canSwipe(false, false, true, true));
    check(!Rule.canSwipe(false, false, false, false));
    check(!Rule.canSwipe(false, false, false, true));
    check(!Rule.canSwipe(false, true, true, false));
    check(Rule.canSwipe(false, true, true, true));
    check(!Rule.canSwipe(true, false, true, true));
    for (int n = 0; n < Rule.durations.length; n++)
      check(Rule.durationMs(n) == 1000 * new int[] {30, 60, 120, 300}[n]);
    long now = stamp(d);
    check(Rule.nextBell("a", d, 0, 0, time, zone, now - 1, k -> false) == now);
    check(Rule.nextBell("a", d, 0, 0, time, zone, now, k -> false) == Long.MAX_VALUE);
    check(Rule.nextBell("a", d, 0, 0, time, zone, now - 1, k -> true) == Long.MAX_VALUE);
    check(
        Rule.nextBell("a", start, 1, 0, time, zone, now - 1, k -> k.equals(Rule.key("a", d)))
            == stamp(d.plusDays(1)));
    check(Rule.nextBell("a", start, 2, 42, time, zone, now, k -> false) == stamp(d.plusDays(1)));
    check(
        Rule.nextBell("a", start, 3, 1, time, zone, now, k -> false)
            == stamp(LocalDate.of(2024, 3, 31)));
    check(
        Rule.nextBell("a", start, 3, 1L << 31, time, zone, now, k -> k.endsWith("03-31"))
            == stamp(LocalDate.of(2024, 5, 31)));
    for (String id : new String[] {"one", "two"}) {
      Rule.Window w = Rule.schedule(id, start, 1, 0, time, zone, now - 1, now, k -> false);
      check(w.missed.equals(d) && w.next == stamp(d.plusDays(1)));
      check(Rule.schedule(id, start, 1, 0, time, zone, now, now + 1, k -> false).missed == null);
      check(
          Rule.schedule(id, start, 1, 0, time, zone, now - 1, now, k -> k.equals(Rule.key(id, d)))
                  .missed
              == null);
      check(
          Rule.schedule(
                  id,
                  start,
                  1,
                  0,
                  time,
                  zone,
                  now,
                  stamp(d.plusDays(1)),
                  k -> k.equals(Rule.key(id, d)))
              .missed
              .equals(d.plusDays(1)));
      check(
          Rule.schedule(id, start, 3, 1L << 31, time, zone, now - 1, now, k -> false).next
              == stamp(LocalDate.of(2024, 3, 31)));
      check(
          Rule.schedule(id, d, 0, 0, time, zone, now - 1, now + 36000000, k -> false)
              .missed
              .equals(d));
      check(
          Rule.schedule(id, d, 0, 0, time, zone, now - 1, now, k -> false).next == Long.MAX_VALUE);
    }
    System.out.println("All calendar, swipe, alarm and deadline checks passed");
  }
}
