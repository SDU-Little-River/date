package cn.dayleaf.plan;

import android.content.SharedPreferences;
import java.util.*;

// One user action runs synchronously on the UI thread. Capture its diff before
// scheduling reminders, which maintain their own timestamps and pending alarms.
final class Undo {
  private Map<String, ?> snapshot;
  private final Map<String, Object> before = new HashMap<>(), after = new HashMap<>();

  Undo(SharedPreferences p) {
    snapshot = p.getAll();
  }

  boolean finish(SharedPreferences p) {
    if (snapshot != null) {
      Map<String, ?> current = p.getAll();
      Set<String> keys = new HashSet<>(snapshot.keySet());
      keys.addAll(current.keySet());
      for (String key : keys) {
        Object old = snapshot.get(key), value = current.get(key);
        if (Objects.equals(old, value)) continue;
        // The scheduler recalculates these after every edit, including undo.
        if ((key.length() == 40 && key.endsWith("last"))
            || (key.length() == 38 && key.endsWith("at"))) continue;
        before.put(key, old);
        after.put(key, value);
      }
      snapshot = null;
    }
    return !before.isEmpty();
  }

  boolean revert(SharedPreferences p) {
    if (!finish(p)) return false;
    Map<String, ?> current = p.getAll();
    for (String key : after.keySet()) {
      if (!Objects.equals(current.get(key), after.get(key))) return false;
    }
    SharedPreferences.Editor editor = p.edit();
    for (String key : before.keySet()) {
      if (before.get(key) == null) editor.remove(key);
      else Archive.put(editor, key, before.get(key));
    }
    editor.apply();
    return true;
  }
}
