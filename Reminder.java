package cn.dayleaf.plan;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import java.time.*;
import java.util.*;
public class Reminder extends BroadcastReceiver {
 static final String CHANNEL="deadlines";
 public void onReceive(Context c,Intent i){sync(c,i.getAction()==null||"dayleaf.RING".equals(i.getAction()));}
 static boolean exact(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 static boolean enabled(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  NotificationChannel ch=n.getNotificationChannel(CHANNEL);
  return n.areNotificationsEnabled()&&(ch==null||ch.getImportance()!=0);
 }
 static void clear(Context c,String id){c.getSystemService(NotificationManager.class).cancel(id,1);}
 static void sync(Context c){sync(c,true);}
 static void sync(Context c,boolean ring){
  Bell.sync(c,ring);
  SharedPreferences p=c.getSharedPreferences("plans",0);
  NotificationManager n=c.getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel(CHANNEL,"未完成日程",NotificationManager.IMPORTANCE_HIGH));
  boolean allowed=enabled(c);
  long now=System.currentTimeMillis(),next=Long.MAX_VALUE;
  ZoneId zone=ZoneId.systemDefault();LocalDate today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
  SharedPreferences.Editor changes=p.edit();
  for(String id:p.getStringSet("ids",Collections.emptySet())){
   String h=p.getString(id+"h","");if(h.isEmpty())continue;
   LocalTime time=LocalTime.parse(h);
   LocalDate start=LocalDate.parse(p.getString(id+"s",""));
   int type=p.getInt(id+"r",0);long days=p.getLong(id+"d",0);
   long last=Math.min(now,p.getLong(id+"last",now));
   Rule.Window result=Rule.schedule(id,start,type,days,time,zone,last,now,key->p.getBoolean(key+"c",false));
   next=Math.min(next,result.next);
   LocalDate missed=result.missed;
   if(allowed){
    if(missed!=null){
     Intent open=new Intent(c,Main.class).setData(Uri.parse("dayleaf://plan/"+id+"/"+missed)).putExtra("date",missed.toString()).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
     PendingIntent view=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
     Notification msg=new Notification.Builder(c,CHANNEL).setSmallIcon(c.getResources().getIdentifier("notice","drawable",c.getPackageName())).setContentTitle(p.getString(id+"t","日程")+" 尚未完成").setContentText(missed+"  "+h+" 已到截止时间，点击查看").setAutoCancel(true).setContentIntent(view).setCategory(Notification.CATEGORY_REMINDER).build();
     n.notify(id,1,msg);changes.putString(id+"shown",missed.toString());
    }
    changes.putLong(id+"last",now);
   }
  }
  changes.apply();
  AlarmManager am=c.getSystemService(AlarmManager.class);
  PendingIntent pi=PendingIntent.getBroadcast(c,0,new Intent(c,Reminder.class),PendingIntent.FLAG_IMMUTABLE);
  if(next==Long.MAX_VALUE){am.cancel(pi);return;}
  if(exact(c))try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi);return;}catch(SecurityException ignored){}
  am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi);
 }
}
