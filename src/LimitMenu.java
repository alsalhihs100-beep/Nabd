package local.mc;
import java.net.*;
import java.io.*;
import java.util.regex.*;
import java.util.Locale;
final class LimitMenu{
 static final String NA="تعذّرت قراءة قائمة هذا الإصدار. دعم التقييد غير محسوم.";
 static String device(String source){
  Matcher mat=Pattern.compile("(?i)[\\x22']?\\bDEVICE[\\x22']?\\s*:\\s*[\\x22']([a-zA-Z0-9_-]{1,40}(?:/[a-zA-Z0-9_-]{1,40})?)[\\x22']").matcher(source);
  return mat.find()?mat.group(1):"";
 }
 static String menu(String model,String mode){
  if(model.isEmpty())return "";
  String file="menu.js";
  if(model.toLowerCase(Locale.US).startsWith("cpe/")){
   if(mode.isEmpty())return "";
   file=mode.equals("LTE_BRIDGE")?"menu_bridge.js":mode.matches("AUTO_PPPOE|AUTO_DHCP|PPPOE|DHCP|STATIC")?"menu_pppoe.js":"menu_4ggateway.js";
  }
  return "js/config/"+model+"/"+file;
 }
 static String evaluate(String js){
  if(js==null||js.trim().startsWith("<")||js.length()<30)return NA;
  String clean=js.replaceAll("(?s)/\\*.*?\\*/","").replaceAll("(?m)//[^\\n]*","").toLowerCase(Locale.US);
  if(!clean.matches("(?s).*(define\\s*\\(|module\\.exports|menu\\s*[:=]|[\\x22'](?:id|hash|path)[\\x22']\\s*:).*"))return NA;
  String compact=clean.replaceAll("[ _-]","");
  for(String key:new String[]{"bandwidthcontrol","bandwidthlimit","speedlimit","ratelimit","trafficshaping","limitbandwidth","limitspeed","تحديدالسرعة","تقييدالسرعة"}){
   if(compact.contains(key))return "ظهر اسم متعلق بتقييد السرعة في القائمة ("+key+"). لم يتأكد دعم الحد المشترك.";
  }
  if(compact.contains("qos"))return "ظهر QoS في القائمة. قد يخص الأولوية فقط. الحد المشترك غير مؤكّد.";
  return "لم يظهر خيار لتقييد السرعة في القائمة المقروءة. قد تختلف أسماء الخيارات في هذا الإصدار.";
 }
 static String load(String path)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL("http://192.168.0.1/"+path).openConnection(Proxy.NO_PROXY);
  try{
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(3000);h.setReadTimeout(3500);h.setUseCaches(false);
   if(h.getResponseCode()!=200)return "";
   try(InputStream in=h.getInputStream()){
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
    while((n=in.read(buf))!=-1){if(out.size()+n>524288)return "";out.write(buf,0,n);}
    return out.toString("UTF-8");
   }
  }finally{h.disconnect();}
 }
 static String read(Router router){
  try{
   String model=device(load("js/config/config.js"));
   if(model.isEmpty())return NA;
   String mode=router.part("opms_wan_mode").optString("opms_wan_mode","").trim();
   String path=menu(model,mode);
   return path.isEmpty()?NA:evaluate(load(path));
  }catch(Exception e){return NA;}
 }
}
