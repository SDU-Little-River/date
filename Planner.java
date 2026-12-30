package cn.dayleaf.plan;

import java.time.*;
import java.util.*;

final class Planner {
  private Planner() {}

  static final class Agenda {
    final LocalDate date;
    final List<Entry> pending = new ArrayList<>();
    int completed, late;

    Agenda(LocalDate date, List<? extends Entry> entries, LocalDateTime now) {
      this.date = date;
      for (Entry a : entries) {
        if (!a.occurs(date)) continue;
        if (a.done(date)) {
          completed++;
          continue;
        }
        if (a.overdue(date, now)) late++;
        pending.add(a);
      }
      pending.sort(Comparator.comparing((Entry a) -> a.firstTime()).thenComparing(a -> a.title));
    }

    int total() {
      return completed + pending.size();
    }

    String next(LocalDateTime now) {
      String earliest = null;
      for (Entry a : pending) {
        for (String t : new String[] {a.time, a.bell}) {
          if (t.isEmpty() || date.atTime(LocalTime.parse(t)).isBefore(now)) continue;
          String line = t + "  " + a.title;
          if (earliest == null || line.compareTo(earliest) < 0) earliest = line;
        }
      }
      return earliest;
    }
  }

  // Keep simultaneous alerts for different dates independent, including early reminders.
  static final class Alerts {
    final Map<LocalDate, String> due = new LinkedHashMap<>();
    long next = Long.MAX_VALUE;

    Alerts(Entry a, ZoneId zone, long now, long last) {
      if (a.time.isEmpty()) return;
      LocalDate today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
      LocalTime time = LocalTime.parse(a.time);
      int interval = new int[] {0, 5, 15, 30, 60}[a.num("repeat")] * 60000;
      List<Long> offsets = new ArrayList<>();
      offsets.add(0L);
      for (String token : a.str("early").split(","))
        if (token.matches("[0-9]{1,4}")) offsets.add(Long.parseLong(token) * 60000L);
      for (int i = -1; i <= 8; i++) {
        LocalDate day = today.plusDays(i);
        if (!a.occurs(day) || a.done(day)) continue;
        long deadline = day.atTime(time).atZone(zone).toInstant().toEpochMilli();
        long later = a.prefs.getLong(Rule.key(a.id, day) + "later", 0);
        if (later > now) {
          next = Math.min(next, later);
          continue;
        }
        long recent = later;
        for (long offset : offsets) {
          long at = deadline - offset;
          if (at > now) next = Math.min(next, at);
          else recent = Math.max(recent, at);
        }
        if (i == 0 && interval > 0 && now >= deadline) {
          long t = deadline + (now - deadline) / interval * interval;
          recent = Math.max(recent, t);
          next = Math.min(next, t + interval);
        }
        if (recent > last && now - recent < 86400000L)
          due.put(day, (now < deadline ? "即将截止" : "已到截止时间") + " · " + day + " " + a.time);
      }
    }
  }
}
