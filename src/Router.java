package local.mc;
import java.net.*;
import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import org.json.JSONObject;

class Router {
 android.net.Network wifi;
 private final String base;
 private final CookieManager jar=new CookieManager(null,CookiePolicy.ACCEPT_ORIGINAL_SERVER);
 String note="لم يؤكد الراوتر الدخول.";
 String stage="تهيئة الدخول";
 String reason(Exception e){
  if(e instanceof java.net.SocketTimeoutException)return stage+" • انتهت مهلة الرد. تحقق من اتصال الواي فاي.";
  if(e instanceof ProtocolException)return stage+" • "+(e.getMessage()!=null&&(e.getMessage().matches("HTTP [0-9]{3}")||e.getMessage().startsWith("لم يرسل الراوتر"))?e.getMessage():"استجابة غير متوافقة");
  if(e instanceof org.json.JSONException)return stage+" • رد غير متوقع من الراوتر.";
  return stage+" • تعذّر الاتصال. تأكد أنك على شبكة الراوتر 192.168.0.1.";
 }
 Router(){base="http://192.168.0.1/";}
 static String sha(String s)throws Exception{
  byte[] hash=MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
  StringBuilder b=new StringBuilder();
  for(byte x:hash)b.append(String.format(Locale.US,"%02X",x&255));
  return b.toString();
 }
 JSONObject request(String cmd,String body)throws Exception{
  URL url=new URL(base+"goform/goform_"+cmd+"_cmd_process"+(body==null?"?isTest=false&cmd=LD":""));
  return exchange(url,body);
 }
 JSONObject exchange(URL url,String body)throws Exception{
  HttpURLConnection c=(HttpURLConnection)(wifi==null?url.openConnection(Proxy.NO_PROXY):wifi.openConnection(url,Proxy.NO_PROXY));
  try{
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(3500);c.setReadTimeout(4000);c.setUseCaches(false);
   c.setRequestProperty("Referer",base);
   c.setRequestProperty("Accept","application/json, text/plain, */*");
   c.setRequestProperty("X-Requested-With","XMLHttpRequest");
   if(body!=null)c.setRequestProperty("Origin",base.substring(0,base.length()-1));
   for(Map.Entry<String,List<String>> e:jar.get(url.toURI(),Collections.<String,List<String>>emptyMap()).entrySet())
    for(String v:e.getValue())c.addRequestProperty(e.getKey(),v);
   if(body!=null){
    c.setDoOutput(true);c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
    byte[] bytes=body.getBytes("UTF-8");c.setFixedLengthStreamingMode(bytes.length);
    OutputStream o=c.getOutputStream();o.write(bytes);o.close();
   }
   int http=c.getResponseCode();if(http!=200)throw new ProtocolException("HTTP "+http);
   jar.put(url.toURI(),c.getHeaderFields());
   InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream();
   byte[] buf=new byte[1024];int n;
   while((n=in.read(buf))!=-1){if(b.size()+n>32768)throw new ProtocolException();b.write(buf,0,n);}
   in.close();return new JSONObject(b.toString("UTF-8").replace("\uFEFF","").trim());
  }finally{c.disconnect();}
 }
 boolean login(String pass)throws Exception{
  String ld=request("get",null).optString("LD","");
  if(ld.isEmpty()||ld.equalsIgnoreCase("null")||ld.length()>256)throw new ProtocolException("لم يرسل الراوتر بيانات تهيئة الدخول. لم تُرسل كلمة المرور.");
  stage="تسجيل الدخول";
  JSONObject res=request("set","isTest=false&goformId=LOGIN&password="+sha(sha(pass)+ld));
  String code=res.optString("result","").trim();
  if(!"0".equals(code)&&!"success".equalsIgnoreCase(code)){
   note=code.matches("-?[0-9]{1,5}")?"لم يقبل الراوتر الدخول. رمز الرد "+code+"، تحقق من كلمة مرور الإدارة.":"رد تسجيل الدخول غير معروف. قد تختلف طريقة الدخول في هذا الإصدار.";
   return false;
  }
  if(jar.getCookieStore().getCookies().isEmpty()){
   note="أفاد الراوتر بنجاح الدخول لكن لم يرسل جلسة. جرّب القراءة دون دخول.";return false;
  }
  return true;
 }
 JSONObject part(String keys){
  try{return settings(keys);}catch(Exception e){return new JSONObject();}
 }
 static JSONObject combine(JSONObject first,JSONObject more)throws Exception{
  String a=Network.get(first,"network_type"),b=Network.get(more,"network_type");
  if(!a.isEmpty()&&!b.isEmpty()&&!a.equalsIgnoreCase(b))return more;
  for(Iterator<String> it=more.keys();it.hasNext();){
   String k=it.next();String v=more.optString(k,"").trim();
   if(v.isEmpty()||v.equalsIgnoreCase("null"))continue;
   if(Network.get(first,k).isEmpty()||k.endsWith("rsrp")&&!Network.signal(Network.get(first,k))&&Network.signal(v))first.put(k,v);
  }
  return first;
 }
 JSONObject read()throws Exception{
  String main="network_type,wan_active_band,lte_rsrp,lte_rsrq,lte_snr,lte_pci,nr5g_action_band,Z5g_rsrp,Z5g_SINR,nr5g_pci,wan_lte_ca";
  JSONObject data=part(main);
  String detail="network_type,wan_active_band,nr5g_action_band,lte_ca_pcell_band,wan_active_channel,nr5g_action_channel,lte_ca_pcell_arfcn,net_select,cell_id,rmcc,rmnc,lte_tac,tac,nr5g_cell_id,nr5g_tac";
  JSONObject old=data;
  data=combine(data,part(detail));
  if(data!=old||Network.get(data,"network_type").isEmpty())data=combine(data,part(main));
  Network n=new Network(data);
  if(n.gen.contains("4G")){
   if(!Network.valid(Network.get(data,"wan_active_band"))||!Network.signal(Network.get(data,"lte_rsrp"))||Network.get(data,"wan_active_channel").isEmpty())
    data=combine(data,part("network_type,wan_active_band,wan_active_channel,lte_rsrp,lte_pci,lte_snr,lte_rsrq"));
   JSONObject ca=part("network_type,lte_ca_pcell_band,lte_ca_pcell_arfcn,lte_multi_ca_scell_info,lte_ca_scell_band,wan_lte_ca");
   if(Network.get(ca,"lte_multi_ca_scell_info").isEmpty()&&
     (Carrier.active(Network.get(data,"wan_lte_ca"))||Network.get(ca,"wan_lte_ca").isEmpty())){
    ca=combine(ca,part("network_type,wan_lte_ca,lte_multi_ca_scell_info"));
   }
   data=combine(data,ca);
   if(!Network.get(ca,"wan_lte_ca").isEmpty())data.put("wan_lte_ca",ca.optString("wan_lte_ca"));
   if(Network.get(data,"wan_active_channel").isEmpty()&&Network.get(data,"lte_ca_pcell_arfcn").isEmpty()&&!Network.valid(Network.get(data,"wan_active_band")))
    data=combine(data,part("network_type,wan_active_channel,wan_active_band"));
  }
  if(n.gen.contains("5G")&&(Network.get(data,"nr5g_action_channel").isEmpty()||!Network.signal(Network.get(data,"Z5g_rsrp"))))
   data=combine(data,part("network_type,nr5g_action_band,nr5g_action_channel,Z5g_rsrp,Z5g_SINR,nr5g_pci"));
  if(Observed.operator(data).isEmpty())data=combine(data,part("network_type,rmcc,rmnc"));
  return data;
 }
 JSONObject settings(String keys)throws Exception{return exchange(new URL(base+"goform/goform_get_cmd_process?isTest=false&multi_data=1&cmd="+keys),null);}
 void clear(){jar.getCookieStore().removeAll();}
}
