package local.mc;
import org.json.JSONObject;
import java.util.Locale;
import java.util.regex.*;
final class Network {
 String gen="",band="",extra="";
 static String get(JSONObject o,String key){
  String s=o.optString(key,"").trim();
  return s.length()>36||s.matches("(?i)0|-+|null|unknown|none|n/a|65535|undefined")?"":s;
 }
 static String show(String raw,String prefix){
  if(raw.isEmpty())return "غير متاح";
  Matcher m=Pattern.compile("(?i)^(?:LTE|NR5G|NR|5G|4G)?[ _-]*(?:BAND|B|N)?[ _-]*([1-9][0-9]{0,2})$").matcher(raw);
  if(!m.matches())return raw;
  if(!matchesRadio(raw,prefix))return "غير متاح";
  int n=Integer.parseInt(m.group(1));
  String code=prefix+n;
  int f=0;
  switch(code){
   case "B1":case "n1":f=2100;break;
   case "B3":case "n3":f=1800;break;
   case "B5":case "n5":f=850;break;
   case "B7":case "n7":case "B38":case "n38":f=2600;break;
   case "B8":case "n8":f=900;break;
   case "B20":case "n20":f=800;break;
   case "B28":case "n28":f=700;break;
   case "B40":case "n40":f=2300;break;
   case "B41":case "n41":f=2500;break;
   case "n77":f=3700;break;
   case "n78":f=3500;break;
  }
  return code+(f==0?"":"   ·   "+f+" MHz");
 }
 static boolean matchesRadio(String raw,String prefix){
  String code=raw.toUpperCase(Locale.US).replaceAll("[ _-]","");
  if(code.startsWith("NR")||code.startsWith("5G")||code.matches("N[0-9]+"))return prefix.equals("n");
  if(code.startsWith("LTE")||code.startsWith("4G")||code.matches("B[0-9]+"))return prefix.equals("B");
  return true;
 }
 boolean inferred;
 String note="";
 static boolean signal(String raw){
  try{double db=Double.parseDouble(raw.toLowerCase(Locale.US).replace("dbm","").trim());return db>=-156&&db<=-25;}catch(Exception e){return false;}
 }
 static boolean valid(String s){return s.matches("(?i)(?:LTE|NR5G|NR|5G|4G)?[ _-]*(?:BAND|B|N)?[ _-]*[1-9][0-9]{0,2}");}
 Network(JSONObject o){
  String t=get(o,"network_type").toUpperCase(Locale.US).replaceAll("[ _-]","");
  String b=get(o,"wan_active_band"),n=get(o,"nr5g_action_band");
  String primary=get(o,"lte_ca_pcell_band");
  if(!matchesRadio(b,"B"))b="";
  if(!matchesRadio(n,"n"))n="";
  boolean legacy=t.equals("GERAN")||t.equals("UTRAN")||t.contains("HS");
  if(!legacy&&!valid(b)&&matchesRadio(primary,"B")&&valid(primary)&&!t.contains("GSM")&&!t.contains("UMTS")&&!t.contains("WCDMA")&&!t.contains("EDGE")&&!t.contains("GPRS")&&!t.startsWith("HS")&&!t.startsWith("2G")&&!t.startsWith("3G"))b=primary;
  if(t.contains("SEARCH")||t.contains("SCANNING")||t.equals("REGISTERING")||t.equals("CONNECTING")){gen="جارٍ البحث";return;}
  if(t.contains("NOSERVICE")||t.equals("OFFLINE")||t.equals("NONETWORK")||t.equals("NOTREGISTERED")||t.equals("DISCONNECTED")||t.equals("NOSIGNAL")){gen="لا توجد خدمة";return;}
  if(t.contains("LIMITEDSERVICE")){gen="خدمة محدودة";return;}
  boolean dual=t.contains("ENDC")||t.contains("NSA")||((t.contains("LTE")||t.contains("4G"))&&(t.contains("5G")||t.contains("NR")));
  if(dual||t.equals("SA")||t.equals("SANR")||t.startsWith("NR")||t.contains("5G")){
   gen=dual?"5G + 4G":"5G";band=show(n,"n");
   if(dual)extra=show(b,"B");
  }else if(t.contains("LTE")||t.startsWith("4G")){
   gen="4G";band=show(b,"B");
  }else if(t.contains("UMTS")||t.contains("WCDMA")||t.contains("HS")||t.startsWith("3G")||t.equals("UTRAN")||t.equals("HSPA+")){
   gen="3G";band=b.matches("(?i)(?:LTE|NR|B[0-9]|N[0-9]).*")?"":b;
  }else if(t.contains("GSM")||t.contains("GPRS")||t.contains("EDGE")||t.startsWith("2G")||t.equals("GERAN")){
   gen="2G";band=b.matches("(?i)(?:LTE|NR|B[0-9]|N[0-9]).*")?"":b;
  }else{
   boolean lte=signal(get(o,"lte_rsrp")),nr=signal(get(o,"Z5g_rsrp"));
   boolean lb=valid(b)&&!b.toUpperCase(Locale.US).startsWith("N")&&(lte||b.toUpperCase(Locale.US).matches("^(B|LTE|4G).*")||valid(primary));
   boolean nb=valid(n);
   if(lte||nr||lb||nb){
    inferred=true;
    boolean has5=nr||nb,has4=lte||lb;
    gen=has5?(has4?"5G + 4G":"5G"):"4G";
    band=has5?show(nb?n:"","n"):show(lb?b:"","B");
    if(has4&&has5)extra=show(lb?b:"","B");
    note="تقدير من القياسات المتاحة";
   }else{
    gen="الجيل غير محدد";
    if(!b.isEmpty())band=b;
    note=t.isEmpty()?"لم يرسل الراوتر نوع الشبكة":"رمز الشبكة من الراوتر  "+get(o,"network_type");
   }
  }
 }
}
