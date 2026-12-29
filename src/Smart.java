package local.mc;
import java.util.*;
import java.util.function.Consumer;
import java.io.IOException;

class Smart {
 final Router router;
 final SpeedProbe probe=new SpeedProbe();
 final Consumer<String> status;
 final Consumer<Plan> save;
 final Observed observed=new Observed();
 final TreeSet<Integer> lte=new TreeSet<>(),nr=new TreeSet<>();
 final List<Integer> goodL=new ArrayList<>(),goodN=new ArrayList<>();
 final Set<String> tested=new HashSet<>();
 Plan original,current,best,result;
 String operator="",server="",active="";
 double baseline,fastest;
 int measured;
 boolean changed,external;
 String failure="تعذّرت قراءة إعدادات الراوتر. ";
 static final long LIMIT=200L*1024*1024;
 long remaining=LIMIT;
 Smart(Router r,Consumer<String> progress,Consumer<Plan> backup){
  router=r;status=progress;save=backup;
 }
 void cancel(){probe.cancel();}
 void check()throws Exception{if(probe.cancelled)throw new InterruptedException();}
 static Plan snapshot(Bands.State s){
  return new Plan(s.value(0),s.lte,s.allowed(2).isEmpty()?s.value(2):"");
 }
 static boolean same(Plan a,Plan b){return Arrays.equals(a.want,b.want);}
 static Plan pick(Collection<Integer> l,Collection<Integer> n){
  return Plan.choice(l.isEmpty()?5:n.isEmpty()?3:4,l,n);
 }
 static boolean usable(Plan p,Collection<String> live){
  boolean l=false,n=false;
  for(String b:live){
   int k=b.startsWith("B")?1:2;
   if(!Bands.numbers(k,p.want[k]).contains(Integer.valueOf(b.substring(1))))continue;
   if(k==1)l=true;else n=true;
  }
  return (p.want[1].isEmpty()||l)&&(p.want[2].isEmpty()||n)&&(l||n);
 }
 void observe()throws Exception{
  Sample s=new Sample(router.read());
  if(!operator.isEmpty()&&!s.operator.isEmpty()&&!operator.equals(s.operator))throw new IOException();
  if(operator.isEmpty())operator=s.operator;
  observed.accept(s);
 }
 boolean connected(Plan p)throws Exception{
  int hits=0;
  failure="لم يتأكد اتصال الشبكة بالترددات المختارة. ";
  for(int i=0;i<(p.keepLTE||"Only_5G".equals(p.want[0])?12:6);i++){
   check();Thread.sleep(1400);observe();
   if(!p.want[2].isEmpty()){
    failure=observed.live.stream().anyMatch(b->b.startsWith("n"))?"لم يتأكد اتصال مستقر بالنطاق المختار. ":
     "Only_5G".equals(p.want[0])?"لم يتأكد اتصال 5G المستقل. جرّب مع 4G • NSA. ":"لم يبلّغ الراوتر عن نطاق 5G نشط ضمن اختيارك. ";
   }
   if(p==original?!observed.live.isEmpty():usable(p,observed.live)){
    if(++hits==2)return true;
   }else hits=0;
  }
  return false;
 }
 boolean set(Plan p)throws Exception{
  check();
  failure="لم يؤكد الراوتر حفظ الترددات. ";
  Bands.State before=Bands.read(router);
  if(!same(current,snapshot(before))||!current.matches(before)){external=true;throw new IOException();}
  if(!p.reason(before).isEmpty())return false;
  if(!p.matches(before)){
   if(!changed)save.accept(original);
   changed=true;
   p.send(router,before,new int[]{0,1,2});
  }
  Bands.State after=Bands.read(router);
  Plan next=snapshot(after);
  if(!next.reason(after).isEmpty()||(!original.want[2].isEmpty()&&next.want[2].isEmpty()))throw new IOException();
  if(!p.want[0].equals(next.want[0])&&!current.want[0].equals(next.want[0])){external=true;throw new IOException();}
  current=next;
  return p.matches(after);
 }
 boolean restore(){
  if(external)return false;
  try{
   Bands.State s=Bands.read(router);
   if(original.matches(s))return true;
   if(!current.matches(s))return false;
   return original.send(router,s,new int[]{0,1,2});
  }catch(Exception e){return false;}
 }
 double speed()throws Exception{
  check();
  probe.budget=Math.min(remaining,8L*1024*1024);
  if(probe.budget<1024*1024)throw new IOException();
  try{
   double rate=probe.measure(server.isEmpty()?SpeedProbe.SERVERS:new String[]{server},-1,(v,b)->{},s->{});
   if(probe.spent<262144||!(rate>0))throw new IOException();
   if(server.isEmpty())for(String url:SpeedProbe.SERVERS)if(url.contains("://"+probe.host+"/"))server=url;
   return rate;
  }finally{remaining-=probe.spent;}
 }
 static String rate(double x){return String.format(Locale.US,"%.1f Mbps",x);}
 boolean verified()throws Exception{return current.matches(Bands.read(router));}
 void trial(Plan p)throws Exception{
  check();
  if(!tested.add(Arrays.toString(p.want))||remaining<9L*1024*1024)return;
  status.accept("تجربة "+p.codes()+"\nالأسرع حتى الآن "+rate(fastest));
  if(!set(p)||!connected(p))return;
  double v;
  try{v=speed();}catch(IOException e){check();return;}
  observe();
  if(!usable(p,observed.live)||!verified())return;
  measured++;
  for(String b:observed.live){
   boolean isL=b.startsWith("B");
   int n=Integer.parseInt(b.substring(1));
   List<Integer> list=isL?goodL:goodN;
   if(Bands.numbers(isL?1:2,p.want[isL?1:2]).contains(n)&&!list.contains(n))list.add(n);
  }
  if(v>fastest){fastest=v;best=p;}
 }
 void scan()throws Exception{
  status.accept("قياس سرعة الاتصال الحالي");
  best=original;baseline=fastest=speed();
  observe();
  if(observed.live.isEmpty())throw new IOException();
  lte.addAll(observed.values(true));nr.addAll(observed.values(false));
  boolean sa="Only_5G".equals(original.want[0]);
  if(sa)lte.clear();
  if(original.want[2].isEmpty())nr.clear();
  if(sa&&nr.isEmpty())throw new IOException();
  List<Integer> empty=Collections.emptyList();
  if(!lte.isEmpty()||!nr.isEmpty())trial(pick(lte,nr));
  for(int b:lte)trial(pick(Collections.singletonList(b),empty));
  if(!goodL.isEmpty())trial(pick(goodL,empty));
  List<Integer> anchors=goodL.isEmpty()?new ArrayList<>(lte):new ArrayList<>(goodL);
  for(int b:nr)trial(pick(anchors,Collections.singletonList(b)));
  if(!goodL.isEmpty()||!goodN.isEmpty())trial(pick(goodL,goodN));
  if(measured==0)throw new IOException();
  if(best!=original){
   status.accept("إعادة قياس الاختيار الأسرع");
   if(!set(best)||!connected(best))throw new IOException();
   double repeat=speed();
   if(repeat<=baseline){best=original;fastest=baseline;}else fastest=repeat;
  }
  if(!set(best)||!connected(best))throw new IOException();
  result=best;
 }
 void manual(Plan p)throws Exception{
  status.accept("التحقق من الترددات المختارة");
  if(set(p)&&connected(p)){result=p;return;}
  if(!p.codes().contains(" + "))throw new IOException();
  if(p.keepLTE){
   List<Integer> accepted=new ArrayList<>();
   for(int b:Bands.numbers(2,p.want[2])){
    accepted.add(b);
    Plan test=pick(Collections.emptyList(),accepted).anchored(p.want[1]);
    status.accept("التحقق من n"+b+" مع 4G");
    if(!set(test)||!connected(test))accepted.remove(accepted.size()-1);
   }
   if(accepted.isEmpty())throw new IOException();
   Plan valid=pick(Collections.emptyList(),accepted).anchored(p.want[1]);
   if(!set(valid)||!connected(valid))throw new IOException();
   result=valid;return;
  }
  // Grow a valid mask, retaining accepted bands even if another band is rejected.
  List<Integer> l=new ArrayList<>(),n=new ArrayList<>();
  for(int k=1;k<=2;k++){
   for(int b:Bands.numbers(k,p.want[k])){
    List<Integer> list=k==1?l:n;
    list.add(b);
    Plan candidate=pick(l,n);
    if(k==2&&l.isEmpty()&&!p.want[1].isEmpty()){list.remove(list.size()-1);continue;}
    status.accept("تجربة "+candidate.codes());
    if(!set(candidate)||!connected(candidate))list.remove(list.size()-1);
   }
  }
  if(l.isEmpty()&&n.isEmpty())throw new IOException();
  Plan valid=pick(l,n);
  if(!set(valid)||!connected(valid))throw new IOException();
  result=valid;
 }
 String run(Plan request,Bands.State expected){
  try{
   check();
   Bands.State start=Bands.read(router);
   original=current=snapshot(start);
   if(!start.sa.isEmpty()&&!start.nsa.isEmpty()&&!start.sa.equals(start.nsa))return "تختلف أقفال SA وNSA. تعذّر ضمان استرجاعها.";
   if(expected!=null&&!same(original,snapshot(expected)))return "تغيّر إعداد الراوتر. أعد المحاولة.";
   if(!original.reason(start).isEmpty()||original.want[1].isEmpty())return "تعذّر حفظ إعداد الشبكة للاسترجاع.";
   observe();
   if(request==null)scan();else manual(request);
   check();
   failure="تعذّر تأكيد الإعداد النهائي. ";
   if(!result.matches(Bands.read(router)))throw new IOException();
   active=String.join(" + ",observed.live);
   return (request==null?"قبل "+rate(baseline)+"\n"+(best==original?"بقي الإعداد الحالي":"بعد "+rate(fastest))+"\nعدد القياسات المقارنة "+measured+"\n":"")
    +"المسموح "+result.codes()+"\nالنشط الآن "+active;
  }catch(Exception e){
   result=null;
   String why=probe.cancelled?"أُلغي الفحص. ":external?"تغيّرت إعدادات الراوتر أثناء الفحص. ":request==null?"تعذّر تأكيد الاتصال أو القياس. ":failure;
   if(!changed)return why+"لم تتغيّر الإعدادات.";
   status.accept("استرجاع الإعداد السابق");
   return why+(restore()?"استُعيد الإعداد السابق.":"لم يتأكد الاسترجاع. راجع إعداد الراوتر.");
  }
 }
}
