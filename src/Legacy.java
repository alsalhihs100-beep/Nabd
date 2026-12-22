package local.mc;
final class Legacy{
 static boolean isLegacy(String mode){return "Only_GSM".equals(mode)||"Only_WCDMA".equals(mode);}
 static String check(Router router,String target,String previous,int attempts,long delay)throws Exception{
  String expected=ScreenState.generation(target);
  if(!isLegacy(target)||previous.isEmpty()||target.equals(previous))return "تحقّق من حالة الشبكة";
  int hits=0;String observed="";
  for(int j=0;j<attempts;j++){
   Thread.sleep(delay);
   Network net=new Network(router.part("network_type,net_select,wan_active_band"));
   if(!net.inferred)observed=net.gen;
   if(!net.inferred&&expected.equals(net.gen)){
    if(++hits>=2)return "رصد الراوتر اتصال "+expected+" في قراءتين متتاليتين. لم يتم اختبار الإنترنت.";
   }else hits=0;
  }
  Bands.State current=Bands.read(router);
  if(previous.equals(current.value(0)))return "لم يثبت الاتصال. الإعداد السابق مفعّل.";
  if(!target.equals(current.value(0))||!current.allowed(0).isEmpty())return "لم يتأكد تسجيل "+expected+" • آخر قراءة "+observed+"\n"+(current.value(0).isEmpty()?current.allowed(0):"الإعداد الآن "+Bands.label(0,current.value(0)))+"\nلم يُرسل أمر استرجاع لتجنّب تغيير إعداد غير معروف.";
  Bands.apply(router,current,0,previous,()->{});
  return previous.equals(Bands.read(router).value(0))?"لم يتأكد اتصال "+expected+"، وعاد الراوتر للإعداد السابق.":"لم يتأكد الاسترجاع. اختر الإعداد السابق من ضبط الشبكة.";
 }
}
