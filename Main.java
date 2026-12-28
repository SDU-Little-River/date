package cn.dayleaf.plan;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.time.*;
import java.util.*;

public class Main extends Activity {
 int ink=0xff183d34, green=0xff087456, mint=0xffdff1e5, white=-1,gray=0xff60756d, lime=0xffcefa91,soft=0xffedf1eb;
 static final String[] types={"临时","每天","每周","每月"};
 static final String week="日一二三四五六日";
 LocalDate date=LocalDate.now(),today=date;
 SharedPreferences p;
 LinearLayout body,bar;
 boolean monthly,dark;
 int contrast=-1,red=0xffb13928,hero=0xff153f36;
 ScrollView scroll;
 boolean manage;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));
  if(dark){
   if(color==white)g.setStroke(dp(1),0xff78899b);
   else if(color==soft)g.setStroke(dp(1),0xff94a6ba);
   else if(color==mint||color==hero)g.setStroke(dp(1),0xff6ed5b2);
  }
  return g;}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout box(boolean horizontal){
  LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);if(horizontal)l.setGravity(16);return l;
 }
 TextView txt(String s,int size,int color,boolean strong){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(strong)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
 }
 TextView btn(String s,int fg,int fill,View.OnClickListener click){
  TextView t=txt(s,15,fg,true);t.setGravity(17);t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x287f9c91),bg(fill,14),bg(-1,14)));pad(t,10,10);t.setMinHeight(dp(44));t.setOnClickListener(click);t.setFocusable(true);return t;
 }
 void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void gap(LinearLayout l,int n){l.addView(new Space(this),dp(n),dp(n));}
 String md(LocalDate d){return d.getMonthValue()+"月"+d.getDayOfMonth()+"日";}
 void pick(LocalDate d,java.util.function.Consumer<LocalDate> cb){
  DatePickerDialog picker=new DatePickerDialog(this,(v,y,m,a)->cb.accept(LocalDate.of(y,m+1,a)),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
  picker.setButton(-3,"回到今天",(dialog,which)->cb.accept(LocalDate.now()));
  picker.show();
 }
 public void onCreate(Bundle b){
  p=getSharedPreferences("plans",0);
  int theme=p.getInt("theme",0);
  dark=theme==2||theme==0&&(getResources().getConfiguration().uiMode&48)==32;
  if(dark){
   setTheme(getResources().getIdentifier("Night","style",getPackageName()));
   ink=0xffffffff;green=0xff81ffd2;mint=0xff144d41;white=0xff242c36;gray=0xffdce4ee;
   soft=0xff354150;contrast=0xff041912;red=0xffffb2a7;hero=0xff0b5547;lime=0xffdeff91;
  }
  super.onCreate(b);monthly=b==null?p.getInt("startup",0)==1:b.getBoolean("month",false);preferences=b!=null&&b.getBoolean("preferences");
  if(b!=null){date=LocalDate.parse(b.getString("day",date.toString()));manage=b.getBoolean("manage");}
  LinearLayout root=box(false);
  if(Build.VERSION.SDK_INT>=35){
   root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
   root.post(()->{if(root.getWindowInsetsController()!=null)root.getWindowInsetsController().setSystemBarsAppearance(dark?0:24,24);});
  }
  scroll=new ScrollView(this);body=box(false);pad(body,16,12);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  bar=box(true);pad(bar,12,10);bar.setBackgroundColor(white);
  if(dark){View divider=new View(this);divider.setBackgroundColor(0xff78899b);root.addView(divider,-1,dp(1));}
  root.addView(bar);
  setContentView(root);if(b==null)openDate(getIntent());refresh();
 }
 public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("day",date.toString());b.putBoolean("manage",manage);b.putBoolean("month",monthly);b.putBoolean("preferences",preferences);}
 public void onBackPressed(){if(preferences||manage)go(date);else if(monthly)toggleMonth();else super.onBackPressed();}
 void openDate(Intent i){
  try{if(i.hasExtra("date")){date=LocalDate.parse(i.getStringExtra("date"));manage=false;preferences=false;showCompleted=false;i.removeExtra("date");}}catch(Exception ignored){}
 }
 public void onNewIntent(Intent i){super.onNewIntent(i);openDate(i);refresh();}
 public void onResume(){super.onResume();roll();Reminder.sync(this);refresh();}
 public void onRequestPermissionsResult(int code,String[] names,int[] results){super.onRequestPermissionsResult(code,names,results);Reminder.sync(this);refresh();}
 void settings(boolean notifications){
  try{
   Intent i=notifications?new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",getPackageName()):new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM").setData(android.net.Uri.parse("package:"+getPackageName()));
   startActivity(i);
  }catch(Exception e){Toast.makeText(this,"请在手机设置中打开日叶清单的提醒权限",1).show();}
 }
 void roll(){LocalDate now=LocalDate.now();if(!now.equals(today)){if(date.equals(today))date=now;today=now;refresh();}}
 final Runnable tick=new Runnable(){public void run(){roll();body.postDelayed(this,30000);}};
 public void onStart(){super.onStart();body.post(tick);}
 public void onStop(){body.removeCallbacks(tick);super.onStop();}
 void go(LocalDate d){manage=false;preferences=false;showCompleted=false;date=d;refresh();scroll.scrollTo(0,0);}
 class Plan {
  String id,title,time,bell,detail;LocalDate start;int type;long days;
  Plan(String key){id=key;title=p.getString(id+"t","");time=p.getString(id+"h","");bell=p.getString(id+"bell","");detail=p.getString(id+"n","");start=LocalDate.parse(p.getString(id+"s",date.toString()));type=p.getInt(id+"r",0);days=p.getLong(id+"d",0);}
  String key(){return Rule.key(id,date);}
  boolean done(){return p.getBoolean(key()+"c",false);}
  String note(){return p.getString(key()+"n","");}
  String label(){
   StringJoiner j=new StringJoiner("、");
   if(type>=2)for(int i=1;i<=(type==2?7:31);i++)if((days&(1L<<i))!=0)j.add(type==2?"周"+week.charAt(i):i+"日");
   if(type==3&&(days&1)!=0)j.add("最后一天");
   return type==2?j.toString():types[type]+j;
  }
 }
 Set<String> ids(){return new HashSet<>(p.getStringSet("ids",Collections.emptySet()));}
 boolean preferences,showCompleted;
 void section(String title){
  gap(body,20);body.addView(txt(title,15,green,true));
 }
 void setting(String title,String value,View.OnClickListener click){
  gap(body,7);LinearLayout row=box(true);row.setBackground(bg(white,16));pad(row,14,15);
  flex(row,txt(title,16,ink,true));
  TextView current=txt(value+"  ›",15,green,true);current.setGravity(Gravity.END);
  current.setMaxWidth(dp(148));row.addView(current);row.setOnClickListener(click);row.setFocusable(true);body.addView(row);
 }
 void choice(String title,String key,int fallback,String... labels){
  int index=p.getInt(key,fallback);
  setting(title,labels[index],v->new AlertDialog.Builder(this).setTitle(title)
   .setSingleChoiceItems(labels,index,(dialog,k)->{
    dialog.dismiss();if(index==k)return;
    p.edit().putInt(key,k).apply();
    if(key.equals("theme")){recreate();return;}
    if(key.equals("startup"))monthly=k==1;
    if(key.equals("completed"))showCompleted=false;
    refresh();
   }).setNegativeButton("取消",null).show());
 }
 void preferencesPage(){
  LinearLayout top=box(true);flex(top,txt("设置",26,ink,true));
  top.addView(btn("完成",contrast,green,v->go(date)));body.addView(top);
  section("外观与日历");
  choice("外观","theme",0,"跟随系统","日间模式","夜间模式");
  choice("默认视图","startup",0,"周预览","月预览");
  choice("每周起始日","weekStart",0,"周一","周日");
  section("日程清单");
  choice("已完成事项","completed",0,"移到底部","默认折叠");
  choice("日历待办数","counts",0,"显示","隐藏");
  section("闹钟与提醒");
  choice("最长响铃时间","ringLength",1,Rule.durations);
  choice("响铃时振动","vibration",0,"开启","关闭");
  boolean enabled=Bell.enabled(this)&&Reminder.enabled(this);
  setting("通知权限",enabled?"已开启":"检查通知",v->settings(true));
  if(Build.VERSION.SDK_INT>=31)setting("闹钟和提醒",Reminder.exact(this)?"已允许":"去开启",v->settings(false));
  gap(body,12);body.addView(txt("响铃音量可在手机的声音设置中调节。",13,gray,false));gap(body,16);
 }
 void nav(){
  bar.removeAllViews();
  flex(bar,btn("日程",manage?gray:green,manage?0:mint,v->go(date)));
  flex(bar,btn("全部计划",manage?green:gray,manage?mint:0,v->{manage=true;refresh();scroll.scrollTo(0,0);}));
  gap(bar,6);bar.addView(btn("＋ 新建",contrast,green,v->edit(null)));
 }
 View calendarCard;
 boolean tracking,dragging;
 float originX,originY;
 android.animation.ValueAnimator slide;
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   dragging=false;
   originX=e.getRawX();originY=e.getRawY();
   Rect bounds=new Rect();
   int x=(int)originX,y=(int)originY;
   boolean inside=scroll!=null&&scroll.getGlobalVisibleRect(bounds)&&bounds.contains(x,y);
   boolean onCalendar=calendarCard!=null&&calendarCard.getGlobalVisibleRect(bounds)&&bounds.contains(x,y);
   tracking=inside&&!preferences&&Rule.canSwipe(manage,monthly,!scroll.canScrollVertically(-1),onCalendar);
  }else if(tracking||dragging){
   float dx=e.getRawX()-originX,dy=e.getRawY()-originY;
   if(e.getPointerCount()>1||action==MotionEvent.ACTION_CANCEL)tracking=false;
   if(tracking&&!dragging&&action==MotionEvent.ACTION_MOVE){
    int slop=ViewConfiguration.get(this).getScaledTouchSlop();
    if(Math.max(Math.abs(dx),Math.abs(dy))>slop){
     if(Math.abs(dy)>Math.abs(dx)&&(monthly?dy<0:dy>0)){
      dragging=true;
      MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
      super.dispatchTouchEvent(cancel);cancel.recycle();
     }else tracking=false;
    }
   }
   if(dragging){
    if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
     boolean toggle=tracking&&Rule.swipe(monthly,dx,dy,dp(34));
     tracking=dragging=false;
     if(toggle)toggleMonth();
    }
    return true;
   }
   if(action==MotionEvent.ACTION_UP)tracking=false;
  }
  return super.dispatchTouchEvent(e);
 }
 void toggleMonth(){
  if(manage||calendarCard==null)return;
  int start=calendarCard.getHeight();
  monthly=!monthly;refresh();scroll.scrollTo(0,0);
  View card=calendarCard;
  int width=body.getWidth()-body.getPaddingLeft()-body.getPaddingRight();
  if(width<=0||start==0)return;
  card.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.UNSPECIFIED);
  int end=card.getMeasuredHeight();
  slide=android.animation.ValueAnimator.ofInt(start,end);
  slide.setDuration(220);
  slide.addUpdateListener(a->{card.getLayoutParams().height=(int)a.getAnimatedValue();card.requestLayout();});
  slide.addListener(new android.animation.AnimatorListenerAdapter(){
   public void onAnimationEnd(android.animation.Animator a){
    card.getLayoutParams().height=-2;card.requestLayout();
   }
  });
  slide.start();
 }
 TextView calendarLabel(String text,int size,int color,boolean bold){
  TextView label=txt(text,size,color,bold);
  label.setGravity(Gravity.CENTER);
  label.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
  label.setMaxLines(1);
  return label;
 }
 void calendar(ArrayList<Plan> all){
  LinearLayout header=box(true);
  TextView title=txt(date.getYear()+"年"+date.getMonthValue()+"月 ▾",22,ink,true);
  title.setOnClickListener(v->pick(date,this::go));title.setGravity(16);title.setMinHeight(dp(46));flex(header,title);
  header.addView(btn("今天",green,mint,v->go(LocalDate.now())));gap(header,6);
  header.addView(btn("设置",gray,white,v->{preferences=true;refresh();scroll.scrollTo(0,0);}));body.addView(header);gap(body,9);
  LinearLayout cal=box(false);body.addView(cal);calendarCard=cal;
  boolean sunday=p.getInt("weekStart",0)==1,counts=p.getInt("counts",0)==0;
  LocalDate begin=Rule.begin(date,monthly,sunday);
  TextView range=txt(monthly?"整月预览":md(begin)+" – "+md(begin.plusDays(6)),16,ink,true);
  range.setGravity(Gravity.CENTER);pad(range,0,6);cal.addView(range);
  gap(cal,8);LinearLayout names=box(true);cal.addView(names);
  for(int col=0;col<7;col++){int i=begin.plusDays(col).getDayOfWeek().getValue();TextView w=calendarLabel(week.substring(i,i+1),dark?14:13,i>5?green:gray,true);flex(names,w);}
  int rows=Rule.rows(date,monthly,sunday);
  for(int r=0;r<rows;r++){
   gap(cal,3);LinearLayout line=box(true);cal.addView(line);
   for(int j=0;j<7;j++){
    LocalDate d=begin.plusDays(r*7+j);
    boolean sel=d.equals(date),now=d.equals(today),other=monthly&&d.getMonthValue()!=date.getMonthValue();
    int total=0,done=0;boolean overdue=false;
    for(Plan a:all)if(Rule.matches(a.start,a.type,a.days,d)){
     total++;
     if(p.getBoolean(Rule.key(a.id,d)+"c",false))done++;
     else if(!a.time.isEmpty()&&d.atTime(LocalTime.parse(a.time)).isBefore(LocalDateTime.now()))overdue=true;
    }
    LinearLayout cell=box(false);cell.setGravity(Gravity.CENTER);cell.setMinimumHeight(dp(48));
    GradientDrawable tile=bg(sel?green:now?mint:0,14);if(now&&!sel)tile.setStroke(dp(1),green);cell.setBackground(tile);
    TextView day=calendarLabel(now?"今":""+d.getDayOfMonth(),16,sel?contrast:now?green:ink,sel||now);
    cell.addView(day,ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
    TextView status=calendarLabel(total==0?" ":done==total?"✓":(overdue?"! ":"")+(total-done),dark?12:11,sel?contrast:overdue?red:green,true);
    if(counts)cell.addView(status,ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);if(other&&!now)cell.setAlpha(dark?.76f:.42f);
    cell.setContentDescription(d+" 共"+total+"项，已完成"+done+"项");cell.setOnClickListener(v->go(d));cell.setFocusable(true);flex(line,cell);
   }
  }
  if(monthly&&counts){gap(cal,6);TextView legend=txt("数字为待办数     ✓ 全部完成     ! 有逾期",12,gray,false);legend.setGravity(17);cal.addView(legend);}
  gap(cal,6);
  View rule=new View(this);rule.setBackgroundColor(dark?0xff52616e:0xffd0ddd7);cal.addView(rule,-1,dp(1));
  LinearLayout actions=box(true);cal.addView(actions);
  TextView prev=btn(monthly?"‹ 上月":"‹ 上周",green,0,v->go(monthly?date.minusMonths(1):date.minusWeeks(1)));
  TextView next=btn(monthly?"下月 ›":"下周 ›",green,0,v->go(monthly?date.plusMonths(1):date.plusWeeks(1)));
  TextView handle=btn(monthly?"↑ 上滑收起":"↓ 下拉展开",gray,0,v->toggleMonth());
  handle.setContentDescription(monthly?"收起月历":"展开月历");
  for(TextView action:new TextView[]{prev,handle,next}){
   pad(action,0,4);action.setTextSize(14);action.setMinHeight(dp(46));flex(actions,action);
  }
  gap(body,4);
 }
 void refresh(){
  if(slide!=null&&slide.isRunning())slide.cancel();
  body.removeAllViews();bar.setVisibility(preferences?View.GONE:View.VISIBLE);
  if(preferences){calendarCard=null;preferencesPage();return;}
  nav();ArrayList<Plan> plans=new ArrayList<>(),all=new ArrayList<>();int count=0;
  for(String id:ids()){
   Plan a=new Plan(id);all.add(a);
   if(manage||Rule.matches(a.start,a.type,a.days,date)){plans.add(a);if(a.done())count++;}
  }
  plans.sort(Comparator.comparing((Plan a)->manage?a.start.toString():a.done()?"1":"0").thenComparing(a->a.time).thenComparing(a->a.title));
  LinearLayout h=box(true);
  if(manage){
   flex(h,txt("全部计划",26,ink,true));h.addView(btn("返回日程",green,mint,v->go(date)));body.addView(h);
   gap(body,12);body.addView(txt("共 "+plans.size()+" 项  ·  点击计划可编辑或删除",14,gray,false));
  }else{
   calendar(all);
   LinearLayout panel=box(false);panel.setBackground(bg(hero,22));pad(panel,18,12);
   LinearLayout row=box(true);flex(row,txt((date.equals(today)?"今天  ":"")+md(date)+" 周"+week.charAt(date.getDayOfWeek().getValue()),17,-1,true));
   row.addView(txt(count+" / "+plans.size(),20,lime,true));panel.addView(row);gap(panel,12);
   FrameLayout track=new FrameLayout(this);track.setBackground(bg(dark?0xff031411:0xff406357,6));
   View fill=new View(this);fill.setBackground(bg(lime,6));track.addView(fill,0,-1);
   final int done=count;track.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)fill.setLayoutParams(new FrameLayout.LayoutParams((r-l)*done/Math.max(1,plans.size()),-1));});
   panel.addView(track,-1,dp(7));gap(panel,12);
   panel.addView(txt(plans.isEmpty()?"还没有安排":count==plans.size()?"全部完成，辛苦了！":"还有 "+(plans.size()-count)+" 项待完成",14,-1,false));
   body.addView(panel);gap(body,16);body.addView(txt("当天日程",17,ink,true));
  }
  boolean alarms=false,deadlines=false;
  for(Plan plan:all){alarms|=!plan.bell.isEmpty();deadlines|=!plan.time.isEmpty();}
  if(alarms||deadlines){
   boolean off=alarms&&!Bell.enabled(this)||deadlines&&!Reminder.enabled(this);
   if(off||!Reminder.exact(this)){
    gap(body,10);
    String label=off?"通知已关闭 · 点击开启":alarms?"闹钟未启用 · 点击允许闹钟和提醒":"提醒可能延迟 · 开启准时提醒";
    body.addView(btn(label,dark?0xffffcb89:0xff87511c,dark?0xff483728:0xffffedd4,v->settings(off)));
   }
  }
  if(Bell.active!=null){gap(body,8);body.addView(btn("停止响铃",red,white,v->{Bell.dismiss("");v.setVisibility(View.GONE);}));}
  if(plans.isEmpty()){
   gap(body,30);TextView empty=txt(manage?"还没有计划":"给这一天定个小目标吧",16,gray,false);empty.setGravity(17);body.addView(empty);gap(body,12);
   body.addView(btn("＋ 添加第一项计划",green,mint,v->edit(null)));
  }
  boolean fold=!manage&&count>0&&p.getInt("completed",0)==1;
  for(Plan a:plans)if(!fold||!a.done())card(a);
  if(fold){
   gap(body,12);body.addView(btn((showCompleted?"收起":"展开")+"已完成事项（"+count+"）",green,mint,v->{showCompleted=!showCompleted;refresh();}));
   if(showCompleted)for(Plan a:plans)if(a.done())card(a);
  }
 }
 void card(Plan a){
  gap(body,10);LinearLayout c=box(true);c.setBackground(bg(white,18));pad(c,12,14);
  boolean done=!manage&&a.done();
  if(!manage){
   CheckBox check=new CheckBox(this);check.setChecked(done);
   if(dark)check.setButtonTintList(android.content.res.ColorStateList.valueOf(done?green:ink));
   check.setContentDescription(a.title+" 完成");
   check.setOnClickListener(v->{p.edit().putBoolean(a.key()+"c",check.isChecked()).apply();if(check.isChecked()&&date.toString().equals(p.getString(a.id+"shown","")))Reminder.clear(this,a.id);if(check.isChecked())Bell.dismiss(a.key());Bell.sync(this,true);refresh();});c.addView(check,dp(44),dp(48));
  }
  LinearLayout content=box(false);
  TextView title=txt(a.title,17,done?gray:ink,true);if(done)title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);content.addView(title);
  boolean late=!manage&&!done&&!a.time.isEmpty()&&date.atTime(LocalTime.parse(a.time)).isBefore(LocalDateTime.now());
  gap(content,5);content.addView(txt((a.time.isEmpty()?(a.bell.isEmpty()?"全天":"无截止时间"):a.time+(late?" 已逾期":" 截止"))+"  ·  "+a.label(),dark?14:13,late?red:green,true));
  if(!a.bell.isEmpty())content.addView(txt("闹钟  "+a.bell+(done?"  ·  已完成":""),14,done?gray:dark?0xffffdf95:green,true));
  if(manage)content.addView(txt(a.start+(a.type==0?"":" 起"),13,gray,false));
  if(!a.detail.isEmpty())content.addView(txt(a.detail,14,gray,false));
  if(!manage&&!a.note().isEmpty()){gap(content,5);content.addView(txt("备注  "+a.note(),14,ink,false));}
  flex(c,content);gap(c,5);c.addView(btn(manage?"编辑":"备注",green,soft,v->{if(manage)edit(a);else note(a);}));
  c.setOnClickListener(v->{if(manage)edit(a);else note(a);});body.addView(c);
 }
 EditText input(String hint,String val,boolean single){
  EditText e=new EditText(this);e.setTextColor(ink);e.setHintTextColor(gray);e.setTextSize(16);e.setHint(hint);e.setText(val);e.setSingleLine(single);if(!single)e.setMaxLines(5);return e;
 }
 void note(Plan a){
  String key=a.key()+"n",original=a.note();
  Dialog dialog=new Dialog(this);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  dialog.setTitle("日程备注");
  LinearLayout panel=box(false);
  pad(panel,20,20);
  LinearLayout heading=box(true);
  LinearLayout labels=box(false);
  labels.addView(txt(md(date)+"  周"+week.charAt(date.getDayOfWeek().getValue())+"  ·  备注",13,green,true));
  gap(labels,4);
  TextView title=txt(a.title,21,ink,true);
  title.setMaxLines(2);
  title.setEllipsize(TextUtils.TruncateAt.END);
  labels.addView(title);
  flex(heading,labels);
  gap(heading,8);
  EditText field=input("记录这次的进展或感想",original,false);
  TextView editPlan=btn("编辑计划",green,0,v->{
   if(!original.equals(field.getText().toString())){
    Toast.makeText(this,"请先保存或取消备注修改",Toast.LENGTH_SHORT).show();
    return;
   }
   dialog.dismiss();
   edit(a);
  });
  editPlan.setTextSize(14);
  pad(editPlan,4,6);
  heading.addView(editPlan);
  panel.addView(heading);
  gap(panel,18);
  int surface=dark?0xff151d27:0xfff3f6f5;
  field.setBackground(bg(surface,16));
  field.setOnFocusChangeListener((v,focused)->{
   GradientDrawable outline=bg(surface,16);
   outline.setStroke(dp(1),focused?green:dark?0xff78899b:0xffcadbd4);
   v.setBackground(outline);
  });
  field.setMinLines(4);
  field.setMaxLines(7);
  field.setGravity(Gravity.TOP|Gravity.START);
  field.setLineSpacing(dp(3),1);
  field.setSelection(original.length());
  pad(field,14,14);
  panel.addView(field);
  gap(panel,18);
  LinearLayout actions=box(true);
  flex(actions,btn("取消",ink,soft,v->dialog.dismiss()));
  gap(actions,12);
  flex(actions,btn("保存",contrast,green,v->{
   p.edit().putString(key,field.getText().toString().trim()).apply();
   dialog.dismiss();
   refresh();
  }));
  panel.addView(actions);
  ScrollView viewport=new ScrollView(this);
  viewport.addView(panel);
  dialog.setContentView(viewport);
  Window window=dialog.getWindow();
  window.setBackgroundDrawable(bg(white,24));
  window.setDimAmount(dark?.48f:.32f);
  window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  dialog.setCanceledOnTouchOutside(false);
  dialog.show();
  int width=getWindow().getDecorView().getWidth();
  window.setLayout(Math.min(dp(460),width-dp(32)),ViewGroup.LayoutParams.WRAP_CONTENT);
 }
 View append(LinearLayout l,View v){l.addView(v);return v;}
 void edit(Plan old){
  Plan a=new Plan(old==null?UUID.randomUUID().toString():old.id);
  LinearLayout form=box(false);pad(form,20,8);ScrollView sv=new ScrollView(this);sv.addView(form);
  EditText name=input("目标或日程名称",a.title,true),detail=input("计划说明（选填）",a.detail,false);
  form.addView(name);gap(form,10);
  TextView dateLabel=txt("日期",14,gray,true);
  form.addView(dateLabel);gap(form,4);
  LinearLayout dateLine=box(true);form.addView(dateLine);
  TextView start=btn("",ink,soft,null);
  flex(dateLine,start);gap(dateLine,6);
  TextView jump=btn("今天",green,mint,null);dateLine.addView(jump);
  gap(form,14);form.addView(txt("重复方式",14,gray,true));gap(form,6);
  LinearLayout choices=box(true),grid=box(false);form.addView(choices);gap(form,10);form.addView(grid);
  long[] masks=new long[4];
  if(old!=null)masks[a.type]=a.days;
  Runnable render=new Runnable(){public void run(){
   dateLabel.setText(a.type==0?"日程日期":"从这一天开始重复");
   start.setText(a.start+"  周"+week.charAt(a.start.getDayOfWeek().getValue()));
   choices.removeAllViews();grid.removeAllViews();
   for(int i=0;i<4;i++){int k=i;boolean on=a.type==i;
    if(i!=0)gap(choices,4);
    TextView option=btn(i==0?"仅一次":types[i],on?contrast:ink,on?green:soft,v->{a.type=k;run();});option.setSelected(on);pad(option,0,6);flex(choices,option);
   }
   if(a.type<2){grid.addView(txt(a.type==0?"仅安排在所选日期":"每天重复，完成状态按天记录",13,gray,false));return;}
   boolean weekly=a.type==2;
   grid.addView(txt(weekly?"每周哪几天？可多选":"每月哪几天？可多选",16,ink,true));
   if(weekly){
    LinearLayout presets=box(true);grid.addView(presets);gap(grid,6);
    for(int i=0;i<3;i++){long value=new long[]{62,192,0}[i];TextView t=btn(new String[]{"周一至五","周末","清空"}[i],green,0,v->{masks[2]=value;run();});pad(t,0,2);t.setTextSize(14);flex(presets,t);}
   }else{gap(grid,5);grid.addView(txt("没有所选日期的月份会跳过。",13,gray,false));gap(grid,6);}
   int cols=weekly?4:7;
   for(int row=0;row<(weekly?2:5);row++){
    LinearLayout line=box(true);grid.addView(line);gap(grid,4);
    for(int j=1;j<=cols;j++){
     if(j>1)gap(line,3);int k=row*cols+j;
     if(k>(weekly?7:31)){flex(line,new Space(Main.this));continue;}
     long bit=1L<<k;boolean sel=(masks[a.type]&bit)!=0;
     String label=weekly?"周"+week.charAt(k):""+k;
     TextView item=btn(label,sel?contrast:ink,sel?green:soft,v->{masks[a.type]^=bit;run();});
     item.setSelected(sel);item.setContentDescription(label+(weekly?"":"日")+(sel?"，已选":"，未选"));pad(item,0,4);flex(line,item);
    }
   }
   if(!weekly){
    boolean end=(masks[3]&1)!=0;
    grid.addView(btn((end?"✓  ":"")+"每月最后一天",end?contrast:green,end?green:mint,v->{masks[3]^=1;run();}));
   }
   gap(grid,8);
   long mask=masks[a.type];
   if(mask==0){grid.addView(txt("请至少选择一天",14,red,false));return;}
   Plan summary=new Plan(a.id);summary.type=a.type;summary.days=mask;
   grid.addView(txt("已选  "+summary.label(),14,green,true));
   StringJoiner upcoming=new StringJoiner("、");
   for(LocalDate d:Rule.upcoming(a.start,a.type,mask,today))upcoming.add(md(d));
   grid.addView(txt("接下来  "+upcoming,13,gray,false));
  }};
  java.util.function.Consumer<LocalDate> choose=d->{a.start=d;render.run();};
  start.setOnClickListener(v->pick(a.start,choose));jump.setOnClickListener(v->choose.accept(LocalDate.now()));
  render.run();gap(form,14);
  form.addView(txt("截止时间 · 未完成时通知",14,gray,true));gap(form,5);
  LinearLayout deadline=box(true);
  TextView time=btn(a.time.isEmpty()?"设置时间":a.time,green,mint,null);
  time.setOnClickListener(v->{LocalTime t=a.time.isEmpty()?LocalTime.of(18,0):LocalTime.parse(a.time);
   TimePickerDialog clock=new TimePickerDialog(this,(picker,h,m)->{a.time=LocalTime.of(h,m).toString();time.setText(a.time);},t.getHour(),t.getMinute(),true);
   clock.setButton(-3,"定位到今天",(dialog,which)->choose.accept(LocalDate.now()));
   clock.show();
   clock.getButton(-3).setOnClickListener(button->{choose.accept(LocalDate.now());Toast.makeText(this,"开始日期已设为今天",0).show();});
  });
  flex(deadline,time);gap(deadline,6);deadline.addView(btn("不设置",gray,soft,v->{a.time="";time.setText("设置时间");}));form.addView(deadline);gap(form,8);
  gap(form,6);form.addView(txt("闹钟 · 按日程日期响铃",14,gray,true));gap(form,5);
  LinearLayout alarmRow=box(true);
  TextView bell=btn(a.bell.isEmpty()?"设置闹钟":a.bell,green,mint,null);
  bell.setOnClickListener(v->{
   LocalTime t=a.bell.isEmpty()?LocalTime.now().plusMinutes(10):LocalTime.parse(a.bell);
   new TimePickerDialog(this,(picker,h,m)->{a.bell=LocalTime.of(h,m).toString();bell.setText(a.bell);},t.getHour(),t.getMinute(),true).show();
  });
  flex(alarmRow,bell);gap(alarmRow,6);
  alarmRow.addView(btn("关闭",gray,soft,v->{a.bell="";bell.setText("设置闹钟");}));
  form.addView(alarmRow);gap(form,5);
  form.addView(txt("提前完成会跳过本次闹钟。响铃最长 "+Rule.durations[p.getInt("ringLength",1)]+"，可从通知栏停止。",13,gray,false));
  gap(form,8);form.addView(detail);

  if(old!=null&&old.type!=0)form.addView(txt("编辑会影响整组日程，原有记录按日期保留。",13,gray,false));
  AlertDialog dlg=new AlertDialog.Builder(this).setView(sv).setTitle(old==null?"新建计划":"编辑计划").setPositiveButton("保存",null).setNegativeButton("取消",null).create();
  if(old!=null)dlg.setButton(-3,"删除",(DialogInterface.OnClickListener)(d,i)->{
   new AlertDialog.Builder(this).setTitle("删除整个计划？").setMessage("将同时删除所有日期的完成记录及备注。").setNegativeButton("取消",null).setPositiveButton("确认删除",(x,y)->{
    Set<String> all=ids();all.remove(a.id);SharedPreferences.Editor e=p.edit().putStringSet("ids",all);
    for(String key:p.getAll().keySet())if(key.startsWith(a.id))e.remove(key);e.apply();Bell.dismiss(a.id);Reminder.clear(this,a.id);Reminder.sync(this);refresh();
   }).show();
  });
  dlg.show();
  dlg.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels,dp(560)),-2);
  dlg.getWindow().setBackgroundDrawable(bg(white,24));
  dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  dlg.getButton(-1).setOnClickListener(v->{
   String title=name.getText().toString().trim();if(title.isEmpty()){name.setError("请输入名称");return;}
   if(a.type>=2&&masks[a.type]==0){Toast.makeText(this,"请选择重复日期",0).show();return;}
   if(!a.bell.isEmpty()&&a.type==0&&!a.start.atTime(LocalTime.parse(a.bell)).isAfter(LocalDateTime.now())&&(old==null||!old.bell.equals(a.bell)||!a.start.equals(old.start))){
    Toast.makeText(this,"闹钟时间已过，请选择未来的日期或时间",1).show();return;
   }
   Set<String> all=ids();all.add(a.id);String id=a.id;
   p.edit().putStringSet("ids",all).putString(id+"t",title).putString(id+"n",detail.getText().toString().trim()).putString(id+"s",a.start.toString()).putString(id+"h",a.time).putString(id+"bell",a.bell).remove(id+"at").putInt(id+"r",a.type).putLong(id+"d",masks[a.type]).putLong(id+"last",old==null?LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()-1:System.currentTimeMillis()-1).apply();
   dlg.dismiss();Bell.dismiss(id);Reminder.clear(this,id);
   LocalDate first=a.start;while(!Rule.matches(a.start,a.type,masks[a.type],first))first=first.plusDays(1);
   if(old==null||!manage)go(old!=null&&Rule.matches(a.start,a.type,masks[a.type],date)?date:first);else refresh();
   if((!a.time.isEmpty()||!a.bell.isEmpty())&&Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   Reminder.sync(this);refresh();
   if(!a.bell.isEmpty()){
    long at=p.getLong(id+"at",Long.MAX_VALUE);
    String message=!Bell.enabled(this)?"请允许通知以启用闹钟":!Reminder.exact(this)?"请点击首页提示，开启闹钟和提醒权限":at==Long.MAX_VALUE?"没有待响铃的日期":"下次响铃  "+Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("MM月dd日 HH:mm"));
    Toast.makeText(this,message,1).show();
   }
  });
 }
}
