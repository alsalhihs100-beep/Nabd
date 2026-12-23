package local.mc;
import java.util.*;
import org.json.JSONObject;

/** Only serving measurements, never configured lock masks. */
final class Observed {
 final LinkedHashSet<String> seen=new LinkedHashSet<>();
 final LinkedHashSet<String> extra=new LinkedHashSet<>();
 final LinkedHashSet<String> live=new LinkedHashSet<>();
 String operator="";
 static String operator(JSONObject j){
  String a=Sample.val(j,"rmcc"),b=Sample.val(j,"rmnc");
  if(!a.matches("[1-9][0-9]{2}")||!b.matches("[0-9]{1,3}"))return "";
  return a+"-"+(b.length()==1?"0":"")+b;
 }
 String name(){
  switch(operator){
   case "420-01":return "STC";
   case "420-03":return "Mobily";
   case "420-04":return "Zain";
   default:return operator;
  }
 }
 boolean accept(Sample s){
  live.clear();extra.clear();
  if(s==null)return false;
  boolean changed=!operator.equals(s.operator);
  if(changed||s.operator.isEmpty())seen.clear();
  operator=s.operator;
  if(!s.inferred){
   if(s.present[0]&&s.band[0].matches("B[1-9][0-9]?"))live.add(s.band[0]);
   if(s.present[0]&&(Carrier.active(s.ca)||s.ca.isEmpty())){
    for(String part:s.secondary.split("[+]")){
     String b=part.trim().split(" ")[0];
     if(b.matches("B[1-9][0-9]?")&&!live.contains(b)){if(Carrier.active(s.ca))live.add(b);else extra.add(b);}
    }
   }
   if(s.present[1]&&s.band[1].matches("n[1-9][0-9]{0,2}"))live.add(s.band[1]);
  }
  seen.addAll(live);return changed;
 }
 void reset(){seen.clear();live.clear();extra.clear();operator="";}
 TreeSet<Integer> values(boolean lte){
  TreeSet<Integer> result=new TreeSet<>();
  for(String code:seen)if(code.startsWith(lte?"B":"n")){
   int n=Integer.parseInt(code.substring(1));if(!lte||n<=64)result.add(n);
  }
  return result;
 }
}
