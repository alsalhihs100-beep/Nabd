package local.mc;

import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@android.annotation.TargetApi(28)
final class BioLogin {
 private static final String ALIAS="nabd.admin.v1";
 private static final String DATA="bio.box";
 private final Main m;
 private CancellationSignal pending;
 BioLogin(Main m){this.m=m;}
 boolean saved(){return m.prefs.contains(DATA);}
 private KeyStore store() throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;
 }
 void forget(){
  cancel();
  m.prefs.edit().remove(DATA).apply();
  try{store().deleteEntry(ALIAS);}catch(Exception ignored){}
  m.bioRefresh();
 }
 void cancel(){
  CancellationSignal old=pending;pending=null;
  if(old!=null){old.cancel();m.bioRefresh();}
 }
 boolean running(){return pending!=null;}
 private SecretKey makeKey() throws Exception{
  KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
  KeyGenParameterSpec.Builder b=new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
   .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
   .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true);
  if(Build.VERSION.SDK_INT>=30)b.setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG);
  gen.init(b.build());return gen.generateKey();
 }
 void prompt(String password){
  boolean enroll=password!=null;
  if(running()||m.dead||!m.foreground||(!enroll&&m.busy))return;
  if(enroll==saved())return;
  CancellationSignal token=new CancellationSignal();
  pending=token;m.bioRefresh();
  try{
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   final byte[] data;
   if(enroll){
    cipher.init(Cipher.ENCRYPT_MODE,makeKey());data=null;
   }else{
    String[] box=m.prefs.getString(DATA,"").split(":");
    data=Base64.decode(box[1],Base64.NO_WRAP);
    cipher.init(Cipher.DECRYPT_MODE,store().getKey(ALIAS,null),new GCMParameterSpec(128,Base64.decode(box[0],Base64.NO_WRAP)));
   }
   BiometricPrompt.Builder b=new BiometricPrompt.Builder(m).setTitle(enroll?"تفعيل البصمة":"الدخول إلى نبض")
    .setSubtitle("MC801A  ·  192.168.0.1").setNegativeButton("إلغاء",m.getMainExecutor(),(d,i)->finish(token));
   if(Build.VERSION.SDK_INT>=30)b.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG);
   b.build().authenticate(new BiometricPrompt.CryptoObject(cipher),token,m.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
    @Override public void onAuthenticationError(int code,CharSequence msg){
     if(finish(token))m.toast(msg.toString());
    }
    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
     if(!finish(token)||!m.foreground||m.dead||enroll!=m.visible)return;
     byte[] plain=null;
     try{
      Cipher approved=result.getCryptoObject().getCipher();
      if(enroll){
       plain=password.getBytes(StandardCharsets.UTF_8);
       byte[] sealed=approved.doFinal(plain);
       String box=Base64.encodeToString(approved.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(sealed,Base64.NO_WRAP);
       m.prefs.edit().putString(DATA,box).apply();m.bioRefresh();m.toast("تم تفعيل البصمة");
      }else{
       plain=approved.doFinal(data);
       m.submit(new String(plain,StandardCharsets.UTF_8),false);
      }
     }catch(Exception ex){invalid(enroll);}
     finally{if(plain!=null)Arrays.fill(plain,(byte)0);}
    }
   });
  }catch(Exception ex){if(finish(token))invalid(enroll);}
 }
 private void invalid(boolean enroll){
  if(!enroll)forget();
  m.toast(enroll?"تعذّر التفعيل. تحقق من تسجيل بصمة في الهاتف":"أعد تسجيل الدخول بكلمة المرور وفعّل البصمة");
 }
 private boolean finish(CancellationSignal token){
  if(token!=pending)return false;
  pending=null;m.bioRefresh();return true;
 }
}
