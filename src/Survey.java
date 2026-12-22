package local.mc;
import java.util.*;
import org.json.*;
final class Survey{
 static String change(Sample a,Sample b){
  if(a==null)return "";
  if(!a.mode.equals(b.mode)||!Arrays.equals(a.band,b.band))return "تغيّرت الشبكة  •  "+b.mode+"  "+b.band[1]+" "+b.band[0];
  for(int i=1;i>=0;i--)if(a.db[i]-b.db[i]>=8)return "تراجعت إشارة "+(i==1?"5G":"4G")+" بمقدار ‎"+Sample.num(a.db[i]-b.db[i])+" dB";
  return "";
 }
}
