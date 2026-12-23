package local.mc;
import org.json.JSONObject;
import java.util.*;
import java.math.BigInteger;
import java.net.*;
final class Bands{
 static final String[] modes={"WL_AND_5G","Only_GSM","Only_WCDMA","Only_LTE","LTE_AND_5G","Only_5G","WCDMA_AND_LTE"};
 static final String[] names={"تلقائي  ·  3G / 4G / 5G","2G فقط","3G فقط","4G فقط","5G مع 4G  ·  NSA","5G فقط  ·  SA","3G مع 4G"};
 static final String[] labels={"جيل الشبكة","نطاقات 4G","نطاقات 5G"};
 static final String[] cmds={"SET_BEARER_PREFERENCE","BAND_SELECT","WAN_PERFORM_NR5G_BAND_LOCK"};
 static final String[] args={"BearerPreference","is_gw_band=0&gw_band_mask=0&is_lte_band=1&lte_band_mask","nr5g_band_mask"};
 static final String[] keys={"net_select","lte_band_lock","nr5g_nsa_band_lock","nr5g_sa_band_lock"};
 static final String fields="net_select,net_select_mode,lte_band_lock,nr5g_nsa_band_lock,nr5g_sa_band_lock";
 static final class State{
  final String mode,op,lte,nsa,sa;
  State(JSONObject j){mode=j.optString("net_select","").trim();op=j.optString("net_select_mode","").trim();lte=norm(1,j.optString(keys[1],""));nsa=norm(2,j.optString(keys[2],""));sa=norm(2,j.optString(keys[3],""));}
  String value(int kind){return kind==0?norm(0,mode):kind==1?lte:mode.equalsIgnoreCase("Only_5G")?sa:nsa;}
  String allowed(int k){
   if(k==0&&value(0).isEmpty())return mode.isEmpty()?"لم يرسل الراوتر إعداد الجيل • أعد تسجيل الدخول":"رمز الجيل غير معروف: "+(mode.matches("[a-zA-Z0-9_-]{1,32}")?mode:"—");
   if(value(k).isEmpty())return "تعذّرت قراءة "+labels[k];
   if(k==0&&op.toLowerCase(Locale.US).contains("manual"))return "ألغِ اختيار المشغّل اليدوي أولًا.";
   if(k==2&&!sa.isEmpty()&&!nsa.isEmpty()&&!sa.equals(nsa))return "نطاقات SA وNSA مختلفة. تعذّر ضمان استرجاعهما معًا.";
   return "";
  }
 }
 static String norm(int kind,String s){
  s=s.trim();
  try{
   if(kind==0){for(String alias:new String[]{"4G_AND_5G","AUTO","GSM_AND_WCDMA"})if(alias.equalsIgnoreCase(s))return alias;for(String m:modes)if(m.equalsIgnoreCase(s))return m;return "";}
   if(kind==1){
    if(!s.matches("(?i)(0x)?[a-f0-9]{1,16}"))return "";
    BigInteger m=new BigInteger(s.replaceFirst("(?i)^0x",""),16);
    return m.signum()==0?"":"0x"+String.format(Locale.US,"%012X",m);
   }
   s=s.replaceAll("[,;]+$","").replace(';',',');
   TreeSet<Integer> t=new TreeSet<>();
   for(String p:s.replaceAll("\\s","").split(",",-1)){
    p=p.replaceFirst("(?i)^n","");if(!p.matches("[1-9][0-9]{0,2}"))return "";t.add(Integer.parseInt(p));
   }
   return t.toString().replaceAll("[\\[\\] ]","");
  }catch(Exception e){return "";}
 }
 static ArrayList<Integer> numbers(int k,String s){
  ArrayList<Integer> v=new ArrayList<>();
  if(!s.isEmpty()){
   if(k==1){BigInteger mask=new BigInteger(s.substring(2),16);for(int i=0;i<mask.bitLength();i++)if(mask.testBit(i))v.add(i+1);}
   else for(String a:s.split(","))v.add(Integer.valueOf(a));
  }return v;
 }
 static String encode(int k,List<Integer> nums){
  if(nums.isEmpty())return "";
  if(k==1){BigInteger m=BigInteger.ZERO;for(int num:nums)m=m.setBit(num-1);return norm(k,"0x"+m.toString(16));}
  return norm(k,nums.toString().replaceAll("[\\[\\] ]",""));
 }
 static String label(int k,String val){
  if(k==0){if("4G_AND_5G".equals(val))return "4G / 5G";if("AUTO".equals(val))return "تلقائي";if("GSM_AND_WCDMA".equals(val))return "2G / 3G";int i=Arrays.asList(modes).indexOf(val);return i<0?"غير معروف":names[i];}
  StringBuilder b=new StringBuilder();for(int n:numbers(k,val)){if(b.length()>0)b.append(" + ");b.append(k==1?"B":"n").append(n);}return b.toString();
 }
 static JSONObject complete(Router r,JSONObject j)throws Exception{
  State first=new State(j);
  for(int i=0;i<4;i++){
   String value=i==0?first.value(0):i==1?first.lte:i==2?first.nsa:first.sa;
   if(!value.isEmpty())continue;
   try{
    JSONObject one=r.settings(i==0?"net_select,net_select_mode":keys[i]);
    String raw=one.optString(keys[i],"");
    if(!norm(Math.min(i,2),raw).isEmpty())j.put(keys[i],raw);
    if(i==0&&!one.optString("net_select_mode","").isEmpty())j.put("net_select_mode",one.optString("net_select_mode"));
   }catch(Exception ignored){}
  }
  if(norm(0,j.optString("net_select","")).isEmpty()){
   for(String query:new String[]{"net_select","network_type,net_select","network_type,wan_active_band,nr5g_action_band,lte_ca_pcell_band,wan_active_channel,nr5g_action_channel,lte_ca_pcell_arfcn,net_select,cell_id,rmcc,rmnc,lte_tac,tac,nr5g_cell_id,nr5g_tac"}){
    JSONObject response=r.part(query);
    String raw=response.optString("net_select","").trim();
    if(!raw.isEmpty())j.put("net_select",raw);
    if(!norm(0,raw).isEmpty())break;
   }
  }
  return j;
 }
 static State read(Router r)throws Exception{
  JSONObject j;
  try{j=r.settings(fields);}catch(java.net.ProtocolException e){j=new JSONObject();}
  return new State(complete(r,j));
 }
 static String md(String text)throws Exception{
  byte[] x=java.security.MessageDigest.getInstance("MD5").digest(text.getBytes("UTF-8"));
  return String.format(Locale.US,"%032x",new BigInteger(1,x));
 }
 static String apply(Router r,State before,int k,String target,Runnable backup)throws Exception{
  return apply(r,before,k,target,backup,false);
 }
 static String apply(Router r,State before,int k,String target,Runnable backup,boolean trial)throws Exception{
  if(k<0||k>2||target.isEmpty()||!target.equals(norm(k,target))||!before.allowed(k).isEmpty())return "اختيار غير صالح";
  if(before.value(k).equals(target))return "الإعداد مطابق بالفعل";
  JSONObject j=r.settings(fields+",wa_inner_version,cr_version,RD");
  State check=new State(complete(r,j));
  if(!check.allowed(k).isEmpty()||!before.value(0).equals(check.value(0))||!before.value(k).equals(check.value(k)))return "تغيّرت الإعدادات. أعد فتح القائمة.";
  String v=j.optString("wa_inner_version",""),c=j.optString("cr_version",""),rd=j.optString("RD","");
  if(v.isEmpty()||rd.isEmpty()||!j.has("cr_version")||j.isNull("RD")||j.isNull("wa_inner_version"))return "الراوتر لم يؤكد دعم التعديل. لم يُرسل تغيير.";
  String form="isTest=false&goformId="+cmds[k]+"&"+args[k]+"="+URLEncoder.encode(target,"UTF-8")+"&AD="+md(md(v+c)+rd);
  backup.run();
  JSONObject answer=r.request("set",form);
  String result=answer.optString("result","");
  if(!"success".equalsIgnoreCase(result)&&!"0".equals(result))return "لم يؤكد الراوتر قبول الطلب. راجع الإعداد الحالي.";
  if(trial&&k==0&&Legacy.isLegacy(target))return Legacy.ACCEPTED;
  Thread.sleep(1200);
  State after=read(r);
  if(!target.equals(after.value(k))||k==2&&!after.allowed(2).isEmpty())return "استلم الراوتر الطلب ولم يتأكد الحفظ. راجع الإعداد قبل المحاولة مجددًا.";
  return "تم التحقق من الإعداد\n"+label(k,target);
 }
}
