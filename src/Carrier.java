package local.mc;
import org.json.JSONObject;
import java.util.*;
final class Carrier{
 static String lteBand(String ch){
  if(!ch.matches("[1-9][0-9]{0,5}"))return "";
  int n=Integer.parseInt(ch);
  for(int[] row:Radio.lte)if(n>=row[1]&&n<=row[2])return "B"+row[0];
  return "";
 }
 static String nrFreq(String ch){
  if(!ch.matches("[1-9][0-9]{4,6}"))return "";
  int n=Integer.parseInt(ch);
  if(n>=2016667)return "";
  return java.math.BigDecimal.valueOf(n<600000?5*n:3000000+15*(n-600000),3).stripTrailingZeros().toPlainString()+" MHz";
 }
 static boolean active(String flag){
  return flag.matches("(?i)1|active|ca_active|activated|ca_activated");
 }
 static String secondary(JSONObject j){
  String raw=j.optString("lte_multi_ca_scell_info","");
  LinkedHashSet<String> values=new LinkedHashSet<>();
  if(raw.length()<1024)for(String line:raw.split(";")){
   String[] item=line.split(",",-1);
   if(item.length<5)continue;
   String ch=item[4].trim(),band=lteBand(ch);
   if(band.isEmpty())band=item[3].trim();
   if(!Network.valid(band))continue;
   String full=Network.show(band,"B"),code=full.split("   ·   ")[0];
   if(!code.matches("B[0-9]{1,2}"))continue;
   String exact=Radio.freq(code,ch);
   values.add(exact.isEmpty()?full.replace("   ·   "," ≈ "):code+"  "+exact);
  }
  String single=Network.get(j,"lte_ca_scell_band");
  if(values.isEmpty()&&active(Network.get(j,"wan_lte_ca"))){
   for(String token:single.split("[,;+|]")){
    if(!Network.valid(token.trim()))continue;
    String code=Network.show(token.trim(),"B");
    if(code.startsWith("B"))values.add(code.replace("   ·   "," ≈ "));
   }
  }
  StringBuilder out=new StringBuilder();
  for(String v:values){if(out.length()>0)out.append("  +  ");out.append(v);}
  return out.toString();
 }
 static String report(JSONObject j){
  StringBuilder b=new StringBuilder();
  for(String k:"network_type wan_active_band wan_active_channel lte_ca_pcell_band lte_ca_pcell_arfcn lte_rsrp wan_lte_ca lte_ca_scell_band nr5g_action_band nr5g_action_channel Z5g_rsrp".split(" ")){
   String v=Sample.val(j,k);b.append(k+" = "+(v.isEmpty()?"—":v)+"\n");
  }
  return b.toString();
 }
}
