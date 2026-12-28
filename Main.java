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
 static final int ink=0xff183d34, green=0xff087456, mint=0xffdff1e5, white=-1,gray=0xff60756d, lime=0xffcefa91,soft=0xffedf1eb;
 static final String[] types={"临时","每天","每周","每月"};
 static final String week="日一二三四五六日";
 LocalDate date=LocalDate.now(),today=date;
 SharedPreferences p;
 LinearLayout body,list;
 ScrollView scroll;
 boolean manage;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout box(boolean horizontal){
  LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);if(horizontal)l.setGravity(16);return l;
 }
 TextView txt(String s,int size,int color,boolean strong){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(strong)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
 }
 TextView btn(String s,int fg,int fill,View.OnClickListener click){
  TextView t=txt(s,15,fg,true);t.setGravity(17);t.setBackground(bg(fill,15));pad(t,10,10);t.setMinHeight(dp(44));t.setOnClickListener(click);t.setFocusable(true);return t;
 }
 void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void gap(LinearLayout l,int n){l.addView(new Space(this),dp(n),dp(n));}
 String md(LocalDate d){return d.getMonthValue()+"月"+d.getDayOfMonth()+"日";}
 void pick(LocalDate d,java.util.function.Consumer<LocalDate> cb){
  new DatePickerDialog(this,(v,y,m,a)->cb.accept(LocalDate.of(y,m+1,a)),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show();
 }
 public void onCreate(Bundle b){
  super.onCreate(b);p=getSharedPreferences("plans",0);
  if(b!=null){date=LocalDate.parse(b.getString("day",date.toString()));manage=b.getBoolean("manage");}
  LinearLayout root=box(false);
  if(Build.VERSION.SDK_INT>=35){
   root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
   root.post(()->{if(root.getWindowInsetsController()!=null)root.getWindowInsetsController().setSystemBarsAppearance(24,24);});
  }
  scroll=new ScrollView(this);body=box(false);pad(body,16,12);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout bar=box(true);pad(bar,16,10);bar.setBackgroundColor(white);
  flex(bar,btn("今 天",green,mint,v->go(LocalDate.now())));gap(bar,10);
  flex(bar,btn("全部计划",ink,soft,v->{manage=!manage;refresh();scroll.scrollTo(0,0);}));
  gap(bar,10);flex(bar,btn("＋ 新建",white,green,v->edit(null)));root.addView(bar);
  setContentView(root);if(b==null)openDate(getIntent());refresh();
 }
 public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("day",date.toString());b.putBoolean("manage",manage);}
 public void onBackPressed(){if(manage)go(date);else super.onBackPressed();}
 void openDate(Intent i){
  try{if(i.hasExtra("date")){date=LocalDate.parse(i.getStringExtra("date"));manage=false;i.removeExtra("date");}}catch(Exception ignored){}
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
 void go(LocalDate d){manage=false;date=d;refresh();scroll.scrollTo(0,0);}
 class Plan {
  String id,title,time,detail;LocalDate start;int type;long days;
  Plan(String key){id=key;title=p.getString(id+"t","");time=p.getString(id+"h","");detail=p.getString(id+"n","");start=LocalDate.parse(p.getString(id+"s",date.toString()));type=p.getInt(id+"r",0);days=p.getLong(id+"d",0);}
  String key(){return Rule.key(id,date);}
  boolean done(){return p.getBoolean(key()+"c",false);}
  String note(){return p.getString(key()+"n","");}
  String label(){
   StringJoiner j=new StringJoiner("、");
   if(type>=2)for(int i=1;i<=(type==2?7:31);i++)if((days&(1L<<i))!=0)j.add(type==2?week.substring(i,i+1):i+"日");
   if(type==3&&(days&1)!=0)j.add("最后一天");
   return types[type]+j;
  }
 }
 Set<String> ids(){return new HashSet<>(p.getStringSet("ids",Collections.emptySet()));}
 void refresh(){
  body.removeAllViews();ArrayList<Plan> plans=new ArrayList<>();int count=0;
  for(String id:ids()){
   Plan a=new Plan(id);
   if(manage||Rule.matches(a.start,a.type,a.days,date)){plans.add(a);if(a.done())count++;}
  }
  plans.sort(Comparator.comparing((Plan a)->manage?a.start.toString():a.done()?"1":"0").thenComparing(a->a.time).thenComparing(a->a.title));
  LinearLayout h=box(true);
  if(manage){
   flex(h,txt("全部计划",26,ink,true));h.addView(btn("返回日程",green,mint,v->go(date)));body.addView(h);
   gap(body,12);body.addView(txt("共 "+plans.size()+" 项  ·  点击计划可编辑或删除",14,gray,false));
  }else{
   TextView month=txt(date.getYear()+"年"+date.getMonthValue()+"月  ▾",23,ink,true);month.setOnClickListener(v->pick(date,this::go));flex(h,month);
   append(h,btn("‹",ink,white,v->go(date.minusWeeks(1)))).setContentDescription("上一周");
   gap(h,8);append(h,btn("›",ink,white,v->go(date.plusWeeks(1)))).setContentDescription("下一周");
   body.addView(h);gap(body,12);
   LinearLayout w=box(true);LocalDate mon=date.minusDays(date.getDayOfWeek().getValue()-1);
   for(int i=1;i<=7;i++){
    LocalDate d=mon.plusDays(i-1);boolean sel=d.equals(date),now=d.equals(today);
    TextView t=btn((now?"今":week.substring(i,i+1))+"\n"+d.getDayOfMonth(),sel?white:now?green:ink,sel?green:now?mint:0,v->go(d));
    t.setLineSpacing(dp(5),1);pad(t,0,9);flex(w,t);
   }
   body.addView(w);gap(body,16);
   LinearLayout panel=box(false);panel.setBackground(bg(ink,22));pad(panel,20,18);
   LinearLayout row=box(true);flex(row,txt((date.equals(today)?"今天  ":"")+md(date),19,white,true));
   row.addView(txt(count+" / "+plans.size(),24,lime,true));panel.addView(row);gap(panel,12);
   FrameLayout track=new FrameLayout(this);track.setBackground(bg(0xff406357,6));
   View fill=new View(this);fill.setBackground(bg(lime,6));track.addView(fill,0,-1);
   final int done=count;track.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)fill.setLayoutParams(new FrameLayout.LayoutParams((r-l)*done/Math.max(1,plans.size()),-1));});
   panel.addView(track,-1,dp(7));gap(panel,12);
   panel.addView(txt(plans.isEmpty()?"还没有安排":count==plans.size()?"全部完成，辛苦了！":"还有 "+(plans.size()-count)+" 项待完成",14,white,false));
   body.addView(panel);gap(body,20);body.addView(txt("日程清单",18,ink,true));
  }
  for(String id:ids())if(!p.getString(id+"h","").isEmpty()){
   boolean off=!Reminder.enabled(this);
   if(off||!Reminder.exact(this)){gap(body,10);body.addView(btn(off?"通知已关闭 · 点击开启提醒":"提醒可能延迟 · 开启准时提醒",0xff87511c,0xffffedd4,v->settings(off)));}
   break;
  }
  if(plans.isEmpty()){
   gap(body,30);TextView empty=txt(manage?"还没有计划":"给这一天定个小目标吧",16,gray,false);empty.setGravity(17);body.addView(empty);gap(body,12);
   body.addView(btn("＋ 添加第一项计划",green,mint,v->edit(null)));
  }
  for(Plan a:plans)card(a);
 }
 void card(Plan a){
  gap(body,10);LinearLayout c=box(true);c.setBackground(bg(white,18));pad(c,12,14);
  boolean done=!manage&&a.done();
  if(!manage){
   CheckBox check=new CheckBox(this);check.setChecked(done);check.setContentDescription(a.title+" 完成");
   check.setOnClickListener(v->{p.edit().putBoolean(a.key()+"c",check.isChecked()).apply();if(check.isChecked()&&date.toString().equals(p.getString(a.id+"shown","")))Reminder.clear(this,a.id);refresh();});c.addView(check,dp(44),dp(48));
  }
  LinearLayout content=box(false);
  TextView title=txt(a.title,17,done?gray:ink,true);if(done)title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);content.addView(title);
  boolean late=!manage&&!done&&!a.time.isEmpty()&&date.atTime(LocalTime.parse(a.time)).isBefore(LocalDateTime.now());
  gap(content,5);content.addView(txt((a.time.isEmpty()?"全天":a.time+(late?" 已逾期":" 截止"))+"  ·  "+a.label(),13,late?0xffac4529:green,true));
  if(manage)content.addView(txt(a.start+(a.type==0?"":" 起"),13,gray,false));
  if(!a.detail.isEmpty())content.addView(txt(a.detail,14,gray,false));
  if(!manage&&!a.note().isEmpty()){gap(content,5);content.addView(txt("备注  "+a.note(),14,ink,false));}
  flex(c,content);gap(c,5);c.addView(btn(manage?"编辑":"备注",green,soft,v->{if(manage)edit(a);else note(a);}));
  c.setOnClickListener(v->{if(manage)edit(a);else note(a);});body.addView(c);
 }
 EditText input(String hint,String val,boolean single){
  EditText e=new EditText(this);e.setTextSize(16);e.setHint(hint);e.setText(val);e.setSingleLine(single);if(!single)e.setMaxLines(5);return e;
 }
 void note(Plan a){
  String key=a.key()+"n";EditText e=input("记录这次的进展或感想",a.note(),false);e.setMinLines(3);pad(e,20,10);
  new AlertDialog.Builder(this).setTitle(md(date)+" · "+a.title).setView(e).setPositiveButton("保存",(d,i)->{p.edit().putString(key,e.getText().toString().trim()).apply();refresh();}).setNegativeButton("取消",null).setNeutralButton("编辑计划",(d,i)->edit(a)).show();
 }
 View append(LinearLayout l,View v){l.addView(v);return v;}
 void edit(Plan old){
  Plan a=old==null?new Plan(UUID.randomUUID().toString()):old;
  LinearLayout form=box(false);pad(form,20,8);ScrollView sv=new ScrollView(this);sv.addView(form);
  EditText name=input("目标或日程名称",a.title,true),detail=input("计划说明（选填）",a.detail,false);
  form.addView(name);form.addView(detail);gap(form,12);
  form.addView(txt("开始日期",14,gray,true));
  TextView start=btn(a.start.toString(),ink,soft,null);
  start.setOnClickListener(v->pick(a.start,d->{a.start=d;start.setText(d.toString());}));form.addView(start);gap(form,10);
  form.addView(txt("截止时间 · 未完成时通知",14,gray,true));
  LinearLayout deadline=box(true);
  TextView time=btn(a.time.isEmpty()?"设置时间":a.time,green,mint,null);
  time.setOnClickListener(v->{LocalTime t=a.time.isEmpty()?LocalTime.of(18,0):LocalTime.parse(a.time);
    new TimePickerDialog(this,(picker,h,m)->{a.time=LocalTime.of(h,m).toString();time.setText(a.time);},t.getHour(),t.getMinute(),true).show();});
  flex(deadline,time);gap(deadline,6);deadline.addView(btn("不设置",gray,soft,v->{a.time="";time.setText("设置时间");}));form.addView(deadline);gap(form,12);
  form.addView(txt("重复方式",14,gray,true));LinearLayout choices=box(true),grid=box(false);form.addView(choices);gap(form,8);form.addView(grid);
  long[] masks={0,0,1L<<a.start.getDayOfWeek().getValue(),1L<<a.start.getDayOfMonth()};
  if(old!=null)masks[a.type]=a.days;
  Runnable render=new Runnable(){public void run(){
   choices.removeAllViews();grid.removeAllViews();
   for(int i=0;i<4;i++){int k=i;boolean on=a.type==i;
    TextView option=btn(types[i],on?white:ink,on?green:soft,v->{a.type=k;run();});pad(option,0,6);flex(choices,option);
   }
   if(a.type<2){grid.addView(txt(a.type==0?"仅安排在所选日期":"从开始日期起，每天重复",13,gray,false));return;}
   boolean weekly=a.type==2;
   grid.addView(txt(weekly?"选择星期，可多选":"可多选。没有该日期的月份会跳过。",13,gray,false));
   for(int row=0;row<(weekly?1:5);row++){
    LinearLayout line=box(true);grid.addView(line);
    for(int j=1;j<=7;j++){
     int k=row*7+j;
     if(k>31){flex(line,new Space(Main.this));continue;}
     long bit=1L<<k;boolean sel=(masks[a.type]&bit)!=0;
     TextView item=btn(weekly?week.substring(k,k+1):""+k,sel?white:ink,sel?green:0,v->{masks[a.type]^=bit;run();});pad(item,0,4);flex(line,item);
    }
   }
   if(!weekly)grid.addView(btn("每月最后一天",(masks[3]&1)!=0?white:green,(masks[3]&1)!=0?green:soft,v->{masks[3]^=1;run();}));
  }};
  render.run();
  if(old!=null&&old.type!=0)form.addView(txt("编辑会影响整组日程，原有记录按日期保留。",13,gray,false));
  AlertDialog dlg=new AlertDialog.Builder(this).setView(sv).setTitle(old==null?"新建计划":"编辑计划").setPositiveButton("保存",null).setNegativeButton("取消",null).create();
  if(old!=null)dlg.setButton(-3,"删除",(DialogInterface.OnClickListener)(d,i)->{
   new AlertDialog.Builder(this).setTitle("删除整个计划？").setMessage("将同时删除所有日期的完成记录及备注。").setNegativeButton("取消",null).setPositiveButton("确认删除",(x,y)->{
    Set<String> all=ids();all.remove(a.id);SharedPreferences.Editor e=p.edit().putStringSet("ids",all);
    for(String key:p.getAll().keySet())if(key.startsWith(a.id))e.remove(key);e.apply();Reminder.clear(this,a.id);Reminder.sync(this);refresh();
   }).show();
  });
  dlg.show();dlg.getButton(-1).setOnClickListener(v->{
   String title=name.getText().toString().trim();if(title.isEmpty()){name.setError("请输入名称");return;}
   if(a.type>=2&&masks[a.type]==0){Toast.makeText(this,"请选择重复日期",0).show();return;}
   Set<String> all=ids();all.add(a.id);String id=a.id;
   p.edit().putStringSet("ids",all).putString(id+"t",title).putString(id+"n",detail.getText().toString().trim()).putString(id+"s",a.start.toString()).putString(id+"h",a.time).putInt(id+"r",a.type).putLong(id+"d",masks[a.type]).putLong(id+"last",old==null?LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()-1:System.currentTimeMillis()-1).apply();
   dlg.dismiss();Reminder.clear(this,id);
   LocalDate first=a.start;while(!Rule.matches(a.start,a.type,masks[a.type],first))first=first.plusDays(1);
   if(old==null||!manage)go(old!=null&&Rule.matches(a.start,a.type,masks[a.type],date)?date:first);else refresh();
   if(!a.time.isEmpty()&&Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   Reminder.sync(this);refresh();
  });
 }
}
