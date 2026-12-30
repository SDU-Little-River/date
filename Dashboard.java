package cn.dayleaf.plan;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.List;

final class Dashboard {
  final Main m;

  Dashboard(Main activity) {
    m = activity;
  }

  Drawable icon(String name, int tint, int size) {
    Drawable d =
        m.getDrawable(m.getResources().getIdentifier("ic_" + name, "drawable", m.getPackageName()))
            .mutate();
    d.setTint(tint);
    d.setBounds(0, 0, m.dp(size), m.dp(size));
    return d;
  }

  void nav() {
    m.bar.removeAllViews();
    int active = m.stats ? 3 : m.preferences ? 4 : m.manage ? 1 : 0;
    String[] names = {"日程", "计划", "新建", "统计", "设置"};
    String[] symbols = {"agenda", "plans", "add", "stats", "settings"};
    for (int i = 0; i < 5; i++) {
      int k = i;
      if (i == 2) {
        ImageButton plus = new ImageButton(m);
        plus.setImageDrawable(icon("add", m.contrast, 24));
        plus.setBackground(m.bg(m.green, 17));
        plus.setContentDescription("新建，长按快捷添加");
        plus.setOnClickListener(v -> m.edit(null));
        plus.setOnLongClickListener(
            v -> {
              m.quick();
              return true;
            });
        m.bar.addView(plus, m.dp(52), m.dp(46));
        continue;
      }
      int color = i == active ? m.green : m.gray;
      TextView item = m.btn(names[i], color, 0, v -> m.page(k));
      item.setSelected(i == active);
      m.pad(item, 0, 3);
      item.setTextSize(12);
      item.setMinHeight(m.dp(50));
      item.setCompoundDrawables(null, icon(symbols[i], color, 21), null, null);
      item.setCompoundDrawablePadding(m.dp(2));
      m.flex(m.bar, item);
    }
  }

  void summary(Planner.Agenda day, LocalDateTime now) {
    LinearLayout card = m.box(true);
    card.setBackground(m.bg(m.hero, 22));
    m.pad(card, 17, 15);
    int pct = day.total() == 0 ? 0 : Math.round(100f * day.completed / day.total());
    FrameLayout ring = new FrameLayout(m);
    View arcs =
        new View(m) {
          final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);

          protected void onDraw(Canvas c) {
            float inset = m.dp(4);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeWidth(m.dp(5));
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setColor(0x3dffffff);
            c.drawArc(inset, inset, getWidth() - inset, getHeight() - inset, 0, 360, false, pen);
            if (pct > 0) {
              pen.setColor(m.lime);
              c.drawArc(
                  inset,
                  inset,
                  getWidth() - inset,
                  getHeight() - inset,
                  -90,
                  3.6f * pct,
                  false,
                  pen);
            }
          }
        };
    ring.addView(arcs, -1, -1);
    TextView percent = m.txt(day.total() == 0 ? "—" : pct + "%", 16, -1, true);
    percent.setAutoSizeTextTypeUniformWithConfiguration(
        10, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    percent.setGravity(Gravity.CENTER);
    m.pad(percent, 8, 0);
    ring.addView(percent, -1, -1);
    LinearLayout copy = m.box(false);
    String heading =
        day.date.equals(m.today)
            ? "今日进度"
            : m.md(day.date) + "  周" + Main.week.charAt(day.date.getDayOfWeek().getValue());
    copy.addView(m.txt(heading + "   " + day.completed + " / " + day.total(), 17, -1, true));
    m.gap(copy, 5);
    String line = day.next(now);
    String detail =
        day.total() == 0
            ? "还没有安排"
            : day.pending.isEmpty()
                ? "今天的安排已完成"
                : day.late > 0
                    ? day.late + " 项逾期  ·  " + day.pending.size() + " 项待办"
                    : line == null ? "还有 " + day.pending.size() + " 项待办" : "接下来  " + line;
    if (!day.date.equals(m.today) && day.total() > 0 && day.pending.isEmpty()) detail = "全部完成";
    TextView status = m.txt(detail, 14, m.lime, false);
    status.setMaxLines(2);
    status.setEllipsize(TextUtils.TruncateAt.END);
    copy.addView(status);
    m.flex(card, copy);
    m.gap(card, 10);
    card.addView(ring, m.dp(64), m.dp(64));
    m.body.addView(card);
  }

  void toolbar(List<Main.Plan> all, int pending) {
    LinearLayout row = m.box(true);
    m.flex(row, m.txt("当天日程", 17, m.ink, true));
    TextView toggle =
        m.btn(
            m.pendingOnly ? "待办 " + pending + " ✓" : "仅看待办",
            m.pendingOnly ? m.green : m.gray,
            m.pendingOnly ? m.mint : 0,
            v -> {
              m.pendingOnly = !m.pendingOnly;
              m.refresh();
            });
    toggle.setSelected(m.pendingOnly);
    toggle.setTextSize(13);
    m.pad(toggle, 8, 4);
    row.addView(toggle);
    TextView week = m.btn("未来 7 天 ›", m.green, 0, v -> upcoming(all));
    m.pad(week, 6, 4);
    week.setTextSize(14);
    row.addView(week);
    m.body.addView(row);
  }

  void upcoming(List<Main.Plan> all) {
    Dialog sheet = new Dialog(m);
    sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout wrap = m.box(false);
    m.pad(wrap, 18, 14);
    LinearLayout top = m.box(true);
    m.flex(top, m.txt("未来 7 天", 22, m.ink, true));
    top.addView(m.btn("关闭", m.green, 0, v -> sheet.dismiss()));
    wrap.addView(top);
    LocalDateTime now = LocalDateTime.now();
    LocalDate first = now.toLocalDate();
    ScrollView list = new ScrollView(m);
    LinearLayout rows = m.box(false);
    list.addView(rows);
    for (int i = 0; i < 7; i++) {
      LocalDate d = first.plusDays(i);
      Planner.Agenda day = new Planner.Agenda(d, all, now);
      String label =
          (i == 0 ? "今天  " : i == 1 ? "明天  " : "")
              + m.md(d)
              + " 周"
              + Main.week.charAt(d.getDayOfWeek().getValue());
      View.OnClickListener jump =
          v -> {
            sheet.dismiss();
            m.pendingOnly = false;
            m.go(d);
          };
      m.gap(rows, 10);
      LinearLayout header = m.box(true);
      m.pad(header, 12, 10);
      header.setBackground(m.bg(m.soft, 12));
      m.flex(header, m.txt(label, 15, m.ink, true));
      header.addView(
          m.txt(
              day.pending.isEmpty()
                  ? (day.completed > 0 ? "全部完成" : "无安排")
                  : day.pending.size() + " 项待办  ›",
              13,
              m.green,
              true));
      header.setOnClickListener(jump);
      header.setMinimumHeight(m.dp(44));
      rows.addView(header);
      for (Entry a : day.pending) {
        LinearLayout item = m.box(true);
        m.pad(item, 10, 10);
        boolean late = a.overdue(d, now);
        String time = a.firstTime();
        String prefix =
            time.equals("99") ? "全天" : time.equals(a.bell) ? "响铃 " + time : "截止 " + time;
        item.addView(
            m.txt(late ? "逾期 " + a.time : prefix, 13, late ? m.red : m.gray, true), m.dp(92), -2);
        m.flex(item, m.txt(a.title, 15, m.ink, false));
        item.setOnClickListener(jump);
        item.setMinimumHeight(m.dp(46));
        rows.addView(item);
      }
    }
    wrap.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    sheet.setContentView(wrap);
    Window w = sheet.getWindow();
    w.setBackgroundDrawable(m.bg(m.white, 24));
    w.setDimAmount(.44f);
    sheet.show();
    View root = m.getWindow().getDecorView();
    w.setLayout(Math.min(m.dp(500), root.getWidth() - m.dp(24)), (int) (root.getHeight() * .79f));
  }
}
