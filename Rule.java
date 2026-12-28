package cn.dayleaf.plan;
import java.time.*;
class Rule {
 static boolean matches(LocalDate start, int type,long days,LocalDate date){
  if(date.isBefore(start))return false;
  switch(type){
   case 0:return start.equals(date);
   case 1:return true;
   case 2:return (days & (1L<<date.getDayOfWeek().getValue()))!=0;
   case 3:return (days & (1L<<date.getDayOfMonth()))!=0 || ((days&1)!=0 && date.getDayOfMonth()==date.lengthOfMonth());
   default:return false;
  }
 }

 static String key(String id,LocalDate date){return id+"@"+date;}
 static class Window {LocalDate missed;long next;}
 static Window schedule(String id,LocalDate start,int type,long days,LocalTime time,ZoneId zone,long last,long now,java.util.function.Predicate<String> completed){
   LocalDate today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
   long next=Long.MAX_VALUE;
   LocalDate base=today.minusDays(1);if(start.isAfter(base))base=start;
   LocalDate missed=null;
   for(int i=0;i<70;i++){
    LocalDate d=base.plusDays(i);
    if(!Rule.matches(start,type,days,d))continue;
    long at=d.atTime(time).atZone(zone).toInstant().toEpochMilli();
    if(at>now){next=Math.min(next,at);break;}
    if(at>last&&!completed.test(key(id,d)))missed=d;
   }

   Window result=new Window();result.next=next;result.missed=missed;return result;
 }
 static LocalDate begin(LocalDate d,boolean month){
  LocalDate first=month?d.withDayOfMonth(1):d;
  return first.minusDays(first.getDayOfWeek().getValue()-1);
 }
 static int rows(LocalDate d,boolean month){
  return month?(d.lengthOfMonth()+d.withDayOfMonth(1).getDayOfWeek().getValue()-1+6)/7:1;
 }

 static java.util.List<LocalDate> upcoming(LocalDate start,int type,long days,LocalDate today){
  java.util.List<LocalDate> out=new java.util.ArrayList<>();
  LocalDate from=start.isAfter(today)?start:today;
  for(int i=0;i<190&&out.size()<3;i++){
   LocalDate day=from.plusDays(i);
   if(matches(start,type,days,day))out.add(day);
  }
  return out;
 }
}
