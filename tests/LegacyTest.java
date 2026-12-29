package local.mc;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
public class LegacyTest {
 static class Fake extends Router {
  String mode="Only_LTE",type="LTE";int writes,reads;boolean lag;
  JSONObject settings(String query)throws Exception{
   JSONObject o=new JSONObject().put("net_select",mode).put("lte_band_lock","8").put("nr5g_nsa_band_lock","78").put("nr5g_sa_band_lock","78").put("wa_inner_version","v").put("cr_version","v").put("RD","r");
   if(query.startsWith("network_type")){
    reads++;o.put("network_type",type);
    if(lag&&reads==1)o.put("net_select","Only_LTE");
   }
   return o;
  }
  JSONObject request(String cmd,String body)throws Exception{
   writes++;assertTrue(body.contains("BearerPreference=Only_LTE"));mode="Only_LTE";
   return new JSONObject().put("result","success");
  }
 }
 @Test public void delayedSave()throws Exception{
  Fake f=new Fake();f.mode="Only_GSM";f.type="EDGE";f.lag=true;
  assertTrue(Legacy.check(f,"Only_GSM","Only_LTE",4,0).startsWith("اتصل"));
  assertEquals(3,f.reads);assertEquals(0,f.writes);
 }
 @Test public void noServiceRestores()throws Exception{
  Fake f=new Fake();f.mode="Only_WCDMA";f.type="NO_SERVICE";
  assertTrue(Legacy.check(f,"Only_WCDMA","Only_LTE",3,0).contains("استُعيد"));
  assertEquals(1,f.writes);
 }
 @Test public void splitReadKeepsSavedMode()throws Exception{
  Fake f=new Fake(){
   JSONObject part(String keys){
    if(keys.equals("network_type"))return super.part(keys);
    if(keys.equals("net_select"))return new JSONObject();
    JSONObject info=super.part(keys);info.remove("network_type");return info;
   }
  };
  f.mode="Only_WCDMA";f.type="UMTS";
  assertTrue(Legacy.check(f,"Only_WCDMA","Only_LTE",2,0).startsWith("اتصل"));
  assertEquals(0,f.writes);
 }
 @Test public void mismatchedMode()throws Exception{
  Fake f=new Fake();f.type="UTRAN";
  assertFalse(Legacy.check(f,"Only_WCDMA","Only_LTE",3,0).startsWith("اتصل"));
  assertEquals(0,f.writes);
 }
}
