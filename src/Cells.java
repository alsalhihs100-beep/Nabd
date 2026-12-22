package local.mc;
import java.io.*;
import java.util.zip.*;
final class Cells{
 static BufferedReader open(InputStream src)throws IOException{
  BufferedInputStream b=new BufferedInputStream(src);b.mark(3);boolean zip=b.read()==31&&b.read()==139;b.reset();
  return new BufferedReader(new InputStreamReader(zip?new GZIPInputStream(b):b,"UTF-8"),65536);
 }
 static long[] row(String line){
  String[] a=line.split(",",10);
  if(a.length<8||!"420".equals(a[1]))return null;
  try{
   int r="LTE".equals(a[0])?4:"NR".equals(a[0])?5:"GSM".equals(a[0])?2:"UMTS".equals(a[0])?3:0;
   long net=Long.parseLong(a[2]),tac=Long.parseLong(a[3]),id=Long.parseLong(a[4]);
   double lon=Double.parseDouble(a[6]),lat=Double.parseDouble(a[7]);
   if(r==0||net<0||net>999||tac<0||id<=0||id>=(r==5?68719476736L:268435456L)||!(lat>14&&lat<34&&lon>33&&lon<58))return null;
   return new long[]{r,net,tac,id,Math.round(lat*1e6),Math.round(lon*1e6)};
  }catch(Exception e){return null;}
 }
}
