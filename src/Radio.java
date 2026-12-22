package local.mc;
import java.util.Locale;
import org.json.JSONObject;
final class Radio {
 static String mode(String raw){
  String t=raw.toUpperCase(Locale.US).replaceAll("[ _-]","");
  if(t.contains("ENDC")||t.contains("NSA"))return "5G NSA  +  4G";
  if(t.matches("(NR|NR5G|5G)?SA|SA5G|SANR"))return "5G SA";
  return "";
 }
 static double db(String raw){
  if(!Network.signal(raw))return Double.NaN;
  return Double.parseDouble(raw.toLowerCase(Locale.US).replace("dbm","").trim());
 }
 static String quality(double x){return Double.isNaN(x)?"لا توجد قراءة":x>=-80?"ممتازة":x>=-90?"جيدة":x>=-100?"متوسطة":"ضعيفة";}
 static final int[][] lte={{1,0,599,2110},{2,600,1199,1930},{3,1200,1949,1805},{4,1950,2399,2110},{5,2400,2649,869},{7,2750,3449,2620},{8,3450,3799,925},{20,6150,6449,791},{28,9210,9659,758},{38,37750,38249,2570},{40,38650,39649,2300},{41,39650,41589,2496}};
 static String freq(String band,String raw){
  if(!raw.matches("[0-9]{1,7}"))return "";
  int n=Integer.parseInt(raw);int k=0;
  if(band.equals("n78")&&n>=620000&&n<=653333)k=3000000+15*(n-600000);
  if(band.equals("n77")&&n>=620000&&n<=680000)k=3000000+15*(n-600000);
  if(band.equals("n41")&&n>=499200&&n<=537999&&n%3==0)k=5*n;
  if(band.equals("n28")&&n>=151600&&n<=160600&&n%20==0)k=5*n;
  if(band.equals("n1")&&n>=422000&&n<=434000&&n%20==0)k=5*n;

  for(int[] r:lte)if(band.equals("B"+r[0])&&n>=r[1]&&n<=r[2])k=r[3]*1000+100*(n-r[1]);
  if(k==0)return "";
  return java.math.BigDecimal.valueOf(k,3).stripTrailingZeros().toPlainString()+" MHz";
 }
 static String frequency(String b,String ch){
  String[] parts=b.split("   ·   ");
  String exact=freq(parts[0],ch);
  return !exact.isEmpty()?"تردد القناة   ‎"+exact:parts.length>1?"تردد اسمي   ‎"+parts[1]:"";
 }
}
