package cn.dayleaf.plan;

import android.content.SharedPreferences;
import java.time.*;
import java.util.*;

public class PlannerTest {
  static void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
  }

  public static void main(String[] args) throws Exception {
    SharedPreferences p = ArchiveTest.memory();
    String id = UUID.randomUUID().toString();
    ZoneId zone = ZoneId.of("Asia/Shanghai");
    LocalDate d = LocalDate.of(2026, 12, 31);
    LocalDateTime noon = d.atTime(12, 0);
    long now = noon.atZone(zone).toInstant().toEpochMilli();
    String key = Rule.key(id, d);
    p.edit()
        .putStringSet("ids", Collections.singleton(id))
        .putString(id + "t", "日结")
        .putString(id + "s", d.toString())
        .putInt(id + "r", 1)
        .putString(id + "h", "12:00")
        .putString(id + "bell", "10:00")
        .putString(id + "early", "1440,10")
        .apply();
    Entry e = new Entry(p, id, d);
    Planner.Alerts alerts = new Planner.Alerts(e, zone, now, now - 1);
    check(alerts.due.size() == 2 && alerts.due.containsKey(d.plusDays(1)), "today and tomorrow");
    check(new Planner.Alerts(e, zone, now, now).due.isEmpty(), "no duplicates");
    p.edit().putLong(key + "later", now + 300000).apply();
    alerts = new Planner.Alerts(e, zone, now, now - 1);
    check(
        alerts.next == now + 300000 && alerts.due.size() == 1 && !alerts.due.containsKey(d),
        "snooze only one occurrence");
    check(new Planner.Alerts(e, zone, now + 300000, now).due.containsKey(d), "snooze trigger");
    List<Entry> all = Collections.singletonList(e);
    Planner.Agenda day = new Planner.Agenda(d, all, noon.minusHours(1));
    check(day.next(noon.minusHours(1)).equals("12:00  日结"), "skip elapsed alarm");
    check(new Planner.Agenda(d, all, noon.plusMinutes(1)).late == 1, "overdue");
    p.edit().putBoolean(key + "quota", true).apply();
    check(e.done(d) && !e.checked(d), "quota is not an actual check-in");
    check(new Planner.Agenda(d, all, noon).pending.isEmpty(), "quota satisfied");
    check(
        !new Planner.Alerts(e, zone, now + 300000, now).due.containsKey(d), "done cancels snooze");
    p.edit().putString(Rule.key(id, d.plusDays(1)) + "skip", "skip").apply();
    check(new Planner.Agenda(d.plusDays(1), all, noon).total() == 0, "skip in agenda");
    Undo step = new Undo(p);
    p.edit().putBoolean(key + "c", true).remove(key + "quota").apply();
    step.finish(p);
    p.edit().putString("external", "widget").apply();
    check(
        step.revert(p)
            && e.done(d)
            && !e.checked(d)
            && "widget".equals(p.getString("external", "")),
        "undo isolated");
    step = new Undo(p);
    p.edit().putString(key + "n", "first").apply();
    step.finish(p);
    p.edit().putString(key + "n", "changed").apply();
    check(!step.revert(p) && p.getString(key + "n", "").equals("changed"), "conflict protection");
    step = new Undo(p);
    p.edit().putString(id + "t", "edited").putLong(id + "last", 123L).apply();
    step.finish(p);
    p.edit().putLong(id + "last", 124L).apply();
    check(
        step.revert(p)
            && p.getLong(id + "last", 0) == 124L
            && p.getString(id + "t", "").equals("日结"),
        "scheduler timestamps");
    String original = Archive.encode(p);
    p.edit().putString(id + "snoozeKey", "bad").apply();
    String bad = Archive.encode(p);
    Archive.restore(p, original);
    try {
      Archive.restore(p, bad);
      throw new AssertionError("bad snooze accepted");
    } catch (java.io.IOException expected) {
    }
    check(!p.getAll().containsKey(id + "snoozeKey"), "bad restore not applied");
    System.out.println("Agenda, alerts, quota, undo and backup guard OK");
  }
}
