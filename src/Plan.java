package local.mc;
import java.util.*;
final class Plan{
 final String[] want;
 final boolean keepLTE;
 Plan(String m,String l,String n){this(m,l,n,false);}
 private Plan(String m,String l,String n,boolean keep){keepLTE=keep;want=new String[]{m,l,n};}
 Plan anchored(String mask){
  return new Plan("LTE_AND_5G",mask,want[2],true);
 }
 static Plan choice(int index,Collection<Integer> l,Collection<Integer> n){
  boolean useL=index==3||index==4,useN=index==4||index==5;
  return new Plan(Bands.modes[index],useL?Bands.encode(1,new ArrayList<>(l)):"",useN?Bands.encode(2,new ArrayList<>(n)):"");
 }
 static String freq(int i,int band){
  String[] pair=Network.show(""+band,i==1?"B":"n").split("   ·   ");
  if(i==1&&pair.length>1)return pair[1].replace(" MHz","");
  return pair[0];
 }
 String preview(){
  StringBuilder b=new StringBuilder();
  for(int k=1;k<=2;k++)for(int x:Bands.numbers(k,want[k])){
   if(b.length()>0)b.append(" + ");b.append(freq(k,x));
  }
  return b.length()==0?Bands.label(0,want[0]):b.toString();
 }
 Plan readable(Bands.State s){
  if(!s.allowed(0).isEmpty())return null;
  Plan candidate=new Plan(want[0],s.allowed(1).isEmpty()?want[1]:"",s.allowed(2).isEmpty()&&!("Only_5G".equals(want[0])?s.sa:s.nsa).isEmpty()?want[2]:"");
  if(!candidate.reason(s).isEmpty()||candidate.matches(s)||Arrays.equals(candidate.want,want))return null;
  return candidate;
 }
 String reason(Bands.State s){
  for(int k=0;k<=2;k++){
   if(k>0&&want[k].isEmpty())continue;
   if(want[k].isEmpty()||!Bands.norm(k,want[k]).equals(want[k]))return "اختيار غير صالح";
   if(!s.allowed(k).isEmpty())return s.allowed(k);
  }
  if(!want[2].isEmpty()&&("Only_5G".equals(want[0])?s.sa:s.nsa).isEmpty())return "لم يعرض الراوتر قفل 5G لهذا النمط.";
  return "";
 }
 Plan prior(Bands.State s){
  return new Plan(s.value(0),want[1].isEmpty()?"":s.lte,want[2].isEmpty()?"":s.value(2));
 }
 boolean matches(Bands.State s){
  if(!want[0].equals(s.value(0)))return false;
  for(int i=1;i<=2;i++)if(!want[i].isEmpty()&&(!want[i].equals(s.value(i))||!s.allowed(i).isEmpty()))return false;
  return true;
 }
 String codes(){
  ArrayList<String> a=new ArrayList<>();
  for(int k=1;k<=2;k++)for(int b:Bands.numbers(k,want[k]))a.add((k==1?"B":"n")+b);
  return String.join(" + ",a);
 }
 boolean send(Router r,Bands.State s,int[] order)throws Exception{
  for(int k:order){
   if(want[k].isEmpty()||want[k].equals(s.value(k)))continue;
   Bands.apply(r,s,k,want[k],()->{});
   for(int poll=0;poll<4;poll++){
    if(poll>0)Thread.sleep(700);
    s=Bands.read(r);
    if(want[k].equals(s.value(k))&&s.allowed(k).isEmpty())break;
   }
   if(!want[k].equals(s.value(k))||!s.allowed(k).isEmpty())return false;
  }
  return matches(Bands.read(r));
 }
 String execute(Router r,Bands.State start,Runnable save)throws Exception{
  Bands.State now=Bands.read(r);Plan prev=prior(start);
  if(!prev.matches(now)||!reason(now).isEmpty())return "تغيّرت الإعدادات أو تعذّر التحقق. لم يُرسل تعديل.";
  if(matches(now))return "الإعداد مطابق بالفعل";
  save.run();
  try{
   // Changing the bearer can reset either mask, even for single-generation plans.
   if(send(r,now,new int[]{0,1,2}))return "تم التحقق من الإعداد\n"+(codes().isEmpty()?preview():codes());
  }catch(Exception ignored){}
  try{
   Bands.State current=Bands.read(r);
   for(int i=0;i<=2;i++)if(!want[i].isEmpty()&&!current.value(i).equals(want[i])&&!current.value(i).equals(prev.want[i]))return "تغيّرت الإعدادات أثناء التطبيق. راجع إعداد الراوتر.";
   if(prev.send(r,current,new int[]{0,2,1}))return "لم يكتمل الطلب. تم التحقق من عودة الإعداد السابق.";
  }catch(Exception ignored){}
  return "لم يتأكد التطبيق أو الاسترجاع. راجع الإعدادات عبر واي فاي الراوتر.";
 }
}
