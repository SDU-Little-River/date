package cn.dayleaf.plan;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.util.*;

public class Main extends Activity {
  int ink = 0xff183d34,
      green = 0xff087456,
      mint = 0xffdff1e5,
      white = -1,
      gray = 0xff60756d,
      lime = 0xffcefa91,
      soft = 0xffedf1eb;
  static final String[] types = {"临时", "每天", "每周", "每月", "工作日", "间隔", "按星期", "每年"};
  static final String week = "日一二三四五六日";
  LocalDate date = LocalDate.now(), today = date;
  SharedPreferences p;
  LinearLayout body, bar;
  boolean monthly, dark;
  int contrast = -1, red = 0xffb13928, hero = 0xff153f36;
  ScrollView scroll;
  boolean manage, pendingOnly;
  final Dashboard dashboard = new Dashboard(this);

  int dp(int x) {
    return Math.round(x * getResources().getDisplayMetrics().density);
  }

  GradientDrawable bg(int color, int r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(r));
    if (dark) {
      if (color == white) g.setStroke(dp(1), 0xff43515e);
      else if (color == soft) g.setStroke(dp(1), 0xff718396);
      else if (color == mint) g.setStroke(dp(1), green);
    }
    return g;
  }

  void pad(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  LinearLayout box(boolean horizontal) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(horizontal ? 0 : 1);
    if (horizontal) l.setGravity(16);
    return l;
  }

  TextView txt(String s, int size, int color, boolean strong) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size * (p.getInt("font", 0) == 1 ? 1.14f : p.getInt("font", 0) == 2 ? .90f : 1f));
    t.setTextColor(color);
    if (strong) t.setTypeface(Typeface.DEFAULT_BOLD);
    return t;
  }

  TextView btn(String s, int fg, int fill, View.OnClickListener click) {
    TextView t = txt(s, 15, fg, true);
    t.setGravity(17);
    t.setBackground(
        new RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x287f9c91), bg(fill, 14), bg(-1, 14)));
    pad(t, 10, 10);
    t.setMinHeight(dp(44));
    t.setOnClickListener(click);
    t.setFocusable(true);
    return t;
  }

  void flex(LinearLayout l, View v) {
    l.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
  }

  void gap(LinearLayout l, int n) {
    l.addView(new Space(this), dp(n), dp(n));
  }

  String md(LocalDate d) {
    return d.getMonthValue() + "月" + d.getDayOfMonth() + "日";
  }

  void pick(LocalDate d, java.util.function.Consumer<LocalDate> cb) {
    DatePickerDialog picker =
        new DatePickerDialog(
            this,
            (v, y, m, a) -> cb.accept(LocalDate.of(y, m + 1, a)),
            d.getYear(),
            d.getMonthValue() - 1,
            d.getDayOfMonth());
    picker.setButton(-3, "回到今天", (dialog, which) -> cb.accept(LocalDate.now()));
    picker.show();
  }

  public void onCreate(Bundle b) {
    p = getSharedPreferences("plans", 0);
    secrets = getSharedPreferences("private", 0);
    int theme = p.getInt("theme", 0);
    dark = theme == 2 || theme == 0 && (getResources().getConfiguration().uiMode & 48) == 32;
    if (dark) {
      setTheme(getResources().getIdentifier("Night", "style", getPackageName()));
      ink = 0xffffffff;
      green = 0xff81ffd2;
      mint = 0xff144d41;
      white = 0xff242c36;
      gray = 0xffdce4ee;
      soft = 0xff354150;
      contrast = 0xff041912;
      red = 0xffffb2a7;
      hero = 0xff0b5547;
      lime = 0xffdeff91;
    }
    int palette = p.getInt("palette", 0);
    if (palette > 0) {
      green =
          (dark
                  ? new int[] {0, 0xffa8ceff, 0xffd9baff, 0xffffc092}
                  : new int[] {0, 0xff235bb2, 0xff7044b0, 0xff963e14})
              [palette];
      hero = new int[] {0, 0xff193b69, 0xff49316d, 0xff773718}[palette];
      mint = dark ? hero : new int[] {0, 0xffe2edff, 0xfff1e6ff, 0xffffeada}[palette];
      contrast = dark ? 0xff131521 : -1;
    }
    super.onCreate(b);
    monthly = b == null ? p.getInt("startup", 0) == 1 : b.getBoolean("month", false);
    preferences = b != null && b.getBoolean("preferences");
    pendingOnly = b != null && b.getBoolean("pendingOnly");
    stats = b != null && b.getBoolean("statistics");
    if (b != null) {
      date = LocalDate.parse(b.getString("day", date.toString()));
      manage = b.getBoolean("manage");
    }
    if (secrets.getBoolean("lock", false))
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    LinearLayout root = box(false);
    if (Build.VERSION.SDK_INT >= 35) {
      root.setOnApplyWindowInsetsListener(
          (v, i) -> {
            android.graphics.Insets a =
                i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(a.left, a.top, a.right, a.bottom);
            return i;
          });
      root.post(
          () -> {
            if (root.getWindowInsetsController() != null)
              root.getWindowInsetsController().setSystemBarsAppearance(dark ? 0 : 24, 24);
          });
    }
    scroll = new ScrollView(this);
    body = box(false);
    pad(body, 16, 12);
    scroll.addView(body);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    bar = box(true);
    pad(bar, 6, 5);
    bar.setBackgroundColor(white);
    bar.setElevation(dp(5));
    if (dark) {
      View divider = new View(this);
      divider.setBackgroundColor(0xff43515e);
      root.addView(divider, -1, dp(1));
    }
    undoBar =
        btn(
            "撤销上一步",
            green,
            mint,
            v -> {
              Undo step = undoData;
              clearUndo();
              if (step != null && step.revert(p)) change();
              else message("记录已变化，已保留最新内容");
            });
    undoBar.setVisibility(View.GONE);
    root.addView(undoBar);
    root.addView(bar);
    setContentView(root);
    if (b == null) openDate(getIntent());
    refresh();
  }

  public void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putString("day", date.toString());
    b.putBoolean("manage", manage);
    b.putBoolean("month", monthly);
    b.putBoolean("preferences", preferences);
    b.putBoolean("statistics", stats);
    b.putBoolean("pendingOnly", pendingOnly);
  }

  public void onBackPressed() {
    if (preferences || manage || stats) go(date);
    else if (monthly) toggleMonth();
    else super.onBackPressed();
  }

  void openDate(Intent i) {
    if ("dayleaf.ADD".equals(i.getAction())) {
      adding = true;
      go(today);
      i.setAction(null);
    }
    try {
      if (i.hasExtra("date")) {
        pendingOnly = false;
        date = LocalDate.parse(i.getStringExtra("date"));
        stats = false;
        manage = false;
        preferences = false;
        showCompleted = false;
        i.removeExtra("date");
      }
    } catch (Exception ignored) {
    }
  }

  public void onNewIntent(Intent i) {
    super.onNewIntent(i);
    openDate(i);
    refresh();
  }

  public void onResume() {
    super.onResume();
    roll();
    Reminder.sync(this);
    refresh();
    authenticate();
    if (adding && (unlocked || !secrets.getBoolean("lock", false))) {
      adding = false;
      quick();
    }
  }

  public void onRequestPermissionsResult(int code, String[] names, int[] results) {
    super.onRequestPermissionsResult(code, names, results);
    Reminder.sync(this);
    refresh();
  }

  void settings(boolean notifications) {
    try {
      Intent i =
          notifications
              ? new Intent("android.settings.APP_NOTIFICATION_SETTINGS")
                  .putExtra("android.provider.extra.APP_PACKAGE", getPackageName())
              : new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM")
                  .setData(android.net.Uri.parse("package:" + getPackageName()));
      startActivity(i);
    } catch (Exception e) {
      Toast.makeText(this, "请在手机设置中打开日叶清单的提醒权限", 1).show();
    }
  }

  void roll() {
    LocalDate now = LocalDate.now();
    if (!now.equals(today)) {
      if (date.equals(today)) date = now;
      today = now;
      refresh();
    }
  }

  final Runnable tick =
      new Runnable() {
        public void run() {
          roll();
          if (!preferences && !stats && p.contains("focusUntil")) {
            if (p.getLong("focusUntil", 0) <= System.currentTimeMillis()) Reminder.sync(Main.this);
            refresh();
          }
          body.postDelayed(this, 30000);
        }
      };

  public void onStart() {
    super.onStart();
    body.post(tick);
  }

  public void onStop() {
    body.removeCallbacks(tick);
    undoBar.setVisibility(View.GONE);
    if (secrets.getBoolean("lock", false)) {
      unlocked = false;
      body.removeAllViews();
      bar.setVisibility(View.GONE);
    }
    super.onStop();
  }

  void go(LocalDate d) {
    stats = false;
    manage = false;
    preferences = false;
    showCompleted = false;
    date = d;
    refresh();
    scroll.scrollTo(0, 0);
  }

  class Plan extends Entry {
    Plan(String key) {
      super(Main.this.p, key, Main.this.date);
    }

    String key() {
      return Rule.key(id, date);
    }

    boolean done() {
      return done(date);
    }

    String note() {
      return p.getString(key() + "n", "");
    }

    String label() {
      if (type == 5) return "每隔 " + days + " 天";
      if (type == 6) return "每月第 " + days / 10 + " 个周" + week.charAt((int) days % 10);
      if (type >= 4) return types[type];
      StringJoiner j = new StringJoiner("、");
      if (type >= 2)
        for (int i = 1; i <= (type == 2 ? 7 : 31); i++)
          if ((days & (1L << i)) != 0) j.add(type == 2 ? "周" + week.charAt(i) : i + "日");
      if (type == 3 && (days & 1) != 0) j.add("最后一天");
      return type == 2 ? j.toString() : types[type] + j;
    }
  }

  Set<String> ids() {
    return new HashSet<>(p.getStringSet("ids", Collections.emptySet()));
  }

  boolean preferences, showCompleted;

  void section(String title) {
    gap(body, 20);
    body.addView(txt(title, 15, green, true));
  }

  void setting(String title, String value, View.OnClickListener click) {
    gap(body, 5);
    LinearLayout row = box(true);
    row.setBackground(bg(white, 16));
    pad(row, 14, 12);
    row.setMinimumHeight(dp(52));
    flex(row, txt(title, 16, ink, true));
    TextView current = txt(value + "  ›", 15, green, true);
    current.setGravity(Gravity.END);
    current.setMaxWidth(dp(148));
    row.addView(current);
    row.setOnClickListener(click);
    row.setFocusable(true);
    body.addView(row);
  }

  void choice(String title, String key, int fallback, String... labels) {
    int index = p.getInt(key, fallback);
    setting(
        title,
        labels[index],
        v ->
            new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(
                    labels,
                    index,
                    (dialog, k) -> {
                      dialog.dismiss();
                      if (index == k) return;
                      p.edit().putInt(key, k).apply();
                      if (key.equals("theme") || key.equals("palette")) {
                        recreate();
                        return;
                      }
                      if (key.equals("startup")) monthly = k == 1;
                      if (key.equals("opacity")) Widgets.update(this);
                      if (key.equals("backup")) Archive.auto(this);
                      if (key.equals("completed")) showCompleted = false;
                      refresh();
                    })
                .setNegativeButton("取消", null)
                .show());
  }

  SharedPreferences secrets;
  boolean verifying, unlocked, adding;
  TextView toneButton;
  String toneValue = "";

  void authenticate() {
    if (verifying || unlocked || !secrets.getBoolean("lock", false)) return;
    verifying = true;
    if (Build.VERSION.SDK_INT >= 30) {
      android.hardware.biometrics.BiometricPrompt b =
          new android.hardware.biometrics.BiometricPrompt.Builder(this)
              .setTitle("解锁日叶清单")
              .setAllowedAuthenticators(
                  android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
                      | android.hardware.biometrics.BiometricManager.Authenticators
                          .DEVICE_CREDENTIAL)
              .build();
      b.authenticate(
          new CancellationSignal(),
          getMainExecutor(),
          new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
            public void onAuthenticationSucceeded(
                android.hardware.biometrics.BiometricPrompt.AuthenticationResult r) {
              unlock();
            }

            public void onAuthenticationError(int code, CharSequence reason) {
              verifying = false;
              finish();
            }
          });
    } else {
      Intent i =
          getSystemService(KeyguardManager.class).createConfirmDeviceCredentialIntent("解锁日叶清单", "");
      if (i != null) startActivityForResult(i, 40);
      else {
        verifying = false;
        finish();
      }
    }
  }

  void unlock() {
    verifying = false;
    unlocked = true;
    refresh();
    if (adding) {
      adding = false;
      quick();
    }
  }

  void clockSetting(String title, String key) {
    String value = p.getString(key, "");
    setting(
        title,
        value.isEmpty() ? "关闭" : value,
        v ->
            menu(
                title,
                new String[] {"设置时间", "关闭"},
                i -> {
                  if (i == 1) {
                    p.edit().remove(key).apply();
                    change();
                    return;
                  }
                  LocalTime t = value.isEmpty() ? LocalTime.of(8, 0) : LocalTime.parse(value);
                  new TimePickerDialog(
                          this,
                          (picker, h, m) -> {
                            p.edit()
                                .putString(key, LocalTime.of(h, m).toString())
                                .putLong(key + "Last", System.currentTimeMillis())
                                .apply();
                            requestAlerts();
                            change();
                          },
                          t.getHour(),
                          t.getMinute(),
                          true)
                      .show();
                }));
  }

  void extraSettings() {
    clockSetting("每日早报", "morning");
    clockSetting("每日晚报", "evening");
    clockSetting("免打扰开始", "quietFrom");
    clockSetting("免打扰结束", "quietTo");
    body.addView(txt("两项时间都设置后暂停普通通知，独立闹钟仍会响。", 13, gray, false));
    section("桌面与隐私");
    choice("小组件透明度", "opacity", 0, "不透明", "20%", "50%", "全透明");
    body.addView(txt("长按手机桌面添加「日叶清单」，拖动边缘改变大小。", 13, gray, false));
    boolean locked = secrets.getBoolean("lock", false);
    setting(
        "应用锁",
        locked ? "已开启" : "关闭",
        v -> {
          if (!locked && !getSystemService(KeyguardManager.class).isDeviceSecure()) {
            message("请先设置手机锁屏密码");
            return;
          }
          secrets.edit().putBoolean("lock", !locked).apply();
          if (!locked) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            unlocked = true;
          } else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
          change();
        });
    section("备份与恢复");
    setting("回收站", "查看", v -> recycle());
    choice("本机自动备份", "backup", 1, "关闭", "每天", "每周");
    setting(
        "本机快照",
        "最近 7 份",
        v -> {
          List<File> files = new ArrayList<>();
          for (int i = 0; i < 7; i++) {
            File f = Archive.file(this, i);
            if (f.exists()) files.add(f);
          }
          files.sort(Comparator.comparingLong(File::lastModified).reversed());
          if (files.isEmpty()) {
            message("尚无自动备份");
            return;
          }
          String[] names = new String[files.size()];
          for (int i = 0; i < names.length; i++)
            names[i] =
                new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
                    .format(new Date(files.get(i).lastModified()));
          menu(
              "恢复快照",
              names,
              i -> {
                try {
                  restoreData(Archive.read(new FileInputStream(files.get(i))));
                } catch (Exception ex) {
                  message("快照读取失败");
                }
              });
        });
    setting("导出完整备份", "JSON", v -> document(10));
    setting("恢复备份", "选择文件", v -> document(13));
    setting("WebDAV 同步", "手动", v -> dav());
    body.addView(txt("卸载会清除本机快照。备份文件包含备注等明文数据，请妥善保管。", 13, gray, false));
    section("日历与报表");
    setting("导出 Excel", "XLSX", v -> document(11));
    setting("导出日历", "ICS", v -> document(12));
    setting("导入日历", "ICS", v -> confirm("按事件开始时间导入为临时日程。外部重复事件只导入首条。", () -> document(14)));
    body.addView(txt("日历与报表导出范围为过去一年至未来一年，重复日程按日期展开。", 13, gray, false));
    section("使用提示");
    body.addView(
        txt("长按＋快速输入，点日程进行改期，左滑打开操作。计划页长按多选或拖动排序。工作日含中国 2004–2027 年节假日与调休。", 14, gray, false));
  }

  void document(int code) {
    boolean create = code <= 12;
    Intent i =
        new Intent(create ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE);
    i.setType(
        create
            ? new String[] {
                  "application/json",
                  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                  "text/calendar"
                }
                [code - 10]
            : "*/*");
    if (create)
      i.putExtra(
          Intent.EXTRA_TITLE, "日叶-" + today + new String[] {".json", ".xlsx", ".ics"}[code - 10]);
    startActivityForResult(i, code);
  }

  void restoreData(String data) {
    confirm(
        "用备份替换当前计划、打卡和设置？原数据将保留在本机快照中。",
        () -> {
          try {
            int slot = (p.getInt("slot", 0) + 1) % 7;
            try (FileOutputStream out = new FileOutputStream(Archive.file(this, slot))) {
              out.write(Archive.bytes(Archive.encode(p)));
            }
            Archive.restore(p, data);
            p.edit().putInt("slot", slot).putLong("savedDay", today.toEpochDay()).apply();
            Bell.dismiss("");
            getSystemService(NotificationManager.class).cancelAll();
            Reminder.sync(this, false);
            recreate();
          } catch (Exception e) {
            message("恢复失败，请检查备份文件");
          }
        });
  }

  void dav() {
    LinearLayout l = box(false);
    pad(l, 18, 12);
    EditText url = input("https://服务器/目录/dayleaf.json", secrets.getString("url", ""), true),
        user = input("账号", secrets.getString("user", ""), true),
        pass = input("应用专用密码（不保存）", "", true);
    pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    l.addView(url);
    l.addView(user);
    l.addView(pass);
    new AlertDialog.Builder(this)
        .setTitle("WebDAV · 完整快照")
        .setView(l)
        .setNegativeButton("下载", (d, i) -> transferCloud(url, user, pass, false))
        .setPositiveButton("上传", (d, i) -> transferCloud(url, user, pass, true))
        .setNeutralButton("取消", null)
        .show();
  }

  void transferCloud(EditText u, EditText name, EditText pass, boolean upload) {
    String address = u.getText().toString().trim(),
        user = name.getText().toString(),
        password = pass.getText().toString();
    confirm(
        (upload ? "上传将覆盖远端文件" : "下载后可选择恢复") + "\n" + address,
        () -> {
          secrets.edit().putString("url", address).putString("user", user).apply();
          message("正在连接…");
          new Thread(
                  () -> {
                    try {
                      String data =
                          Archive.dav(address, user, password, upload ? Archive.encode(p) : null);
                      runOnUiThread(
                          () -> {
                            if (!isDestroyed()) {
                              if (upload) message("上传完成");
                              else restoreData(data);
                            }
                          });
                    } catch (Exception e) {
                      runOnUiThread(() -> message("同步失败，请检查 HTTPS 地址、账号和权限"));
                    }
                  })
              .start();
        });
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == 40) {
      if (result == RESULT_OK) unlock();
      else finish();
      return;
    }
    if (result != RESULT_OK || data == null) return;
    if (request == 41) {
      android.net.Uri sound =
          data.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
      toneValue = sound == null ? "" : sound.toString();
      if (toneButton != null) toneButton.setText(toneValue.isEmpty() ? "默认闹钟铃声" : "已选铃声 · 点此更换");
      return;
    }
    android.net.Uri uri = data.getData();
    if (uri == null || request < 10 || request > 14) return;
    new Thread(
            () -> {
              try {
                if (request <= 12) {
                  try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                    Archive.export(p, out, request);
                  }
                  runOnUiThread(() -> message("已导出"));
                } else {
                  String text = Archive.read(getContentResolver().openInputStream(uri));
                  runOnUiThread(
                      () -> {
                        if (isDestroyed()) return;
                        if (request == 13) restoreData(text);
                        else
                          try {
                            remember();
                            int count = Archive.importIcs(p, text);
                            go(today);
                            change();
                            message("已导入 " + count + " 项");
                          } catch (Exception ex) {
                            clearUndo();
                            message("无法解析日历");
                          }
                      });
                }
              } catch (Exception e) {
                runOnUiThread(() -> message("文件操作失败，请检查格式和读写权限"));
              }
            })
        .start();
  }

  void preferencesPage() {
    LinearLayout top = box(true);
    flex(top, txt("设置", 26, ink, true));
    top.addView(btn("完成", contrast, green, v -> go(date)));
    body.addView(top);
    section("外观与日历");
    choice("外观", "theme", 0, "跟随系统", "日间模式", "夜间模式");
    choice("主题色", "palette", 0, "薄荷绿", "湖蓝", "紫藤", "橙色");
    choice("字号", "font", 0, "标准", "大号", "小号");
    choice("农历和节假日", "lunar", 0, "显示", "隐藏");
    choice("默认视图", "startup", 0, "周预览", "月预览");
    choice("每周起始日", "weekStart", 0, "周一", "周日");
    section("日程清单");
    choice("排序方式", "sort", 0, "截止时间", "优先级", "手动拖动");
    choice("已完成事项", "completed", 0, "移到底部", "默认折叠");
    choice("日历待办数", "counts", 0, "显示", "隐藏");
    section("闹钟与提醒");
    choice("最长响铃时间", "ringLength", 1, Rule.durations);
    choice("响铃时振动", "vibration", 0, "开启", "关闭");
    boolean enabled = Bell.enabled(this) && Reminder.enabled(this);
    setting("通知权限", enabled ? "已开启" : "检查通知", v -> settings(true));
    if (Build.VERSION.SDK_INT >= 31)
      setting("闹钟和提醒", Reminder.exact(this) ? "已允许" : "去开启", v -> settings(false));
    extraSettings();
    gap(body, 12);
    body.addView(txt("响铃音量可在手机的声音设置中调节。", 13, gray, false));
    gap(body, 16);
  }

  boolean stats;
  String filter = "", query = "";
  Set<String> selected = new LinkedHashSet<>();

  Undo undoData;
  TextView undoBar;
  final Runnable expireUndo = this::clearUndo;

  void clearUndo() {
    undoData = null;
    undoBar.setVisibility(View.GONE);
    undoBar.removeCallbacks(expireUndo);
  }

  void remember() {
    undoData = new Undo(p);
    undoBar.removeCallbacks(expireUndo);
    undoBar.postDelayed(expireUndo, 15000);
  }

  void finishUndo() {
    if (undoData != null && !undoData.finish(p)) clearUndo();
  }

  void change() {
    finishUndo();
    Bell.dismissAllInvalid(this);
    Reminder.sync(this);
    refresh();
  }

  void message(String m) {
    Toast.makeText(this, m, Toast.LENGTH_LONG).show();
  }

  void menu(String title, String[] list, java.util.function.IntConsumer cb) {
    new AlertDialog.Builder(this)
        .setTitle(title)
        .setItems(list, (d, i) -> cb.accept(i))
        .setNegativeButton("取消", null)
        .show();
  }

  void ask(String title, String hint, String value, java.util.function.Consumer<String> cb) {
    EditText field = input(hint, value, true);
    pad(field, 20, 14);
    new AlertDialog.Builder(this)
        .setTitle(title)
        .setView(field)
        .setPositiveButton("确定", (d, i) -> cb.accept(field.getText().toString().trim()))
        .setNegativeButton("取消", null)
        .show();
  }

  void confirm(String text, Runnable r) {
    new AlertDialog.Builder(this)
        .setMessage(text)
        .setPositiveButton("确定", (d, i) -> r.run())
        .setNegativeButton("取消", null)
        .show();
  }

  void page(int i) {
    stats = i == 3;
    preferences = i == 4;
    manage = i == 1;
    selected.clear();
    noteLimit = 30;
    query = "";
    filter = "";
    refresh();
    scroll.scrollTo(0, 0);
  }

  void nav() {
    dashboard.nav();
  }

  void quick() {
    ask(
        "快速添加",
        "例如 明天下午三点开会",
        "",
        s -> {
          if (s.isEmpty()) return;
          Plan a = new Plan(UUID.randomUUID().toString());
          a.start =
              s.startsWith("明天")
                  ? today.plusDays(1)
                  : s.startsWith("后天") ? today.plusDays(2) : s.startsWith("今天") ? today : date;
          if (s.startsWith("每天")) {
            a.type = 1;
            a.start = today;
          }
          s = s.replaceFirst("^(今天|明天|后天|每天)", "").trim();
          java.util.regex.Matcher m =
              java.util.regex.Pattern.compile(
                      "^(上午|下午|晚上|早上|中午)?([0-9]{1,2}|十[一二]?|[一二两三四五六七八九])(?:点|时|:|：)(半|[0-9]{1,2}分?)?")
                  .matcher(s);
          if (m.find()) {
            String num = m.group(2), mins = m.group(3);
            int h =
                num.matches("[0-9]+")
                    ? Integer.parseInt(num)
                    : num.startsWith("十")
                        ? 10 + (num.length() == 1 ? 0 : "零一二".indexOf(num.charAt(1)))
                        : "零一二三四五六七八九".indexOf(num.replace("两", "二"));
            int min =
                mins == null ? 0 : mins.equals("半") ? 30 : Integer.parseInt(mins.replace("分", ""));
            if (m.group(1) != null
                && Arrays.asList("下午", "晚上", "中午").contains(m.group(1))
                && h < 12) h += 12;
            if (h < 24 && min < 60) {
              a.time = LocalTime.of(h, min).toString();
              s = s.substring(m.end()).trim();
            }
          }
          a.title = s;
          editForm(null, a, 0);
        });
  }

  void search() {
    ask(
        "搜索计划和历史备注",
        "输入关键词",
        query,
        q -> {
          query = q;
          filter = "";
          manage = true;
          stats = preferences = false;
          refresh();
          scroll.scrollTo(0, 0);
        });
  }

  int noteLimit = 30;

  void history(String term) {
    List<String> notes = new ArrayList<>();
    Set<String> activeIds = ids();
    for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
      String k = e.getKey();
      if (!k.matches(".+@[0-9]{4}-[0-9]{2}-[0-9]{2}n") || e.getValue().toString().trim().isEmpty())
        continue;
      String id = k.split("@")[0];
      if (!activeIds.contains(id) || (manage && !new Plan(id).visibleInPlanList())) continue;
      String line =
          k.substring(k.length() - 11, k.length() - 1)
              + "  "
              + p.getString(id + "t", "")
              + "\n"
              + e.getValue();
      if (line.contains(term)) notes.add(line);
    }
    notes.sort(Collections.reverseOrder());
    if (!notes.isEmpty()) {
      section("历史备注 · " + notes.size());
      int shown = 0;
      for (String s : notes) {
        if (++shown > noteLimit) {
          body.addView(
              btn(
                  "查看更多备注",
                  green,
                  0,
                  v -> {
                    noteLimit += 30;
                    refresh();
                  }));
          break;
        }
        gap(body, 6);
        TextView t = txt(s, 15, ink, false);
        t.setBackground(bg(white, 14));
        pad(t, 12, 10);
        t.setOnClickListener(v -> go(LocalDate.parse(s.substring(0, 10))));
        body.addView(t);
      }
    }
  }

  void trash(Collection<String> targets) {
    remember();
    Set<String> all = ids(), bin = new HashSet<>(p.getStringSet("trash", Collections.emptySet()));
    for (String id : targets) {
      all.remove(id);
      bin.add(id);
      Bell.dismiss(id);
      Reminder.clear(this, id);
    }
    p.edit().putStringSet("ids", all).putStringSet("trash", bin).apply();
    selected.clear();
    change();
  }

  void recycle() {
    List<String> bin = new ArrayList<>(p.getStringSet("trash", Collections.emptySet()));
    if (bin.isEmpty()) {
      message("回收站为空");
      return;
    }
    String[] labels = new String[bin.size()];
    for (int j = 0; j < labels.length; j++) labels[j] = p.getString(bin.get(j) + "t", "");
    menu(
        "回收站",
        labels,
        j -> {
          String id = bin.get(j);
          menu(
              labels[j],
              new String[] {"恢复计划和记录", "永久删除"},
              k -> {
                if (k == 0) {
                  Set<String> all = ids();
                  all.add(id);
                  bin.remove(id);
                  p.edit()
                      .putStringSet("ids", all)
                      .putStringSet("trash", new HashSet<>(bin))
                      .putLong(id + "last", System.currentTimeMillis())
                      .remove(id + "at")
                      .remove(id + "snooze")
                      .remove(id + "snoozeKey")
                      .apply();
                  change();
                } else
                  confirm(
                      "永久删除这项计划和历史记录？",
                      () -> {
                        bin.remove(id);
                        SharedPreferences.Editor e =
                            p.edit().putStringSet("trash", new HashSet<>(bin));
                        for (String key : p.getAll().keySet())
                          if (key.startsWith(id)) e.remove(key);
                        e.apply();
                        clearUndo();
                        refresh();
                      });
              });
        });
  }

  void select(Plan a) {
    if (!selected.add(a.id)) selected.remove(a.id);
    refresh();
  }

  void batch() {
    menu(
        "已选 " + selected.size() + " 个计划",
        new String[] {"批量设置分类", "暂停至指定日期", "移入回收站", "取消选择"},
        i -> {
          if (i == 0) ask("分类", "分类名称", "", s -> batchWrite("cat", s));
          if (i == 1) pick(today, d -> batchWrite("pause", d.toString()));
          if (i == 2) confirm("将所选计划整组移入回收站？", () -> trash(new ArrayList<>(selected)));
          if (i == 3) {
            selected.clear();
            refresh();
          }
        });
  }

  void batchWrite(String field, String value) {
    remember();
    SharedPreferences.Editor e = p.edit();
    for (String id : selected) {
      if (field.equals("pause")) e.putString(id + "pauseFrom", today.toString());
      e.putString(id + field, value);
    }
    e.apply();
    selected.clear();
    change();
  }

  void scope(Plan a, boolean remove) {
    if (a.type == 0 || !a.occurs(date) || manage) {
      if (remove) confirm("移入回收站？", () -> trash(Collections.singleton(a.id)));
      else editForm(a, new Plan(a.id), 0);
      return;
    }
    menu(
        remove ? "删除范围" : "修改范围",
        new String[] {"仅本次", "本次及以后", "整个计划"},
        i -> {
          if (remove) {
            if (i == 2) {
              confirm("将整个计划移入回收站？", () -> trash(Collections.singleton(a.id)));
              return;
            }
            remember();
            if (i == 0) p.edit().putString(a.key() + "skip", "删除").apply();
            else p.edit().putString(a.id + "end", date.minusDays(1).toString()).apply();
            change();
            return;
          }
          Plan copy = new Plan(a.id);
          if (i != 2) copy.start = date;
          if (i == 0) {
            copy.type = 0;
            copy.days = 0;
          }
          editForm(a, copy, i == 2 ? 0 : i + 1);
        });
  }

  void edit(Plan a) {
    if (a == null) editForm(null, new Plan(UUID.randomUUID().toString()), 0);
    else scope(a, false);
  }

  void copyPlan(Plan a, LocalDate d, boolean move) {
    Plan copy = new Plan(a.id);
    copy.start = d;
    copy.type = 0;
    copy.days = 0;
    editForm(move ? a : null, copy, move ? 1 : 3);
  }

  void transfer(
      SharedPreferences.Editor e,
      String old,
      String id,
      LocalDate from,
      LocalDate to,
      boolean future) {
    for (Map.Entry<String, ?> item : p.getAll().entrySet()) {
      String k = item.getKey();
      if (!k.startsWith(old + "@") || k.length() < old.length() + 12) continue;
      String part = k.substring(old.length() + 1, old.length() + 11);
      if (future ? part.compareTo(from.toString()) < 0 : !part.equals(from.toString())) continue;
      String suffix = k.substring(old.length() + 11);
      if (!suffix.equals("later"))
        Archive.put(e, id + "@" + (future ? part : to.toString()) + suffix, item.getValue());
      e.remove(k);
    }
  }

  void actions(Plan a) {
    String[] options = {
      "编辑日程", "跳过本次", "延期到…", "复制到…", "暂停至…", "解除暂停", "放弃本次", "忽略本次", "删除…", "存为模板", "开始专注",
      "多选 / 排序"
    };
    if (manage) {
      menu(
          a.title,
          new String[] {"编辑整个计划", "复制到…", "暂停至…", "解除暂停", "删除整个计划", "存为模板", "多选"},
          j -> {
            if (j == 0) edit(a);
            if (j == 1) pick(date, d -> copyPlan(a, d, false));
            if (j == 2)
              pick(
                  today.plusDays(1),
                  d -> {
                    remember();
                    p.edit()
                        .putString(a.id + "pauseFrom", today.toString())
                        .putString(a.id + "pause", d.toString())
                        .apply();
                    change();
                  });
            if (j == 3) {
              remember();
              p.edit().putString(a.id + "pause", today.minusDays(1).toString()).apply();
              change();
            }
            if (j == 4) scope(a, true);
            if (j == 5) saveTemplate(a);
            if (j == 6) select(a);
          });
      return;
    }
    menu(
        a.title,
        options,
        i -> {
          if (i == 0) edit(a);
          if (i == 1 || i == 6 || i == 7) {
            remember();
            p.edit().putString(a.key() + "skip", options[i]).apply();
            change();
          }
          if (i == 2 || i == 3) pick(date.plusDays(1), d -> copyPlan(a, d, i == 2));
          if (i == 4)
            pick(
                today.plusDays(1),
                d -> {
                  remember();
                  p.edit()
                      .putString(a.id + "pauseFrom", today.toString())
                      .putString(a.id + "pause", d.toString())
                      .apply();
                  change();
                });
          if (i == 5) {
            remember();
            p.edit().putString(a.id + "pause", today.minusDays(1).toString()).apply();
            change();
          }
          if (i == 8) scope(a, true);
          if (i == 9) saveTemplate(a);
          if (i == 10) focus(a);
          if (i == 11) {
            page(1);
            select(a);
          }
        });
  }

  void saveTemplate(Plan a) {
    Set<String> set = new HashSet<>(p.getStringSet("templates", Collections.emptySet()));
    String id = UUID.randomUUID().toString();
    set.add(id);
    SharedPreferences.Editor e = p.edit();
    for (Map.Entry<String, ?> item : p.getAll().entrySet()) {
      String k = item.getKey();
      if (!k.startsWith(a.id)) continue;
      String field = k.substring(a.id.length());
      if (field.matches(
          "t|n|h|bell|tone|cat|color|priority|r|d|early|repeat|carry|subs|targetText|target|period|unit"))
        Archive.put(e, id + field, item.getValue());
    }
    e.putStringSet("templates", set).apply();
    message("已保存，可在计划页套用");
  }

  void templates() {
    List<String> t = new ArrayList<>(p.getStringSet("templates", Collections.emptySet()));
    if (t.isEmpty()) {
      message("长按日程，选择「存为模板」");
      return;
    }
    String[] labels = new String[t.size()];
    for (int i = 0; i < t.size(); i++) labels[i] = new Plan(t.get(i)).title;
    menu(
        "计划模板",
        labels,
        i ->
            menu(
                labels[i],
                new String[] {"使用模板", "删除模板"},
                j -> {
                  if (j == 0) {
                    Plan a = new Plan(t.get(i));
                    a.start = date;
                    editForm(null, a, 3);
                  } else {
                    String id = t.remove(i);
                    SharedPreferences.Editor e = p.edit();
                    for (String k : p.getAll().keySet()) if (k.startsWith(id)) e.remove(k);
                    e.putStringSet("templates", new HashSet<>(t)).apply();
                  }
                }));
  }

  void overdue(List<Plan> all) {
    if (!date.equals(today)) return;
    List<String> names = new ArrayList<>();
    List<Plan> tasks = new ArrayList<>();
    List<LocalDate> dates = new ArrayList<>();
    for (Plan a : all) {
      LocalDate start = a.start, stop = today.minusDays(1);
      if (!a.end.isEmpty() && LocalDate.parse(a.end).isBefore(stop)) stop = LocalDate.parse(a.end);
      if (a.type == 0) stop = start.isBefore(today) ? start : stop;
      if (a.type != 0 && a.num("carry") == 2) continue;
      for (LocalDate d = stop; !d.isBefore(start) && names.size() < 500; d = d.minusDays(1)) {
        if (!a.occurs(d)) continue;
        if (!a.done(d)) {
          names.add(d + "  " + a.title);
          tasks.add(a);
          dates.add(d);
        }
        if (a.num("carry") == 0) break;
      }
    }
    if (names.isEmpty()) return;
    gap(body, 8);
    body.addView(
        btn(
            "历史未完成  " + names.size() + "  ›",
            red,
            soft,
            v ->
                menu(
                    "未完成事项",
                    names.toArray(new String[0]),
                    i -> {
                      Plan a = tasks.get(i);
                      LocalDate d = dates.get(i);
                      String key = Rule.key(a.id, d);
                      menu(
                          names.get(i),
                          new String[] {"补打卡", "移到今天", "重新安排", "放弃", "忽略", "查看当天"},
                          j -> {
                            if (j == 0) {
                              remember();
                              Entry.mark(this, key, true);
                              change();
                            }
                            if (j == 1) {
                              go(d);
                              copyPlan(a, today, true);
                            }
                            if (j == 2)
                              pick(
                                  today,
                                  x -> {
                                    go(d);
                                    copyPlan(a, x, true);
                                  });
                            if (j == 3 || j == 4) {
                              remember();
                              p.edit().putString(key + "skip", j == 3 ? "放弃" : "忽略").apply();
                              change();
                            }
                            if (j == 5) go(d);
                          });
                    })));
  }

  String progressKey(Plan a) {
    LocalDate d = date;
    if (a.num("period") == 1) d = Rule.begin(date, false, false);
    if (a.num("period") == 2) d = date.withDayOfMonth(1);
    return a.id + "#" + d;
  }

  void mark(Plan a, boolean value) {
    remember();
    Entry.mark(this, a.key(), value);
    change();
  }

  void progress(Plan a, LinearLayout content) {
    if (manage) return;
    String key = progressKey(a);
    int target = a.num("target"), value = p.getInt(key, 0);
    if (target > 0) {
      gap(content, 6);
      content.addView(
          txt(
              new String[] {"当日", "本周", "本月"}[a.num("period")]
                  + "  "
                  + value
                  + " / "
                  + target
                  + " "
                  + a.str("unit"),
              14,
              green,
              true));
      LinearLayout line = box(true);
      for (int step : new int[] {-1, 1, 10}) {
        TextView t =
            btn(
                step > 0 ? "+" + step : "−1",
                green,
                mint,
                v -> {
                  remember();
                  int next = Math.max(0, value + step);
                  p.edit().putInt(key, next).apply();
                  if (next >= target || value >= target) {
                    Entry.mark(this, a.key(), next >= target);
                    if (a.num("period") != 0) {
                      LocalDate start = LocalDate.parse(key.split("#")[1]);
                      int length = a.num("period") == 1 ? 7 : start.lengthOfMonth();
                      SharedPreferences.Editor marks = p.edit();
                      for (int offset = 0; offset < length; offset++) {
                        LocalDate d = start.plusDays(offset);
                        if (!d.equals(date) && a.occurs(d))
                          marks.putBoolean(Rule.key(a.id, d) + "quota", next >= target);
                      }
                      marks.remove(a.key() + "quota").apply();
                    }
                  }
                  change();
                });
        pad(t, 0, 5);
        flex(line, t);
        gap(line, 3);
      }
      content.addView(line);
    }
    if (!a.str("subs").isEmpty()) {
      String[] steps = a.str("subs").split("\n");
      for (int i = 0; i < steps.length; i++) {
        String sub = a.key() + "sub" + i;
        CheckBox item = new CheckBox(this);
        item.setText(steps[i]);
        item.setTextColor(ink);
        item.setChecked(p.getBoolean(sub, false));
        item.setOnClickListener(
            v -> {
              remember();
              p.edit().putBoolean(sub, item.isChecked()).apply();
              boolean complete = true;
              for (int j = 0; j < steps.length; j++)
                complete &= p.getBoolean(a.key() + "sub" + j, false);
              Entry.mark(this, a.key(), complete);
              change();
            });
        content.addView(item);
      }
    }
    long stamp = p.getLong(a.key() + "stamp", 0);
    if (stamp > 0)
      content.addView(
          txt(
              "完成于 "
                  + Instant.ofEpochMilli(stamp)
                      .atZone(ZoneId.systemDefault())
                      .format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")),
              12,
              gray,
              false));
    int minutes = p.getInt(a.key() + "focus", 0);
    if (minutes > 0) content.addView(txt("专注 " + minutes + " 分钟", 13, green, true));
  }

  void focus(Plan a) {
    menu(
        "专注时长",
        new String[] {"15 分钟", "25 分钟", "45 分钟", "60 分钟"},
        i -> {
          int n = new int[] {15, 25, 45, 60}[i];
          p.edit()
              .putString("focusKey", a.key())
              .putLong("focusUntil", System.currentTimeMillis() + n * 60000L)
              .putInt("focusMinutes", n)
              .apply();
          requestAlerts();
          change();
        });
  }

  void requestAlerts() {
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
      requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
  }

  void statsPage() {
    calendarCard = null;
    body.addView(txt("完成统计", 26, ink, true));
    gap(body, 12);
    List<Entry> all = Entry.all(p);
    int[] total = new int[366], done = new int[366];
    LinearLayout byTask = box(false);
    int minutes = 0;
    for (Entry a : all) {
      int n = 0, c = 0, current = 0, best = 0, streak = 0;
      boolean ongoing = true;
      for (int i = 0; i < 366; i++) {
        LocalDate d = today.minusDays(i);
        if (d.isBefore(a.start)) break;
        if (!a.occurs(d)) continue;
        minutes += p.getInt(Rule.key(a.id, d) + "focus", 0);
        if (!a.checked(d) && a.done(d)) continue;
        total[i]++;
        n++;
        if (a.checked(d)) {
          done[i]++;
          c++;
          streak++;
          if (ongoing) current++;
          best = Math.max(best, streak);
        } else if (i != 0) {
          ongoing = false;
          streak = 0;
        }
      }
      if (n > 0) {
        TextView t =
            txt(
                a.title
                    + "   "
                    + (c * 100 / n)
                    + "%   "
                    + c
                    + "/"
                    + n
                    + "\n连续完成 "
                    + current
                    + " 次   最长 "
                    + best
                    + " 次",
                15,
                ink,
                true);
        pad(t, 14, 12);
        t.setBackground(bg(white, 16));
        byTask.addView(t);
        gap(byTask, 7);
      }
    }
    int[] windows = {
      1,
      (int)
              (today.toEpochDay()
                  - Rule.begin(today, false, p.getInt("weekStart", 0) == 1).toEpochDay())
          + 1,
      today.getDayOfMonth(),
      366
    };
    LinearLayout summary = box(true);
    summary.setBackground(bg(hero, 22));
    pad(summary, 8, 18);
    for (int j = 0; j < 4; j++) {
      int n = 0, c = 0;
      for (int i = 0; i < windows[j]; i++) {
        n += total[i];
        c += done[i];
      }
      TextView t =
          txt(
              new String[] {"今天", "本周", "本月", "近一年"}[j]
                  + "\n"
                  + (n == 0 ? "—" : c * 100 / n + "%")
                  + "\n"
                  + c
                  + "/"
                  + n,
              14,
              -1,
              true);
      t.setGravity(17);
      t.setLineSpacing(dp(5), 1);
      flex(summary, t);
    }
    body.addView(summary);
    int streak = 0, best = 0, current = 0;
    boolean live = true;
    for (int i = 0; i < 366; i++) {
      if (done[i] > 0) {
        streak++;
        best = Math.max(best, streak);
        if (live) current++;
      } else if (i != 0) {
        streak = 0;
        live = false;
      }
    }
    section("近一年 · 每日完成至少一项");
    body.addView(
        txt("连续 " + current + " 天    最长 " + best + " 天    专注 " + minutes + " 分钟", 14, ink, true));
    section("近 12 周完成率");
    float[] points = new float[12];
    Arrays.fill(points, -1);
    for (int j = 0; j < 12; j++) {
      int n = 0, c = 0;
      for (int i = j * 7; i < j * 7 + 7; i++) {
        n += total[i];
        c += done[i];
      }
      if (n != 0) points[11 - j] = (float) c / n;
    }
    body.addView(
        new View(this) {
          protected void onDraw(Canvas canvas) {
            Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
            pen.setStrokeWidth(dp(2));
            float h = getHeight() - dp(20);
            for (int i = 0; i < 3; i++) {
              pen.setColor(gray);
              pen.setAlpha(80);
              canvas.drawLine(0, dp(10) + i * h / 2, getWidth(), dp(10) + i * h / 2, pen);
            }
            pen.setColor(green);
            float dx = (getWidth() - dp(18)) / 11f;
            for (int j = 0; j < 12; j++)
              if (points[j] >= 0) {
                float x = dp(9) + j * dx, y = dp(10) + h * (1 - points[j]);
                canvas.drawCircle(x, y, dp(4), pen);
                if (j > 0 && points[j - 1] >= 0)
                  canvas.drawLine(x - dx, dp(10) + h * (1 - points[j - 1]), x, y, pen);
              }
          }
        },
        -1,
        dp(105));
    body.addView(txt("每 7 天一组 · 最右侧是最近 7 天", 12, gray, false));
    section("打卡热力图 · 颜色越深完成度越高");
    HorizontalScrollView heat = new HorizontalScrollView(this);
    LinearLayout weeks = box(true);
    for (int j = 52; j >= 0; j--) {
      LinearLayout col = box(false);
      for (int i = 6; i >= 0; i--) {
        int index = j * 7 + i;
        LocalDate d = today.minusDays(index);
        View dot = new View(this);
        if (index < 366) {
          dot.setBackground(
              bg(total[index] == 0 ? soft : done[index] == 0 ? 0xffbd6958 : green, 4));
          if (done[index] > 0) dot.setAlpha(.25f + .75f * done[index] / total[index]);
          dot.setContentDescription(d + " 完成 " + done[index] + "/" + total[index]);
          dot.setOnClickListener(v -> go(d));
        }
        col.addView(dot, dp(18), dp(18));
        gap(col, 3);
      }
      weeks.addView(col);
      gap(weeks, 3);
    }
    heat.addView(weeks);
    body.addView(heat);
    heat.post(() -> heat.fullScroll(View.FOCUS_RIGHT));
    body.addView(txt("红色为未完成，灰色为无计划。点方格查看当天。", 13, gray, false));
    section("各项目标 · 近一年");
    body.addView(byTask);
    history("");
  }

  void manageTools(List<Plan> all) {
    LinearLayout line = box(true);
    flex(line, btn("搜索", green, mint, v -> search()));
    gap(line, 4);
    flex(
        line,
        btn(
            "分类",
            green,
            mint,
            v -> {
              Set<String> names = new TreeSet<>();
              for (Plan a : all) if (!a.str("cat").isEmpty()) names.add(a.str("cat"));
              List<String> options = new ArrayList<>(names);
              options.add(0, "全部");
              menu(
                  "分类",
                  options.toArray(new String[0]),
                  i -> {
                    filter = i == 0 ? "" : options.get(i);
                    refresh();
                  });
            }));
    gap(line, 4);
    flex(line, btn("模板", green, mint, v -> templates()));
    body.addView(line);
    if (!query.isEmpty() || !filter.isEmpty())
      body.addView(btn("清除筛选  " + query + " " + filter, green, 0, v -> page(1)));
    if (!selected.isEmpty())
      body.addView(btn("已选 " + selected.size() + " 项 · 批量操作", contrast, green, v -> batch()));
    body.addView(txt("长按多选，拖到另一项可调整顺序", 13, gray, false));
  }

  void reorder(String from, String to) {
    List<String> order = new ArrayList<>(ids());
    order.sort(
        Comparator.comparingInt((String id) -> p.getInt(id + "rank", Integer.MAX_VALUE))
            .thenComparing(id -> p.getString(id + "t", "")));
    int index = order.indexOf(to);
    if (index < 0 || !order.remove(from)) return;
    order.add(index, from);
    remember();
    SharedPreferences.Editor e = p.edit().putInt("sort", 2);
    for (int i = 0; i < order.size(); i++) e.putInt(order.get(i) + "rank", i);
    e.apply();
    selected.clear();
    refresh();
  }

  View calendarCard;
  boolean tracking, dragging, horizontal, calendarTouch;
  Plan rowTouch;
  float originX, originY;
  android.animation.ValueAnimator slide;

  @Override
  public boolean dispatchTouchEvent(MotionEvent e) {
    int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      dragging = horizontal = false;
      rowTouch = null;
      originX = e.getRawX();
      originY = e.getRawY();
      Rect bounds = new Rect();
      int x = (int) originX, y = (int) originY;
      boolean inside =
          scroll != null && scroll.getGlobalVisibleRect(bounds) && bounds.contains(x, y);
      boolean onCalendar =
          calendarCard != null
              && calendarCard.getGlobalVisibleRect(bounds)
              && bounds.contains(x, y);
      calendarTouch = onCalendar && !manage;
      if (inside && !preferences && !stats && !manage)
        for (int i = 0; i < body.getChildCount(); i++) {
          View v = body.getChildAt(i);
          if (v.getTag() instanceof Plan
              && v.getGlobalVisibleRect(bounds)
              && bounds.contains(x, y)) {
            rowTouch = (Plan) v.getTag();
            break;
          }
        }
      tracking =
          inside
              && !preferences
              && !stats
              && !manage
              && (calendarTouch || rowTouch != null || !scroll.canScrollVertically(-1));
    } else if (tracking || dragging) {
      float dx = e.getRawX() - originX, dy = e.getRawY() - originY;
      if (e.getPointerCount() > 1 || action == MotionEvent.ACTION_CANCEL) tracking = false;
      if (tracking && !dragging && action == MotionEvent.ACTION_MOVE) {
        int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        if (Math.max(Math.abs(dx), Math.abs(dy)) > slop) {
          horizontal = Math.abs(dx) > Math.abs(dy) && (calendarTouch || rowTouch != null && dx < 0);
          if (horizontal
              || Math.abs(dy) > Math.abs(dx)
                  && Rule.canSwipe(manage, monthly, !scroll.canScrollVertically(-1), calendarTouch)
                  && (monthly ? dy < 0 : dy > 0)) {
            dragging = true;
            MotionEvent cancel = MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
          } else tracking = false;
        }
      }
      if (dragging) {
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
          boolean across = tracking && horizontal && Math.abs(dx) > dp(46);
          boolean toggle = !horizontal && tracking && Rule.swipe(monthly, dx, dy, dp(34));
          tracking = dragging = false;
          if (toggle) toggleMonth();
          if (across) {
            if (calendarTouch) {
              int n = dx < 0 ? 1 : -1;
              go(monthly ? date.plusMonths(n) : date.plusWeeks(n));
            } else if (rowTouch != null) actions(rowTouch);
          }
        }
        return true;
      }
      if (action == MotionEvent.ACTION_UP) tracking = false;
    }
    return super.dispatchTouchEvent(e);
  }

  void toggleMonth() {
    if (manage || calendarCard == null) return;
    int start = calendarCard.getHeight();
    monthly = !monthly;
    refresh();
    scroll.scrollTo(0, 0);
    View card = calendarCard;
    int width = body.getWidth() - body.getPaddingLeft() - body.getPaddingRight();
    if (width <= 0 || start == 0) return;
    card.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.UNSPECIFIED);
    int end = card.getMeasuredHeight();
    slide = android.animation.ValueAnimator.ofInt(start, end);
    slide.setDuration(220);
    slide.addUpdateListener(
        a -> {
          card.getLayoutParams().height = (int) a.getAnimatedValue();
          card.requestLayout();
        });
    slide.addListener(
        new android.animation.AnimatorListenerAdapter() {
          public void onAnimationEnd(android.animation.Animator a) {
            card.getLayoutParams().height = -2;
            card.requestLayout();
          }
        });
    slide.start();
  }

  TextView calendarLabel(String text, int size, int color, boolean bold) {
    TextView label = txt(text, size, color, bold);
    label.setGravity(Gravity.CENTER);
    label.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    label.setMaxLines(1);
    return label;
  }

  void calendar(ArrayList<Plan> all) {
    LinearLayout header = box(true);
    TextView title = txt(date.getYear() + "年" + date.getMonthValue() + "月 ▾", 22, ink, true);
    title.setOnClickListener(v -> pick(date, this::go));
    title.setGravity(16);
    title.setMinHeight(dp(46));
    flex(header, title);
    header.addView(btn("今天", green, mint, v -> go(LocalDate.now())));
    gap(header, 6);
    TextView search = btn("", ink, 0, v -> search());
    search.setContentDescription("搜索日程和备注");
    search.setCompoundDrawables(dashboard.icon("search", ink, 21), null, null, null);
    search.setMinWidth(dp(44));
    header.addView(search);
    body.addView(header);
    LinearLayout cal = box(false);
    body.addView(cal);
    calendarCard = cal;
    boolean sunday = p.getInt("weekStart", 0) == 1, counts = p.getInt("counts", 0) == 0;
    LocalDate begin = Rule.begin(date, monthly, sunday);
    String range = monthly ? "整月预览" : md(begin) + " – " + md(begin.plusDays(6));
    if (p.getInt("lunar", 0) == 0) {
      String festival = Holiday.days.get(date.toString());
      range += "   ·   农历" + Entry.lunar(date) + (festival == null ? "" : "  " + festival);
    }
    TextView subtitle = txt(range, 13, gray, false);
    pad(subtitle, 1, 4);
    cal.addView(subtitle);
    gap(cal, 8);
    LinearLayout names = box(true);
    cal.addView(names);
    for (int col = 0; col < 7; col++) {
      int i = begin.plusDays(col).getDayOfWeek().getValue();
      TextView w =
          calendarLabel(week.substring(i, i + 1), dark ? 14 : 13, i > 5 ? green : gray, true);
      flex(names, w);
    }
    int rows = Rule.rows(date, monthly, sunday);
    for (int r = 0; r < rows; r++) {
      gap(cal, 3);
      LinearLayout line = box(true);
      cal.addView(line);
      for (int j = 0; j < 7; j++) {
        LocalDate d = begin.plusDays(r * 7 + j);
        boolean sel = d.equals(date),
            now = d.equals(today),
            other = monthly && d.getMonthValue() != date.getMonthValue();
        int total = 0, done = 0;
        boolean overdue = false;
        for (Plan a : all)
          if (a.occurs(d)) {
            total++;
            if (a.done(d)) done++;
            else if (!a.time.isEmpty()
                && d.atTime(LocalTime.parse(a.time)).isBefore(LocalDateTime.now())) overdue = true;
          }
        LinearLayout cell = box(false);
        cell.setGravity(Gravity.CENTER);
        cell.setMinimumHeight(dp(48));
        GradientDrawable tile = bg(sel ? green : now ? mint : 0, 14);
        if (now && !sel) tile.setStroke(dp(1), green);
        cell.setBackground(tile);
        TextView day =
            calendarLabel(
                now ? "今" : "" + d.getDayOfMonth(),
                16,
                sel ? contrast : now ? green : ink,
                sel || now);
        cell.addView(day, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        TextView status =
            calendarLabel(
                total == 0 ? " " : done == total ? "✓" : (overdue ? "! " : "") + (total - done),
                dark ? 12 : 11,
                sel ? contrast : overdue ? red : green,
                true);
        if (counts)
          cell.addView(
              status, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (other && !now) cell.setAlpha(dark ? .76f : .42f);
        cell.setContentDescription(d + " 共" + total + "项，已完成" + done + "项");
        cell.setOnClickListener(v -> go(d));
        cell.setOnLongClickListener(
            v -> {
              go(d);
              edit(null);
              return true;
            });
        cell.setFocusable(true);
        flex(line, cell);
      }
    }
    if (monthly && counts) {
      gap(cal, 6);
      TextView legend = txt("数字为待办数     ✓ 全部完成     ! 有逾期", 12, gray, false);
      legend.setGravity(17);
      cal.addView(legend);
    }
    gap(cal, 6);
    View rule = new View(this);
    rule.setBackgroundColor(dark ? 0xff52616e : 0xffd0ddd7);
    cal.addView(rule, -1, dp(1));
    LinearLayout actions = box(true);
    cal.addView(actions);
    TextView prev =
        btn(
            monthly ? "‹ 上月" : "‹ 上周",
            green,
            0,
            v -> go(monthly ? date.minusMonths(1) : date.minusWeeks(1)));
    TextView next =
        btn(
            monthly ? "下月 ›" : "下周 ›",
            green,
            0,
            v -> go(monthly ? date.plusMonths(1) : date.plusWeeks(1)));
    TextView handle = btn(monthly ? "收起月历  ↑" : "展开月历  ↓", gray, 0, v -> toggleMonth());
    handle.setContentDescription(monthly ? "收起月历" : "展开月历");
    for (TextView action : new TextView[] {prev, handle, next}) {
      pad(action, 0, 4);
      action.setTextSize(14);
      action.setMinHeight(dp(46));
      flex(actions, action);
    }
    gap(body, 4);
  }

  void refresh() {
    if (!unlocked && secrets.getBoolean("lock", false)) {
      body.removeAllViews();
      bar.setVisibility(View.GONE);
      return;
    }
    finishUndo();
    undoBar.setVisibility(undoData != null && !preferences && !stats ? View.VISIBLE : View.GONE);
    if (slide != null && slide.isRunning()) slide.cancel();
    body.removeAllViews();
    bar.setVisibility(View.VISIBLE);
    nav();
    if (stats) {
      statsPage();
      return;
    }
    if (preferences) {
      calendarCard = null;
      preferencesPage();
      return;
    }
    long remaining = p.getLong("focusUntil", 0) - System.currentTimeMillis();
    if (remaining > 0)
      body.addView(
          btn(
              "专注中 · 剩余 " + ((remaining + 59999) / 60000) + " 分钟  ·  停止",
              green,
              mint,
              v ->
                  confirm(
                      "结束本次专注？",
                      () -> {
                        p.edit().remove("focusUntil").apply();
                        change();
                      })));
    ArrayList<Plan> plans = new ArrayList<>(), all = new ArrayList<>();
    int count = 0;
    for (String id : ids()) {
      Plan a = new Plan(id);
      if (manage && !a.visibleInPlanList()) {
        selected.remove(id);
        continue;
      }
      all.add(a);
      if (manage
          ? (filter.isEmpty() || filter.equals(a.str("cat")))
              && (a.title + a.detail + a.str("cat")).contains(query)
          : a.occurs(date)) {
        plans.add(a);
        if (a.done()) count++;
      }
    }
    int sort = p.getInt("sort", 0);
    plans.sort(
        Comparator.comparingInt((Plan a) -> !manage && a.done() ? 1 : 0)
            .thenComparingInt(
                a ->
                    sort == 2
                        ? p.getInt(a.id + "rank", Integer.MAX_VALUE)
                        : sort == 1 ? -a.num("priority") : 0)
            .thenComparing(a -> sort == 2 ? "" : a.time.isEmpty() ? "99" : a.time)
            .thenComparing(a -> a.title));
    LinearLayout h = box(true);
    if (manage) {
      flex(h, txt("全部计划", 26, ink, true));
      h.addView(btn("返回日程", green, mint, v -> go(date)));
      body.addView(h);
      gap(body, 12);
      body.addView(txt("共 " + plans.size() + " 项  ·  点击计划可编辑或删除", 14, gray, false));
      manageTools(all);
    } else {
      calendar(all);
      Planner.Agenda day = new Planner.Agenda(date, plans, LocalDateTime.now());
      dashboard.summary(day, LocalDateTime.now());
      overdue(all);
      gap(body, 8);
      dashboard.toolbar(all, day.pending.size());
    }
    boolean alarms = false, deadlines = false;
    for (Plan plan : all) {
      alarms |= !plan.bell.isEmpty();
      deadlines |= !plan.time.isEmpty();
    }
    if (alarms
        || deadlines
        || p.contains("focusUntil")
        || p.contains("morning")
        || p.contains("evening")) {
      boolean off =
          alarms && !Bell.enabled(this)
              || (deadlines
                      || p.contains("focusUntil")
                      || p.contains("morning")
                      || p.contains("evening"))
                  && !Reminder.enabled(this);
      if (off || !Reminder.exact(this)) {
        gap(body, 10);
        String label = off ? "通知已关闭 · 点击开启" : alarms ? "闹钟未启用 · 点击允许闹钟和提醒" : "提醒可能延迟 · 开启准时提醒";
        body.addView(
            btn(
                label,
                dark ? 0xffffcb89 : 0xff87511c,
                dark ? 0xff483728 : 0xffffedd4,
                v -> settings(off)));
      }
    }
    if (Bell.active != null) {
      gap(body, 8);
      body.addView(
          btn(
              "停止响铃",
              red,
              white,
              v -> {
                Bell.dismiss("");
                v.setVisibility(View.GONE);
              }));
    }
    if (manage && !query.isEmpty()) history(query);
    if (plans.isEmpty() && manage && (!query.isEmpty() || !filter.isEmpty())) {
      body.addView(btn("没有匹配的计划 · 清除筛选", green, soft, v -> page(1)));
      return;
    }
    if (plans.isEmpty()) {
      gap(body, 30);
      TextView empty = txt(manage ? "暂无待编辑的计划" : "给这一天定个小目标吧", 16, gray, false);
      empty.setGravity(17);
      body.addView(empty);
      gap(body, 12);
      body.addView(btn(manage ? "＋ 新建计划" : "＋ 添加第一项计划", green, mint, v -> edit(null)));
    }
    if (!manage && pendingOnly) {
      if (!plans.isEmpty() && count == plans.size()) {
        body.addView(
            btn(
                "没有待办 · 查看已完成",
                green,
                mint,
                v -> {
                  pendingOnly = false;
                  refresh();
                }));
      } else for (Plan a : plans) if (!a.done()) card(a);
      return;
    }
    boolean fold = !manage && count > 0 && p.getInt("completed", 0) == 1;
    for (Plan a : plans) if (!fold || !a.done()) card(a);
    if (fold) {
      gap(body, 12);
      body.addView(
          btn(
              (showCompleted ? "收起" : "展开") + "已完成事项（" + count + "）",
              green,
              mint,
              v -> {
                showCompleted = !showCompleted;
                refresh();
              }));
      if (showCompleted) for (Plan a : plans) if (a.done()) card(a);
    }
  }

  void card(Plan a) {
    gap(body, 7);
    LinearLayout c = box(true);
    c.setBackground(bg(white, 18));
    pad(c, manage ? 14 : 8, 12);
    boolean done = !manage && a.done();
    if (!manage) {
      CheckBox check = new CheckBox(this);
      check.setChecked(done);
      check.setButtonTintList(android.content.res.ColorStateList.valueOf(done ? green : gray));
      check.setContentDescription(a.title + " 完成");
      check.setOnClickListener(v -> mark(a, check.isChecked()));
      c.addView(check, dp(44), dp(48));
    }
    LinearLayout content = box(false);
    TextView title = txt(a.title, 17, done ? gray : ink, true);
    if (done) title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    content.addView(title);
    if (!a.str("cat").isEmpty() || a.num("priority") != 0) {
      TextView tag =
          txt(
              a.str("cat") + "  " + new String[] {"", "低优先", "中优先", "高优先"}[a.num("priority")],
              12,
              ink,
              true);
      GradientDrawable pill = bg(soft, 8);
      pill.setStroke(
          dp(1), new int[] {green, 0xff5395ed, 0xffed9948, 0xffaa78ed, 0xffef7474}[a.num("color")]);
      tag.setBackground(pill);
      pad(tag, 6, 3);
      content.addView(tag, -2, -2);
    }
    boolean late =
        !manage
            && !done
            && !a.time.isEmpty()
            && date.atTime(LocalTime.parse(a.time)).isBefore(LocalDateTime.now());
    gap(content, 5);
    content.addView(
        txt(
            (a.time.isEmpty()
                    ? (a.bell.isEmpty() ? "全天" : "无截止时间")
                    : a.time + (late ? " 已逾期" : " 截止"))
                + "  ·  "
                + a.label(),
            dark ? 14 : 13,
            late ? red : green,
            true));
    if (!a.bell.isEmpty() && !done) {
      int tint = dark ? 0xffffdf95 : gray;
      TextView clock = txt(a.bell + " 响铃", 13, tint, false);
      clock.setCompoundDrawables(dashboard.icon("clock", tint, 14), null, null, null);
      clock.setCompoundDrawablePadding(dp(5));
      gap(content, 3);
      content.addView(clock);
    }
    if (!manage && p.getBoolean(a.key() + "quota", false))
      content.addView(txt("本周期目标已达成", 13, gray, false));
    if (manage) content.addView(txt(a.start + (a.type == 0 ? "" : " 起"), 13, gray, false));
    if (!a.detail.isEmpty()) content.addView(txt(a.detail, 14, gray, false));
    if (!manage && !a.note().isEmpty()) {
      gap(content, 5);
      content.addView(txt("备注  " + a.note(), 14, ink, false));
    }
    progress(a, content);
    if (manage && !a.pause.isEmpty() && a.pause.compareTo(today.toString()) >= 0)
      content.addView(txt("暂停至 " + a.pause, 14, red, false));
    if (manage && !a.end.isEmpty()) content.addView(txt("结束于 " + a.end, 14, gray, false));
    if (manage) {
      TextView more = btn("更多操作", green, 0, v -> actions(a));
      more.setTextSize(13);
      pad(more, 0, 2);
      content.addView(more, -2, -2);
    }
    flex(c, content);
    gap(c, 5);
    TextView detailAction =
        btn(
            manage ? "编辑" : "备注",
            green,
            0,
            v -> {
              if (manage) edit(a);
              else note(a);
            });
    detailAction.setTextSize(13);
    pad(detailAction, 8, 4);
    detailAction.setMinWidth(dp(48));
    if (!manage) {
      detailAction.setCompoundDrawables(null, dashboard.icon("note", green, 18), null, null);
      detailAction.setCompoundDrawablePadding(dp(3));
    }
    detailAction.setContentDescription(a.title + (manage ? " 编辑" : " 备注"));
    c.addView(detailAction);
    if (selected.contains(a.id)) c.setBackground(bg(mint, 18));
    c.setOnClickListener(
        v -> {
          if (manage) {
            if (selected.isEmpty()) edit(a);
            else select(a);
          } else actions(a);
        });
    c.setOnLongClickListener(
        v -> {
          if (manage) {
            v.startDragAndDrop(
                android.content.ClipData.newPlainText("plan", a.id),
                new View.DragShadowBuilder(v),
                a.id,
                0);
          } else actions(a);
          return true;
        });
    if (manage)
      c.setOnDragListener(
          (v, event) -> {
            if (event.getAction() == DragEvent.ACTION_DRAG_STARTED)
              return event.getLocalState() instanceof String;
            if (event.getAction() == DragEvent.ACTION_DROP) {
              String from = (String) event.getLocalState();
              v.post(
                  () -> {
                    if (from.equals(a.id)) select(a);
                    else reorder(from, a.id);
                  });
            }
            return true;
          });
    c.setTag(a);
    body.addView(c);
  }

  EditText input(String hint, String val, boolean single) {
    EditText e = new EditText(this);
    e.setTextColor(ink);
    e.setHintTextColor(gray);
    e.setTextSize(16);
    e.setHint(hint);
    e.setText(val);
    e.setSingleLine(single);
    if (!single) e.setMaxLines(5);
    return e;
  }

  void note(Plan a) {
    String key = a.key() + "n", original = a.note();
    Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    dialog.setTitle("日程备注");
    LinearLayout panel = box(false);
    pad(panel, 20, 20);
    LinearLayout heading = box(true);
    LinearLayout labels = box(false);
    labels.addView(
        txt(
            md(date) + "  周" + week.charAt(date.getDayOfWeek().getValue()) + "  ·  备注",
            13,
            green,
            true));
    gap(labels, 4);
    TextView title = txt(a.title, 21, ink, true);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    labels.addView(title);
    flex(heading, labels);
    gap(heading, 8);
    EditText field = input("记录这次的进展或感想", original, false);
    TextView editPlan =
        btn(
            "编辑计划",
            green,
            0,
            v -> {
              if (!original.equals(field.getText().toString())) {
                Toast.makeText(this, "请先保存或取消备注修改", Toast.LENGTH_SHORT).show();
                return;
              }
              dialog.dismiss();
              edit(a);
            });
    editPlan.setTextSize(14);
    pad(editPlan, 4, 6);
    heading.addView(editPlan);
    panel.addView(heading);
    gap(panel, 18);
    int surface = dark ? 0xff151d27 : 0xfff3f6f5;
    field.setBackground(bg(surface, 16));
    field.setOnFocusChangeListener(
        (v, focused) -> {
          GradientDrawable outline = bg(surface, 16);
          outline.setStroke(dp(1), focused ? green : dark ? 0xff78899b : 0xffcadbd4);
          v.setBackground(outline);
        });
    field.setMinLines(4);
    field.setMaxLines(7);
    field.setGravity(Gravity.TOP | Gravity.START);
    field.setLineSpacing(dp(3), 1);
    field.setSelection(original.length());
    pad(field, 14, 14);
    panel.addView(field);
    gap(panel, 18);
    LinearLayout actions = box(true);
    flex(actions, btn("取消", ink, soft, v -> dialog.dismiss()));
    gap(actions, 12);
    flex(
        actions,
        btn(
            "保存",
            contrast,
            green,
            v -> {
              remember();
              p.edit().putString(key, field.getText().toString().trim()).apply();
              dialog.dismiss();
              refresh();
            }));
    panel.addView(actions);
    ScrollView viewport = new ScrollView(this);
    viewport.addView(panel);
    dialog.setContentView(viewport);
    Window window = dialog.getWindow();
    window.setBackgroundDrawable(bg(white, 24));
    window.setDimAmount(dark ? .48f : .32f);
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    dialog.setCanceledOnTouchOutside(false);
    dialog.show();
    int width = getWindow().getDecorView().getWidth();
    window.setLayout(Math.min(dp(460), width - dp(32)), ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  View append(LinearLayout l, View v) {
    l.addView(v);
    return v;
  }

  Spinner spinner(LinearLayout l, String title, int current, String... items) {
    gap(l, 10);
    l.addView(txt(title, 14, gray, true));
    Spinner sp = new Spinner(this);
    ArrayAdapter<String> adapter =
        new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    sp.setAdapter(adapter);
    sp.setSelection(current);
    l.addView(sp, -1, dp(46));
    return sp;
  }

  void editForm(Plan old, Plan a, int mode) {
    LocalDate source = date;
    LinearLayout form = box(false);
    pad(form, 20, 8);
    ScrollView sv = new ScrollView(this);
    sv.addView(form);
    EditText name = input("目标或日程名称", a.title, true), detail = input("计划说明（选填）", a.detail, false);
    form.addView(name);
    gap(form, 10);
    TextView dateLabel = txt("日期", 14, gray, true);
    form.addView(dateLabel);
    gap(form, 4);
    LinearLayout dateLine = box(true);
    form.addView(dateLine);
    TextView start = btn("", ink, soft, null);
    flex(dateLine, start);
    gap(dateLine, 6);
    TextView jump = btn("今天", green, mint, null);
    dateLine.addView(jump);
    gap(form, 14);
    form.addView(txt("重复方式", 14, gray, true));
    gap(form, 6);
    LinearLayout choices = box(true), grid = box(false);
    form.addView(choices);
    gap(form, 10);
    form.addView(grid);
    long[] masks = {0, 0, 0, 0, 0, 2, 11, 0};
    masks[a.type] = a.days;
    Runnable render =
        new Runnable() {
          public void run() {
            dateLabel.setText(a.type == 0 ? "日程日期" : "从这一天开始重复");
            start.setText(a.start + "  周" + week.charAt(a.start.getDayOfWeek().getValue()));
            choices.removeAllViews();
            grid.removeAllViews();
            for (int i = 0; i < 4; i++) {
              int k = i;
              boolean on = a.type == i;
              if (i != 0) gap(choices, 4);
              TextView option =
                  btn(
                      i == 0 ? "仅一次" : types[i],
                      on ? contrast : ink,
                      on ? green : soft,
                      v -> {
                        a.type = k;
                        run();
                      });
              option.setSelected(on);
              pad(option, 0, 6);
              flex(choices, option);
            }
            if (mode == 1) {
              choices.removeAllViews();
              grid.addView(txt("仅修改这一次", 14, green, true));
              return;
            }
            grid.addView(
                btn(
                    a.type >= 4 ? a.label() + " · 更换" : "更多重复方式",
                    green,
                    0,
                    v ->
                        menu(
                            "重复方式",
                            new String[] {"工作日（含中国调休）", "每隔 N 天", "每月第几个星期几", "每年"},
                            i -> {
                              Runnable renderAgain = this;
                              if (i == 1)
                                ask(
                                    "间隔天数 1–365",
                                    "例如 2",
                                    "" + masks[5],
                                    s -> {
                                      if (s.matches("[0-9]{1,3}")
                                          && Integer.parseInt(s) > 0
                                          && Integer.parseInt(s) <= 365) {
                                        a.type = 5;
                                        a.days = masks[5] = Integer.parseInt(s);
                                        renderAgain.run();
                                      } else message("请输入 1 至 365");
                                    });
                              else if (i == 2)
                                menu(
                                    "第几周",
                                    new String[] {"第一个", "第二个", "第三个", "第四个", "第五个"},
                                    j ->
                                        menu(
                                            "星期",
                                            new String[] {"一", "二", "三", "四", "五", "六", "日"},
                                            k -> {
                                              a.type = 6;
                                              a.days = masks[6] = (j + 1) * 10 + k + 1;
                                              renderAgain.run();
                                            }));
                              else {
                                a.type = i + 4;
                                a.days = 0;
                                renderAgain.run();
                              }
                            })));
            if (a.type >= 4) {
              grid.addView(
                  txt(
                      a.type == 4
                          ? "2004–2027 年含调休，其他年份按周一至周五"
                          : a.label() + " · " + md(a.start) + "起",
                      13,
                      gray,
                      false));
              return;
            }
            if (a.type < 2) {
              grid.addView(txt(a.type == 0 ? "仅安排在所选日期" : "每天重复，完成状态按天记录", 13, gray, false));
              return;
            }
            boolean weekly = a.type == 2;
            grid.addView(txt(weekly ? "每周哪几天？可多选" : "每月哪几天？可多选", 16, ink, true));
            if (weekly) {
              LinearLayout presets = box(true);
              grid.addView(presets);
              gap(grid, 6);
              for (int i = 0; i < 3; i++) {
                long value = new long[] {62, 192, 0}[i];
                TextView t =
                    btn(
                        new String[] {"周一至五", "周末", "清空"}[i],
                        green,
                        0,
                        v -> {
                          masks[2] = value;
                          run();
                        });
                pad(t, 0, 2);
                t.setTextSize(14);
                flex(presets, t);
              }
            } else {
              gap(grid, 5);
              grid.addView(txt("没有所选日期的月份会跳过。", 13, gray, false));
              gap(grid, 6);
            }
            int cols = weekly ? 4 : 7;
            for (int row = 0; row < (weekly ? 2 : 5); row++) {
              LinearLayout line = box(true);
              grid.addView(line);
              gap(grid, 4);
              for (int j = 1; j <= cols; j++) {
                if (j > 1) gap(line, 3);
                int k = row * cols + j;
                if (k > (weekly ? 7 : 31)) {
                  flex(line, new Space(Main.this));
                  continue;
                }
                long bit = 1L << k;
                boolean sel = (masks[a.type] & bit) != 0;
                String label = weekly ? "周" + week.charAt(k) : "" + k;
                TextView item =
                    btn(
                        label,
                        sel ? contrast : ink,
                        sel ? green : soft,
                        v -> {
                          masks[a.type] ^= bit;
                          run();
                        });
                item.setSelected(sel);
                item.setContentDescription(label + (weekly ? "" : "日") + (sel ? "，已选" : "，未选"));
                pad(item, 0, 4);
                flex(line, item);
              }
            }
            if (!weekly) {
              boolean end = (masks[3] & 1) != 0;
              grid.addView(
                  btn(
                      (end ? "✓  " : "") + "每月最后一天",
                      end ? contrast : green,
                      end ? green : mint,
                      v -> {
                        masks[3] ^= 1;
                        run();
                      }));
            }
            gap(grid, 8);
            long mask = masks[a.type];
            if (mask == 0) {
              grid.addView(txt("请至少选择一天", 14, red, false));
              return;
            }
            Plan summary = new Plan(a.id);
            summary.type = a.type;
            summary.days = mask;
            grid.addView(txt("已选  " + summary.label(), 14, green, true));
            StringJoiner upcoming = new StringJoiner("、");
            for (LocalDate d : Rule.upcoming(a.start, a.type, mask, today)) upcoming.add(md(d));
            grid.addView(txt("接下来  " + upcoming, 13, gray, false));
          }
        };
    java.util.function.Consumer<LocalDate> choose =
        d -> {
          a.start = d;
          render.run();
        };
    start.setOnClickListener(v -> pick(a.start, choose));
    jump.setOnClickListener(v -> choose.accept(LocalDate.now()));
    render.run();
    gap(form, 14);
    form.addView(txt("截止时间 · 未完成时通知", 14, gray, true));
    gap(form, 5);
    LinearLayout deadline = box(true);
    TextView time = btn(a.time.isEmpty() ? "设置时间" : a.time, green, mint, null);
    time.setOnClickListener(
        v -> {
          LocalTime t = a.time.isEmpty() ? LocalTime.of(18, 0) : LocalTime.parse(a.time);
          TimePickerDialog clock =
              new TimePickerDialog(
                  this,
                  (picker, h, m) -> {
                    a.time = LocalTime.of(h, m).toString();
                    time.setText(a.time);
                  },
                  t.getHour(),
                  t.getMinute(),
                  true);
          clock.setButton(-3, "定位到今天", (dialog, which) -> choose.accept(LocalDate.now()));
          clock.show();
          clock
              .getButton(-3)
              .setOnClickListener(
                  button -> {
                    choose.accept(LocalDate.now());
                    Toast.makeText(this, "开始日期已设为今天", 0).show();
                  });
        });
    flex(deadline, time);
    gap(deadline, 6);
    deadline.addView(
        btn(
            "不设置",
            gray,
            soft,
            v -> {
              a.time = "";
              time.setText("设置时间");
            }));
    form.addView(deadline);
    gap(form, 8);
    gap(form, 6);
    form.addView(txt("闹钟 · 按日程日期响铃", 14, gray, true));
    gap(form, 5);
    LinearLayout alarmRow = box(true);
    TextView bell = btn(a.bell.isEmpty() ? "设置闹钟" : a.bell, green, mint, null);
    bell.setOnClickListener(
        v -> {
          LocalTime t =
              a.bell.isEmpty() ? LocalTime.now().plusMinutes(10) : LocalTime.parse(a.bell);
          new TimePickerDialog(
                  this,
                  (picker, h, m) -> {
                    a.bell = LocalTime.of(h, m).toString();
                    bell.setText(a.bell);
                  },
                  t.getHour(),
                  t.getMinute(),
                  true)
              .show();
        });
    flex(alarmRow, bell);
    gap(alarmRow, 6);
    alarmRow.addView(
        btn(
            "关闭",
            gray,
            soft,
            v -> {
              a.bell = "";
              bell.setText("设置闹钟");
            }));
    form.addView(alarmRow);
    toneValue = a.str("tone");
    toneButton =
        btn(
            toneValue.isEmpty() ? "默认闹钟铃声" : "已选铃声 · 点此更换",
            green,
            0,
            v -> {
              Intent i =
                  new Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
                      .putExtra(
                          android.media.RingtoneManager.EXTRA_RINGTONE_TYPE,
                          android.media.RingtoneManager.TYPE_ALARM)
                      .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
              try {
                startActivityForResult(i, 41);
              } catch (Exception e) {
                message("手机未提供铃声选择器");
              }
            });
    form.addView(toneButton);
    gap(form, 5);
    form.addView(
        txt(
            "提前完成会跳过本次闹钟。响铃最长 " + Rule.durations[p.getInt("ringLength", 1)] + "，可从通知栏停止。",
            13,
            gray,
            false));
    gap(form, 8);
    form.addView(detail);

    String[] end = {mode == 1 || mode == 3 ? "" : a.end};
    TextView until = btn(end[0].isEmpty() ? "设置结束日期" : "结束于 " + end[0], green, soft, null);
    until.setOnClickListener(
        v ->
            menu(
                "结束日期",
                new String[] {"选择日期", "不设结束日期"},
                i -> {
                  if (i == 0)
                    pick(
                        a.start,
                        d -> {
                          end[0] = d.toString();
                          until.setText("结束于 " + d);
                        });
                  else {
                    end[0] = "";
                    until.setText("设置结束日期");
                  }
                }));
    if (mode != 1) form.addView(until);
    EditText cat = input("分类名称（可自定义）", a.str("cat"), true),
        adv = input("提前提醒分钟，逗号分隔，如 5,15,60", a.str("early"), true);
    EditText subs = input("子任务，每行一项", a.str("subs"), false),
        target = input("量化目标，例如 100", a.str("targetText"), true),
        unit = input("单位，例如 个、杯、分钟", a.str("unit"), true);
    LinearLayout more = box(false);
    more.setVisibility(View.GONE);
    form.addView(
        btn(
            "更多设置 · 分类、提醒、子任务和目标",
            green,
            0,
            v -> more.setVisibility(more.getVisibility() == View.GONE ? View.VISIBLE : View.GONE)));
    form.addView(more);
    more.addView(cat);
    Spinner color = spinner(more, "分类颜色", a.num("color"), "主题色", "蓝", "橙", "紫", "红"),
        priority = spinner(more, "优先级", a.num("priority"), "普通", "低", "中", "高");
    more.addView(adv);
    Spinner repeat =
        spinner(more, "截止后持续提醒（当天）", a.num("repeat"), "关闭", "每 5 分钟", "每 15 分钟", "每 30 分钟", "每小时");
    Spinner carry = spinner(more, "历史未完成事项", a.num("carry"), "仅上一次", "全部累计", "不累计");
    more.addView(subs);
    more.addView(target);
    more.addView(unit);
    Spinner period = spinner(more, "目标累计周期（按周时从周一开始）", a.num("period"), "每天", "每周", "每月");
    if (old != null && old.type != 0 && mode == 0)
      form.addView(txt("编辑会影响整组日程，原有记录按日期保留。", 13, gray, false));
    AlertDialog dlg =
        new AlertDialog.Builder(this)
            .setView(sv)
            .setTitle(old == null ? "新建计划" : "编辑计划")
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
            .create();
    if (old != null)
      dlg.setButton(-3, "删除", (DialogInterface.OnClickListener) (d, i) -> scope(old, true));
    dlg.show();
    dlg.getWindow()
        .setLayout(Math.min(getResources().getDisplayMetrics().widthPixels, dp(560)), -2);
    dlg.getWindow().setBackgroundDrawable(bg(white, 24));
    dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    dlg.getButton(-1)
        .setOnClickListener(
            v -> {
              String title = name.getText().toString().trim();
              if (title.isEmpty()) {
                name.setError("请输入名称");
                return;
              }
              if (a.type >= 2 && a.type <= 3 && masks[a.type] == 0) {
                Toast.makeText(this, "请选择重复日期", 0).show();
                return;
              }
              if (!a.bell.isEmpty()
                  && a.type == 0
                  && !a.start.atTime(LocalTime.parse(a.bell)).isAfter(LocalDateTime.now())
                  && (old == null || !old.bell.equals(a.bell) || !a.start.equals(old.start))) {
                Toast.makeText(this, "闹钟时间已过，请选择未来的日期或时间", 1).show();
                return;
              }
              if (a.type == 0) end[0] = "";
              if (!end[0].isEmpty() && end[0].compareTo(a.start.toString()) < 0) {
                message("结束日期早于开始日期");
                return;
              }
              String goal = target.getText().toString().trim(),
                  early = adv.getText().toString().trim().replace('，', ',');
              if (!goal.isEmpty() && !goal.matches("[1-9][0-9]{0,6}")) {
                message("量化目标请输入正整数");
                return;
              }
              if (!early.isEmpty() && !early.matches("[0-9]{1,4}(,[0-9]{1,4}){0,9}")) {
                message("提前提醒请用逗号分隔分钟数");
                return;
              }
              if (!early.isEmpty() && a.time.isEmpty()) {
                message("请先设置截止时间");
                return;
              }
              LocalDate first = a.start;
              while (!Rule.matches(a.start, a.type, masks[a.type], first))
                first = first.plusDays(1);
              if (!end[0].isEmpty() && first.toString().compareTo(end[0]) > 0) {
                message("所选日期范围没有执行日");
                return;
              }
              remember();
              Set<String> all = ids();
              String id = mode == 0 ? a.id : UUID.randomUUID().toString();
              all.add(id);
              SharedPreferences.Editor save = p.edit();
              if (mode == 0
                  && (a.num("period") != period.getSelectedItemPosition()
                      || !goal.equals(a.str("targetText")))) {
                for (String k : p.getAll().keySet())
                  if (k.startsWith(id + "@") && k.endsWith("quota")) save.remove(k);
              }
              if (mode == 1 || mode == 2) {
                transfer(save, a.id, id, source, a.start, mode == 2);
                if (a.num("target") > 0) {
                  String from = progressKey(a);
                  LocalDate targetDay = a.start;
                  if (a.num("period") == 1) targetDay = Rule.begin(targetDay, false, false);
                  if (a.num("period") == 2) targetDay = targetDay.withDayOfMonth(1);
                  save.putInt(id + "#" + targetDay, p.getInt(from, 0));
                }
                if (mode == 1) save.putString(Rule.key(a.id, source) + "skip", "改期");
                else save.putString(a.id + "end", source.minusDays(1).toString());
                save.remove(a.id + "at");
                Bell.dismiss(a.id);
                Reminder.clear(this, a.id);
              }
              save.putString(id + "tone", toneValue)
                  .putString(id + "end", end[0])
                  .putString(id + "cat", cat.getText().toString().trim())
                  .putInt(id + "color", color.getSelectedItemPosition())
                  .putInt(id + "priority", priority.getSelectedItemPosition())
                  .putInt(id + "carry", carry.getSelectedItemPosition())
                  .putInt(id + "repeat", repeat.getSelectedItemPosition())
                  .putString(id + "early", early)
                  .putString(id + "subs", subs.getText().toString().trim())
                  .putString(id + "unit", unit.getText().toString().trim())
                  .putString(id + "targetText", goal)
                  .putInt(id + "target", goal.isEmpty() ? 0 : Integer.parseInt(goal))
                  .putInt(id + "period", period.getSelectedItemPosition());
              save.putStringSet("ids", all)
                  .putString(id + "t", title)
                  .putString(id + "n", detail.getText().toString().trim())
                  .putString(id + "s", a.start.toString())
                  .putString(id + "h", a.time)
                  .putString(id + "bell", a.bell)
                  .remove(id + "at")
                  .remove(id + "snooze")
                  .remove(id + "snoozeKey")
                  .putInt(id + "r", a.type)
                  .putLong(id + "d", masks[a.type])
                  .putLong(id + "last", System.currentTimeMillis() - 1)
                  .apply();
              dlg.dismiss();
              Bell.dismiss(id);
              Reminder.clear(this, id);
              if (old == null || !manage)
                go(old != null && mode == 0 && new Plan(id).occurs(date) ? date : first);
              else refresh();
              if ((!a.time.isEmpty() || !a.bell.isEmpty())
                  && Build.VERSION.SDK_INT >= 33
                  && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
                requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
              Reminder.sync(this);
              refresh();
              if (!a.bell.isEmpty()) {
                long at = p.getLong(id + "at", Long.MAX_VALUE);
                String message =
                    !Bell.enabled(this)
                        ? "请允许通知以启用闹钟"
                        : !Reminder.exact(this)
                            ? "请点击首页提示，开启闹钟和提醒权限"
                            : at == Long.MAX_VALUE
                                ? "没有待响铃的日期"
                                : "下次响铃  "
                                    + Instant.ofEpochMilli(at)
                                        .atZone(ZoneId.systemDefault())
                                        .format(
                                            java.time.format.DateTimeFormatter.ofPattern(
                                                "MM月dd日 HH:mm"));
                Toast.makeText(this, message, 1).show();
              }
            });
  }
}
