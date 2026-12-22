package local.mc;
final class ScreenState {
 final String title,description;
 final boolean cards,legacy,verified;
 static String generation(String setting){
  if("Only_GSM".equals(setting))return "2G";
  if("Only_WCDMA".equals(setting))return "3G";
  if("Only_LTE".equals(setting))return "4G";
  if("Only_5G".equals(setting))return "5G";
  return "";
 }
 ScreenState(String requested,String saved,Sample s){
  String config=saved.isEmpty()?requested:saved;
  String expected=generation(config);
  boolean mismatch=!requested.isEmpty()&&!saved.isEmpty()&&!requested.equals(saved);
  boolean constrained=!expected.isEmpty();
  boolean compatible=!constrained||expected.equals(s.gen)&&!s.inferred;
  boolean registered=s.present[0]||s.present[1]||"2G".equals(s.gen)||"3G".equals(s.gen);
  if("LTE_AND_5G".equals(config))compatible=s.present[0]&&s.present[1];
  if("WCDMA_AND_LTE".equals(config))compatible="3G".equals(s.gen)||"4G".equals(s.gen);
  verified=registered&&!s.inferred&&!saved.isEmpty()&&!mismatch&&compatible;
  title=s.mode;
  String line=s.note;
  if(constrained){
   String source=saved.isEmpty()?"الاختيار غير مؤكّد":"إعداد الراوتر";
   if(s.inferred)line=source+" • الاتصال غير مؤكّد";
   else if(compatible)line=source+" • الاتصال الحالي ‎"+s.mode;
   else line=(saved.isEmpty()?"لم يتأكد طلب ":"الإعداد المحفوظ ")+expected+" • الاتصال الحالي ‎"+s.mode;
  }
  if(!mismatch&&"LTE_AND_5G".equals(config)&&!verified&&!requested.isEmpty())
   line="لم يتأكد الاتصال المزدوج • "+s.mode;
  if(mismatch)line="لم يثبت اختيار "+Bands.label(0,requested)+"\n"+(constrained?line:"الاتصال الحالي ‎"+s.mode);
  if(!constrained&&!requested.isEmpty()&&saved.isEmpty())line="لم يتأكد الحفظ • "+line;
  description=line;
  cards=(s.present[0]||s.present[1]);
  legacy=(s.gen.equals("2G")||s.gen.equals("3G"));
 }
}
