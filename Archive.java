package cn.dayleaf.plan;

import android.content.*;
import android.util.AtomicFile;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

class Archive {
  static void put(SharedPreferences.Editor e, String k, Object v) {
    if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
    else if (v instanceof Integer) e.putInt(k, (Integer) v);
    else if (v instanceof Long) e.putLong(k, (Long) v);
    else if (v instanceof String) e.putString(k, (String) v);
    else if (v instanceof Set) e.putStringSet(k, new HashSet<>((Set<String>) v));
  }

  static String encode(SharedPreferences p) {
    try {
      JSONObject data = new JSONObject();
      for (Map.Entry<String, ?> item : p.getAll().entrySet()) {
        Object v = item.getValue();
        String t =
            v instanceof Long
                ? "l"
                : v instanceof Integer
                    ? "i"
                    : v instanceof Boolean ? "b" : v instanceof Set ? "a" : "s";
        data.put(
            item.getKey(),
            new JSONArray().put(t).put(v instanceof Set ? new JSONArray((Set) v) : v));
      }
      return new JSONObject().put("dayleaf", 2).put("data", data).toString();
    } catch (Exception e) {
      throw new IllegalArgumentException(e);
    }
  }

  static void restore(SharedPreferences p, String json) throws Exception {
    JSONObject root = new JSONObject(json);
    if (root.getInt("dayleaf") != 2) throw new IOException("备份版本不支持");
    JSONObject map = root.getJSONObject("data");
    Map<String, Object> values = new HashMap<>();
    Iterator<String> iter = map.keys();
    while (iter.hasNext()) {
      String k = iter.next();
      JSONArray pair = map.getJSONArray(k);
      Object value;
      switch (pair.getString(0)) {
        case "i":
          value = pair.getInt(1);
          break;
        case "l":
          value = pair.getLong(1);
          break;
        case "b":
          value = pair.getBoolean(1);
          break;
        case "s":
          value = pair.getString(1);
          break;
        case "a":
          Set<String> set = new HashSet<>();
          JSONArray array = pair.getJSONArray(1);
          for (int i = 0; i < array.length(); i++) set.add(array.getString(i));
          value = set;
          break;
        default:
          throw new IOException("备份字段格式错误");
      }
      if (k.matches(".*@[0-9]{4}-[0-9]{2}-[0-9]{2}(c|sub[0-9]+)") && !(value instanceof Boolean))
        throw new IOException();
      if (k.matches(".*@[0-9]{4}-[0-9]{2}-[0-9]{2}(n|skip)") && !(value instanceof String))
        throw new IOException();
      if (k.matches(
              ".*@(.*)(stamp|later)|[0-9a-f-]{36}(last|at|snooze)|focusUntil|morningLast|eveningLast|savedDay")
          && !(value instanceof Long)) throw new IOException();
      if (k.matches(".*@[0-9-]{10}quota") && !(value instanceof Boolean)) throw new IOException();
      if (k.matches(".*(#[0-9-]{10}|@[0-9-]{10}focus)|[0-9a-f-]{36}(target|rank)|focusMinutes|slot")
          && !(value instanceof Integer)) throw new IOException();
      if (k.equals("focusKey") && !(value instanceof String)) throw new IOException();
      values.put(k, value);
    }
    for (String group : new String[] {"ids", "trash", "templates"}) {
      for (String id : (Set<String>) values.getOrDefault(group, Collections.emptySet())) {
        UUID.fromString(id);
        if (!group.equals("templates")) LocalDate.parse((String) values.get(id + "s"));
        for (String suffix :
            new String[] {
              "t",
              "n",
              "cat",
              "early",
              "subs",
              "unit",
              "h",
              "bell",
              "end",
              "pause",
              "pauseFrom",
              "shown",
              "snoozeKey",
              "tone",
              "targetText"
            }) {
          String s = (String) values.getOrDefault(id + suffix, "");
          if (!s.isEmpty() && Arrays.asList("end", "pause", "pauseFrom", "shown").contains(suffix))
            LocalDate.parse(s);
          if (suffix.equals("snoozeKey") && !s.isEmpty()) {
            if (!s.startsWith(id + "@")) throw new IOException("闹钟记录无效");
            LocalDate.parse(s.substring(id.length() + 1));
          }
          if (!s.isEmpty() && (suffix.equals("h") || suffix.equals("bell"))) LocalTime.parse(s);
          if (suffix.equals("tone") && !s.isEmpty() && !s.startsWith("content://"))
            throw new IOException("铃声地址无效");
        }
        int r = (int) values.getOrDefault(id + "r", 0);
        long days = (long) values.getOrDefault(id + "d", 0L);
        if (r < 0
            || r > 7
            || r == 2 && (days & 254L) == 0
            || r == 3 && (days & 0xffffffffL) == 0
            || r == 5 && (days < 1 || days > 365)
            || r == 6 && (days / 10 < 1 || days / 10 > 5 || days % 10 < 1 || days % 10 > 7))
          throw new IOException("重复规则无效");
        bounds(
            values,
            id,
            new String[] {"color", "priority", "period", "repeat", "carry"},
            new int[] {4, 3, 2, 4, 2});
      }
    }
    bounds(
        values,
        "",
        new String[] {
          "theme",
          "palette",
          "font",
          "startup",
          "weekStart",
          "sort",
          "completed",
          "counts",
          "lunar",
          "opacity",
          "vibration",
          "ringLength",
          "backup"
        },
        new int[] {2, 3, 2, 1, 1, 2, 1, 1, 1, 3, 1, 3, 2});
    for (String k : new String[] {"morning", "evening", "quietFrom", "quietTo"})
      if (values.containsKey(k) && !"".equals(values.get(k)))
        LocalTime.parse((String) values.get(k));
    SharedPreferences.Editor edit = p.edit().clear();
    for (Map.Entry<String, Object> v : values.entrySet()) put(edit, v.getKey(), v.getValue());
    edit.apply();
  }

  static void bounds(Map<String, Object> values, String prefix, String[] fields, int[] max)
      throws IOException {
    for (int i = 0; i < fields.length; i++) {
      int n = (int) values.getOrDefault(prefix + fields[i], 0);
      if (n < 0 || n > max[i]) throw new IOException("备份设置无效");
    }
  }

  static File file(Context c, int i) {
    return new File(c.getFilesDir(), "dayleaf-" + i + ".json");
  }

  static void auto(Context c) {
    SharedPreferences p = c.getSharedPreferences("plans", 0);
    int n = p.getInt("backup", 1);
    if (n == 0) return;
    long day = LocalDate.now().toEpochDay();
    if (day - p.getLong("savedDay", 0) < (n == 1 ? 1 : 7)) return;
    int slot = (p.getInt("slot", 0) + 1) % 7;
    AtomicFile f = new AtomicFile(file(c, slot));
    FileOutputStream out = null;
    try {
      out = f.startWrite();
      out.write(bytes(encode(p)));
      f.finishWrite(out);
      p.edit().putLong("savedDay", day).putInt("slot", slot).apply();
    } catch (Exception ex) {
      if (out != null) f.failWrite(out);
    }
  }

  static byte[] bytes(String s) {
    return s.getBytes(StandardCharsets.UTF_8);
  }

  static String read(InputStream input) throws Exception {
    try (InputStream in = input;
        ByteArrayOutputStream data = new ByteArrayOutputStream()) {
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) != -1) {
        if (data.size() + n > 33554432) throw new IOException("文件超过 32 MB");
        data.write(chunk, 0, n);
      }
      return data.toString("UTF-8");
    }
  }

  static String dav(String address, String user, String pass, String upload) throws Exception {
    URL url = new URL(address);
    if (!url.getProtocol().equals("https") || url.getUserInfo() != null || url.getHost().isEmpty())
      throw new IOException("请输入 HTTPS 文件地址");
    HttpsURLConnection con = (HttpsURLConnection) url.openConnection();
    con.setConnectTimeout(15000);
    con.setReadTimeout(25000);
    con.setInstanceFollowRedirects(false);
    con.setRequestProperty(
        "Authorization",
        "Basic "
            + android.util.Base64.encodeToString(
                bytes(user + ":" + pass), android.util.Base64.NO_WRAP));
    try {
      if (upload != null) {
        con.setRequestMethod("PUT");
        con.setDoOutput(true);
        con.setRequestProperty("Content-Type", "application/json");
        try (OutputStream out = con.getOutputStream()) {
          out.write(bytes(upload));
        }
      }
      int status = con.getResponseCode();
      if (status < 200 || status >= 300) throw new IOException("WebDAV HTTP " + status);
      return upload == null ? read(con.getInputStream()) : "";
    } finally {
      con.disconnect();
    }
  }

  static String escape(String s) {
    return s.replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r", "")
        .replace("\n", "\\n");
  }

  static String xml(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  static void part(ZipOutputStream zip, String path, String s) throws IOException {
    zip.putNextEntry(new ZipEntry(path));
    zip.write(bytes(s));
    zip.closeEntry();
  }

  static void sheet(OutputStream out, String rows) throws Exception {
    try (ZipOutputStream zip = new ZipOutputStream(out)) {
      String ns = "http://schemas.openxmlformats.org/",
          rel = ns + "officeDocument/2006/relationships";
      String start =
          "<Relationships xmlns='"
              + ns
              + "package/2006/relationships'><Relationship Id='rId1' Type='"
              + rel;
      String xml = ns + "spreadsheetml/2006/main";
      String mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.";
      part(
          zip,
          "[Content_Types].xml",
          "<Types xmlns='"
              + ns
              + "package/2006/content-types'><Default Extension='rels'"
              + " ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Override"
              + " PartName='/xl/workbook.xml' ContentType='"
              + mime
              + "sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='"
              + mime
              + "worksheet+xml'/></Types>");
      part(
          zip,
          "_rels/.rels",
          start + "/officeDocument' Target='xl/workbook.xml'/></Relationships>");
      part(
          zip,
          "xl/_rels/workbook.xml.rels",
          start + "/worksheet' Target='worksheets/sheet1.xml'/></Relationships>");
      part(
          zip,
          "xl/workbook.xml",
          "<workbook xmlns='"
              + xml
              + "' xmlns:r='"
              + rel
              + "'><sheets><sheet name='日叶清单' sheetId='1' r:id='rId1'/></sheets></workbook>");
      part(
          zip,
          "xl/worksheets/sheet1.xml",
          "<worksheet xmlns='"
              + xml
              + "'><cols><col min='1' max='8' width='24' customWidth='1'/></cols><sheetData>"
              + rows
              + "</sheetData></worksheet>");
    }
  }

  static void row(StringBuilder s, String... cells) {
    s.append("<row>");
    for (String v : cells)
      s.append("<c t='inlineStr'><is><t>").append(xml(v)).append("</t></is></c>");
    s.append("</row>");
  }

  static void export(SharedPreferences p, OutputStream out, int kind) throws Exception {
    if (kind == 10) {
      out.write(bytes(encode(p)));
      return;
    }
    boolean ics = kind == 12;
    StringBuilder s = new StringBuilder();
    if (ics) s.append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//DayLeaf//CN\r\n");
    else row(s, "日期", "计划", "分类", "截止", "状态", "完成时间", "备注", "专注分钟");
    List<Entry> all = Entry.all(p);
    LocalDate now = LocalDate.now();
    for (LocalDate d = now.minusYears(1); !d.isAfter(now.plusYears(1)); d = d.plusDays(1))
      for (Entry a : all) {
        if (!a.occurs(d)) continue;
        String k = Rule.key(a.id, d), note = p.getString(k + "n", "");
        long t = p.getLong(k + "stamp", 0);
        if (ics) {
          String day = d.format(DateTimeFormatter.BASIC_ISO_DATE);
          s.append("BEGIN:VEVENT\r\nUID:")
              .append(a.id)
              .append("-")
              .append(day)
              .append("@dayleaf\r\nDTSTAMP:")
              .append(
                  LocalDateTime.now(ZoneOffset.UTC)
                      .format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")))
              .append("\r\nDTSTART");
          s.append(
              a.time.isEmpty()
                  ? ";VALUE=DATE:" + day
                  : ":" + day + "T" + a.time.replace(":", "") + "00");
          s.append("\r\nSUMMARY:")
              .append(escape(a.title))
              .append("\r\nDESCRIPTION:")
              .append(escape(a.detail + "\n" + note))
              .append("\r\nEND:VEVENT\r\n");
        } else
          row(
              s,
              d.toString(),
              a.title,
              a.str("cat"),
              a.time,
              a.done(d) ? "已完成" : "待办",
              t == 0
                  ? ""
                  : Instant.ofEpochMilli(t)
                      .atZone(ZoneId.systemDefault())
                      .toLocalDateTime()
                      .toString(),
              note,
              "" + p.getInt(k + "focus", 0));
      }
    if (ics) out.write(bytes(s + "END:VCALENDAR\r\n"));
    else sheet(out, s.toString());
  }

  static String field(String item, String name) {
    for (String line : item.split("\n"))
      if (line.startsWith(name + ":") || line.startsWith(name + ";"))
        return line.substring(line.indexOf(':') + 1).trim();
    return "";
  }

  static int importIcs(SharedPreferences p, String data) {
    SharedPreferences.Editor e = p.edit();
    Set<String> ids = new HashSet<>(p.getStringSet("ids", Collections.emptySet()));
    int count = 0;
    for (String block : data.replace("\r", "").replaceAll("\n[ \t]", "").split("BEGIN:VEVENT")) {
      if (!block.contains("END:VEVENT")) continue;
      String event = block.split("END:VEVENT")[0],
          date = field(event, "DTSTART"),
          title = field(event, "SUMMARY");
      if (date.length() < 8 || title.isEmpty()) continue;
      LocalDate d = LocalDate.parse(date.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE);
      String h = "";
      if (date.length() >= 13) {
        LocalTime time =
            LocalTime.of(
                Integer.parseInt(date.substring(9, 11)), Integer.parseInt(date.substring(11, 13)));
        ZoneId zone = date.endsWith("Z") ? ZoneOffset.UTC : ZoneId.systemDefault();
        java.util.regex.Matcher z =
            java.util.regex.Pattern.compile("DTSTART;[^:]*TZID=([^;:\\n]+)").matcher(event);
        if (z.find()) zone = ZoneId.of(z.group(1));
        ZonedDateTime local =
            d.atTime(time).atZone(zone).withZoneSameInstant(ZoneId.systemDefault());
        d = local.toLocalDate();
        h = local.toLocalTime().toString();
      }
      String id = UUID.randomUUID().toString();
      ids.add(id);
      count++;
      e.putString(id + "s", d.toString())
          .putString(id + "t", title.replace("\\,", ","))
          .putString(id + "n", field(event, "DESCRIPTION").replace("\\n", "\n"))
          .putString(id + "h", h)
          .putLong(id + "last", System.currentTimeMillis());
    }
    e.putStringSet("ids", ids).apply();
    return count;
  }
}
