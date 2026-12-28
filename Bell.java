package cn.dayleaf.plan;
import android.app.*;
import android.os.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import java.time.*;
import java.util.*;

public class Bell extends Service {
 static final String CHANNEL="alarm_clock";
 static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
 static boolean enabled(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  NotificationChannel ch=n.getNotificationChannel(CHANNEL);
  return n.areNotificationsEnabled()&&(ch==null||ch.getImportance()!=0);
 }
 static PendingIntent open(Context c,String day){
  Intent i=new Intent(c,Main.class).setData(Uri.parse("dayleaf://alarm/"+day)).putExtra("date",day).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
  return PendingIntent.getActivity(c,0,i,FLAGS);
 }
 static void sync(Context c,boolean mayRing){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  NotificationChannel channel=new NotificationChannel(CHANNEL,"日程闹钟",NotificationManager.IMPORTANCE_HIGH);
  channel.setSound(null,null);n.createNotificationChannel(channel);
  SharedPreferences p=c.getSharedPreferences("plans",0);
  AlarmManager am=c.getSystemService(AlarmManager.class);
  PendingIntent fire=PendingIntent.getBroadcast(c,2,new Intent(c,Reminder.class).setAction("dayleaf.RING"),FLAGS);
  SharedPreferences.Editor update=p.edit();
  long now=System.currentTimeMillis(),next=Long.MAX_VALUE;
  ZoneId zone=ZoneId.systemDefault();
  boolean ready=enabled(c)&&Reminder.exact(c);
  ArrayList<String> due=new ArrayList<>();
  for(String id:p.getStringSet("ids",Collections.emptySet())){
   String h=p.getString(id+"bell","");if(h.isEmpty())continue;
   long old=p.getLong(id+"at",Long.MAX_VALUE);
   if(ready&&mayRing&&old<=now&&now-old<300000){
    LocalDate day=Instant.ofEpochMilli(old).atZone(zone).toLocalDate();
    String key=Rule.key(id,day);
    if(!p.getBoolean(key+"c",false))due.add(key);
   }
   long at=ready?Rule.nextBell(id,LocalDate.parse(p.getString(id+"s","")),p.getInt(id+"r",0),p.getLong(id+"d",0),LocalTime.parse(h),zone,now,k->p.getBoolean(k+"c",false)):Long.MAX_VALUE;
   update.putLong(id+"at",at);
   next=Math.min(next,at);
  }
  update.apply();
  if(next==Long.MAX_VALUE)am.cancel(fire);
  else try{
   String day=Instant.ofEpochMilli(next).atZone(zone).toLocalDate().toString();
   am.setAlarmClock(new AlarmManager.AlarmClockInfo(next,open(c,day)),fire);
  }catch(SecurityException denied){am.cancel(fire);}
  if(!due.isEmpty()){
   try{c.startForegroundService(new Intent(c,Bell.class).putStringArrayListExtra("keys",due));}
   catch(IllegalStateException|SecurityException ex){
    n.notify(42,new Notification.Builder(c,CHANNEL).setSmallIcon(icon(c)).setContentTitle("日程闹钟").setContentText("系统限制了后台响铃，点击查看日程").setContentIntent(open(c,LocalDate.now().toString())).setAutoCancel(true).build());
   }
  }
 }
 static int icon(Context c){return c.getResources().getIdentifier("notice","drawable",c.getPackageName());}
 static Bell active;
 final Set<String> ringing=new LinkedHashSet<>();
 final Handler handler=new Handler(Looper.getMainLooper());
 MediaPlayer player;
 Vibrator vibrator;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent intent,int flags,int startId){
  if("stop".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
  ringing.addAll(intent.getStringArrayListExtra("keys"));
  active=this;
  show();
  if(player==null){
   AudioAttributes audio=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
   for(int type:new int[]{RingtoneManager.TYPE_ALARM,RingtoneManager.TYPE_RINGTONE}){
    MediaPlayer m=new MediaPlayer();
    try{
     m.setAudioAttributes(audio);m.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
     m.setDataSource(this,RingtoneManager.getDefaultUri(type));m.setLooping(true);
     m.prepare();m.start();player=m;break;
    }catch(Exception ex){m.release();}
   }
   vibrator=getSystemService(Vibrator.class);
   if(vibrator!=null&&getSharedPreferences("plans",0).getInt("vibration",0)==0)vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,500,350,500,1200},0),audio);
  }
  handler.removeCallbacksAndMessages(null);handler.postDelayed(()->stopSelf(),Rule.durationMs(getSharedPreferences("plans",0).getInt("ringLength",1)));
  return START_NOT_STICKY;
 }
 void show(){
  SharedPreferences p=getSharedPreferences("plans",0);
  StringJoiner names=new StringJoiner("、");
  for(String key:ringing)names.add(p.getString(key.split("@")[0]+"t","日程"));
  String day=ringing.iterator().next().split("@")[1];
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Bell.class).setAction("stop"),FLAGS);
  Notification msg=new Notification.Builder(this,CHANNEL).setSmallIcon(icon(this)).setCategory(Notification.CATEGORY_ALARM)
   .setContentTitle("闹钟 · "+names).setContentText("点击查看日程，或停止本次响铃").setOngoing(true)
   .setContentIntent(open(this,day)).setDeleteIntent(stop).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"停止响铃",stop).build()).build();
  startForeground(41,msg);
 }
 static void dismiss(String prefix){
  if(active==null)return;
  active.ringing.removeIf(k->k.startsWith(prefix));
  if(active.ringing.isEmpty())active.stopSelf();else active.show();
 }
 public void onDestroy(){
  active=null;handler.removeCallbacksAndMessages(null);
  if(player!=null)player.release();
  if(vibrator!=null)vibrator.cancel();
  stopForeground(true);super.onDestroy();
 }
}
