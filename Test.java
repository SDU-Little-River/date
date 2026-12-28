package cn.dayleaf.plan;
import java.time.*;
class Test {
 static LocalDate start=LocalDate.of(2024,1,1),d=LocalDate.of(2024,2,29);
 static LocalTime time=LocalTime.of(18,0);
 static ZoneId zone=ZoneId.of("Asia/Shanghai");
 static long stamp(LocalDate day){return day.atTime(time).atZone(zone).toInstant().toEpochMilli();}
 static void check(boolean x){if(!x)throw new AssertionError();}
 public static void main(String[] args){
  check(!Rule.matches(start,1,0,start.minusDays(1)));
  check(Rule.matches(start,0,0,start)&&!Rule.matches(start,0,0,d));
  check(Rule.matches(start,2,10,start)&&Rule.matches(start,2,10,start.plusDays(2))&&!Rule.matches(start,2,10,start.plusDays(1)));
  check(Rule.matches(start,3,1,d)&&!Rule.matches(start,3,1,d.minusDays(1)));
  check(Rule.matches(start,3,1,d.plusYears(1)));
  check(!Rule.matches(start,3,1L<<31,d));
  long now=stamp(d);
  for(String id:new String[]{"one","two"}){
   Rule.Window w=Rule.schedule(id,start,1,0,time,zone,now-1,now,k->false);
   check(w.missed.equals(d)&&w.next==stamp(d.plusDays(1)));
   check(Rule.schedule(id,start,1,0,time,zone,now,now+1,k->false).missed==null);
   check(Rule.schedule(id,start,1,0,time,zone,now-1,now,k->k.equals(Rule.key(id,d))).missed==null);
   check(Rule.schedule(id,start,1,0,time,zone,now,stamp(d.plusDays(1)),k->k.equals(Rule.key(id,d))).missed.equals(d.plusDays(1)));
   check(Rule.schedule(id,start,3,1L<<31,time,zone,now-1,now,k->false).next==stamp(LocalDate.of(2024,3,31)));
   check(Rule.schedule(id,d,0,0,time,zone,now-1,now+36000000,k->false).missed.equals(d));
   check(Rule.schedule(id,d,0,0,time,zone,now-1,now,k->false).next==Long.MAX_VALUE);
  }
  System.out.println("All calendar, swipe, alarm and deadline checks passed");
 }
}
