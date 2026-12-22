package local.mc;
final class Readout{
 static final String[] names={"النطاق","القوة","التردد","الوضوح","الخلية","القناة","الجودة"};
 static final String[] hints={
  "B نطاق الجيل الرابع، و n نطاق الجيل الخامس.",
  "RSRP • كلما اقتربت القوة من الصفر كانت الإشارة أقوى.",
  "MHz • الرمز ≈ يعني ترددًا اسميًا لا قياس القناة.",
  "SNR للرابع وSINR للخامس • القيمة الأعلى أفضل.",
  "PCI • معرّف الخلية الراديوي. قد يتكرر بين الأبراج.",
  "رقم القناة الذي يرسله الراوتر، وليس التردد بالميجاهرتز.",
  "RSRQ • جودة إشارة الجيل الرابع. الأقرب للصفر أفضل."};
 static String field(Sample s,int row,int i){
  if(!s.present[i])return "—";
  String v="";
  switch(row){
   case 0:v=s.band[i];break;
   case 1:v=Double.isNaN(s.db[i])?"":Sample.num(s.db[i])+" dBm";break;
   case 2:v=s.freq[i].replace("قناة ","").replace("اسمي ","≈ ").replace("‎","");break;
   case 3:v=s.snr[i];break;
   case 4:v=s.pci[i];break;
   case 5:v=s.ch[i];break;
   case 6:v=i==0?s.rsrq:"";break;
  }
  return v.isEmpty()?"—":v;
 }
 static String lead(Sample s){
  if("2G".equals(s.gen))return "الجيل الثاني";
  if("3G".equals(s.gen))return "الجيل الثالث";
  if(s.inferred)return "تقدير";
  if(s.present[0]&&s.present[1])return "اتصال مزدوج";
  if(s.present[1])return s.mode.contains("SA")?"اتصال مستقل":"الجيل الخامس";
  return s.present[0]?"الجيل الرابع":"الشبكة";
 }
 static int nearest(float ratio,int count){
  if(count<=0)return -1;
  return Math.max(0,Math.min(count-1,Math.round(Math.max(0,Math.min(1,ratio))*(count-1))));
 }
}
