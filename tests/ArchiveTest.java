package cn.dayleaf.plan;

import android.content.SharedPreferences;
import java.io.*;
import java.lang.reflect.*;
import java.time.*;
import java.util.*;

class ArchiveTest {
  static SharedPreferences memory() {
    Map<String, Object> values = new HashMap<>();
    ClassLoader loader = ArchiveTest.class.getClassLoader();
    return (SharedPreferences)
        Proxy.newProxyInstance(
            loader,
            new Class[] {SharedPreferences.class},
            (proxy, m, a) -> {
              if (m.getName().equals("getAll")) return new HashMap<>(values);
              if (m.getName().equals("edit"))
                return Proxy.newProxyInstance(
                    loader,
                    new Class[] {SharedPreferences.Editor.class},
                    (e, method, args) -> {
                      if (method.getName().equals("clear")) values.clear();
                      else if (method.getName().equals("remove")) values.remove(args[0]);
                      else if (method.getName().startsWith("put"))
                        values.put((String) args[0], args[1]);
                      return e;
                    });
              return values.getOrDefault(a[0], a[1]);
            });
  }

  public static void main(String[] args) throws Exception {
    SharedPreferences a = memory(), b = memory();
    String id = UUID.randomUUID().toString();
    LocalDate now = LocalDate.now();
    String k = Rule.key(id, now);
    a.edit()
        .putStringSet("ids", Collections.singleton(id))
        .putString(id + "s", now.toString())
        .putInt(id + "r", 0)
        .putLong(id + "d", 0L)
        .putString(id + "t", "读书 & 写作")
        .putString(id + "h", "08:15")
        .putString(k + "n", "测试 <备注>")
        .putBoolean(k + "c", true)
        .putLong(k + "stamp", 1234567890123L)
        .apply();
    Entry once = new Entry(a, id, now.plusDays(3));
    if (once.visibleInPlanList() || !once.done(now)) throw new Error("completed one-off");
    a.edit().putBoolean(k + "c", false).apply();
    if (!once.visibleInPlanList()) throw new Error("reopened one-off");
    a.edit().putBoolean(k + "c", true).putInt(id + "r", 1).apply();
    if (!new Entry(a, id, now).visibleInPlanList()) throw new Error("recurring plan hidden");
    a.edit().putInt(id + "r", 0).apply();
    Archive.restore(b, Archive.encode(a));
    if (!a.getAll().equals(b.getAll())) throw new Error("restore");
    try {
      Archive.restore(b, "{}");
      throw new Error("invalid");
    } catch (Exception expected) {
    }
    if (!a.getAll().equals(b.getAll())) throw new Error("destructive restore");
    Archive.export(b, new FileOutputStream(args[0]), 11);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Archive.export(b, out, 12);
    SharedPreferences c = memory();
    if (Archive.importIcs(c, out.toString("UTF-8")) != 1) throw new Error("ICS");
    Entry task = Entry.all(c).get(0);
    if (!task.title.equals("读书 & 写作") || !task.time.equals("08:15") || !task.occurs(now))
      throw new Error("fields");
    a.edit()
        .putInt(id + "r", 1)
        .putString(id + "end", now.plusDays(2).toString())
        .putString(Rule.key(id, now.plusDays(1)) + "skip", "跳过")
        .apply();
    Entry e = new Entry(a, id, now);
    if (e.occurs(now.plusDays(1)) || !e.occurs(now.plusDays(2)) || e.occurs(now.plusDays(3)))
      throw new Error("scope");
    long expected =
        now.plusDays(2).atTime(8, 15).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    if (e.next(LocalTime.of(8, 15), System.currentTimeMillis()) != expected)
      throw new Error("next alarm");
    a.edit()
        .putString(id + "pauseFrom", now.plusDays(1).toString())
        .putString(id + "pause", now.plusDays(3).toString())
        .apply();
    Entry paused = new Entry(a, id, now);
    if (!paused.occurs(now) || paused.occurs(now.plusDays(2))) throw new Error("pause");
    a.edit()
        .putStringSet("templates", Collections.singleton(UUID.randomUUID().toString()))
        .putString(id + "cat", "学习")
        .putInt(id + "color", 2)
        .putInt(id + "priority", 3)
        .putLong(id + "at", Long.MAX_VALUE)
        .apply();
    Archive.restore(b, Archive.encode(a));
    if (!a.getAll().equals(b.getAll())) throw new Error("v2 backup");
    System.out.println("Archive, ICS and skipped occurrences OK");
  }
}
