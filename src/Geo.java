package local.mc;
import org.json.JSONObject;
final class Geo{
 static double y(double lat){
  double a=Math.toRadians(Math.min(85.0511,Math.max(-85.0511,lat)));
  return .5-Math.log(Math.tan(Math.PI/4+a/2))/(2*Math.PI);
 }
 static double lat(double y){return Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*y))));}
 static long number(String v,boolean hex,long max){
  try{boolean h=hex||v.matches("(?i).*([a-f]|x).*");long n=Long.parseLong(v.replaceFirst("(?i)^0x",""),h?16:10);return n>0&&n<max?n:-1;}catch(Exception e){return -1;}
 }
 static double[] match(JSONObject o,String radio,int country,int net,long area,long id)throws Exception{
  if(!radio.equals(o.getString("radio"))||country!=o.getInt("mcc")||net!=o.getInt("mnc")||area!=o.getLong("lac")||id!=o.getLong("cellid"))throw new Exception();
  double a=o.getDouble("lat"),b=o.getDouble("lon");
  if(!(Math.abs(a)<85.0511&&Math.abs(b)<=180)||(a==0&&b==0))throw new Exception();
  return new double[]{a,b};
 }
}
