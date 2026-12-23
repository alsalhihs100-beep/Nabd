package local.mc;
import java.util.*;
import org.json.JSONObject;
final class Sample {
 final long time=System.currentTimeMillis();
 final String operator;
 final String mode,note,raw,gen,configured,legacyBand;final boolean inferred;
 final double[] db=new double[2];
 final String[] band=new String[2],freq=new String[2],ch=new String[2],pci=new String[2],snr=new String[2];
 final boolean[] present=new boolean[2];
 final String rsrq,ca,secondary,diagnostic;
 static String val(JSONObject j,String k){
  String s=j.optString(k,"").trim();
  if(s.length()>30||s.matches("(?i)-+|null|unknown|n/a|undefined|65535"))return "";
  return s;
 }
 static String num(double n){return Double.isNaN(n)?"—":java.math.BigDecimal.valueOf(n).setScale(1,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
 static String unit(String s,String u){return s.matches("-?[0-9]+(\\.[0-9]+)?")?s+" "+u:s;}
 Sample(JSONObject j){
  operator=Observed.operator(j);
  diagnostic=Carrier.report(j);
  Network n=new Network(j);gen=n.gen;inferred=n.inferred;configured=Bands.norm(0,val(j,"net_select"));legacyBand=n.band;raw=val(j,"network_type");
  present[0]=n.gen.contains("4G");present[1]=n.gen.contains("5G");
  String m=Radio.mode(raw);
  mode=m.isEmpty()||(!present[0]&&!present[1])?n.gen:m;
  note=present[0]||present[1]?n.note:(n.note+" "+n.band).trim();
  for(int i=0;i<2;i++){
   boolean nr=i==1;
   String full=nr||!present[1]?n.band:n.extra;
   band[i]=present[i]?full.split("   ·   ")[0]:"";
   db[i]=present[i]?Radio.db(val(j,nr?"Z5g_rsrp":"lte_rsrp")):Double.NaN;
   ch[i]=val(j,nr?"nr5g_action_channel":"wan_active_channel");
   if(!nr&&(ch[i].isEmpty()||ch[i].equals("0")&&!band[i].equals("B1")))ch[i]=val(j,"lte_ca_pcell_arfcn");
   if("0".equals(ch[i])&&!"B1".equals(band[i]))ch[i]="";
   if(present[i]&&!Network.valid(band[i])){
    String inferredBand=nr?"":Carrier.lteBand(ch[i]);
    full=inferredBand.isEmpty()?"":Network.show(inferredBand,"B");
    band[i]=inferredBand;
   }
   freq[i]=present[i]?Radio.frequency(full,ch[i]).replace("تردد القناة   ","قناة ").replace("تردد اسمي   ","اسمي "):"";
   if(nr&&present[i]&&band[i].isEmpty()&&!Carrier.nrFreq(ch[i]).isEmpty())freq[i]="قناة "+Carrier.nrFreq(ch[i]);
   pci[i]=val(j,nr?"nr5g_pci":"lte_pci");
   snr[i]=unit(val(j,nr?"Z5g_SINR":"lte_snr"),"dB");
  }
  secondary=present[0]?Carrier.secondary(j):"";
  rsrq=unit(val(j,"lte_rsrq"),"dB");ca=val(j,"wan_lte_ca");
 }
 String stamp(){return new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date(time));}
 String summary(){
  String s="MC801A  ·  "+stamp()+"\n"+mode+" "+note;
  for(int i=1;i>=0;i--)if(present[i])s+="\n"+(i==1?"5G":"4G")+"  "+band[i]+"  "+freq[i]+(Double.isNaN(db[i])?"":"  "+num(db[i])+" dBm");
  return s+(secondary.isEmpty()?"":"\n"+secondary);
 }
 static double[] stats(List<Sample> list,int i,int count){
  double sum=0,min=Double.MAX_VALUE,max=-Double.MAX_VALUE;int size=0;
  for(int j=Math.max(0,list.size()-count);j<list.size();j++){
   double v=list.get(j).db[i];if(Double.isNaN(v))continue;
   size++;sum+=v;min=Math.min(min,v);max=Math.max(max,v);
  }
  return size==0?new double[]{Double.NaN,Double.NaN,Double.NaN,0}:new double[]{min,sum/size,max,size};
 }
}
