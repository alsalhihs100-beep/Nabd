package local.mc;
import org.json.JSONObject;

final class Legacy {
 static final String ACCEPTED="بانتظار تسجيل الشبكة";
 static boolean isLegacy(String mode){return "Only_GSM".equals(mode)||"Only_WCDMA".equals(mode);}
 static String run(Router r,String target,Bands.State before,Runnable save)throws Exception{
  if(!isLegacy(target)||!before.allowed(0).isEmpty())return "تعذّر التحقق من الجيل";
  String previous=before.value(0);
  if(target.equals(previous))return "الإعداد محفوظ";
  String answer=Bands.apply(r,before,0,target,save,true);
  if(!ACCEPTED.equals(answer))return answer;
  return check(r,target,previous,12,2500);
 }
 static String check(Router router,String target,String previous,int attempts,long delay)throws Exception{
  String expected=ScreenState.generation(target);
  if(!isLegacy(target)||previous.isEmpty()||target.equals(previous))return "تعذّر التحقق";
  int hits=0;
  for(int j=0;j<attempts;j++){
   Thread.sleep(delay);
   JSONObject info=router.part("network_type,net_select,wan_active_band");
   if(Network.get(info,"network_type").isEmpty())info.put("network_type",Network.get(router.part("network_type"),"network_type"));
   String saved=Bands.norm(0,info.optString("net_select",""));
   if(saved.isEmpty())saved=Bands.norm(0,router.part("net_select").optString("net_select",""));
   if(!saved.isEmpty()&&!target.equals(saved)&&!previous.equals(saved))return "تغيّر إعداد الراوتر";
   Network net=new Network(info);
   if(target.equals(saved)&&!net.inferred&&expected.equals(net.gen)){
    if(++hits==2)return "اتصل الراوتر بشبكة "+expected;
   }else hits=0;
  }
  Bands.State current=Bands.read(router);
  if(previous.equals(current.value(0)))return "لم يثبت "+expected+"، الإعداد السابق فعّال";
  if(!target.equals(current.value(0))||!current.allowed(0).isEmpty())return "تعذّر التحقق. راجع إعداد الشبكة";
  Bands.apply(router,current,0,previous,()->{});
  return previous.equals(Bands.read(router).value(0))?"لم يتصل بـ "+expected+"، استُعيد الإعداد السابق":"تعذّر تأكيد الاسترجاع";
 }
}
