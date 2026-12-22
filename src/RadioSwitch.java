package local.mc;
final class RadioSwitch {
 static int target(boolean lte,boolean nr,int tap){
  if(tap==0)lte=!lte;
  else if(tap==1)nr=!nr;
  else return -1;
  if(lte&&nr)return 4;
  return lte?3:nr?5:-1;
 }
}
