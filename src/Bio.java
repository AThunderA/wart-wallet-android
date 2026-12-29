package community.wart.beta;
import android.hardware.biometrics.*;
import android.security.keystore.*;
import android.os.CancellationSignal;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import static community.wart.beta.Core.*;
import static java.nio.charset.StandardCharsets.UTF_8;
class Bio{
 static String alias(String a,boolean pay){return (pay?"pay.":"unlock.")+a;}
 static KeyStore store()throws Exception{KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);return s;}
 static void remove(Main m,String id)throws Exception{
  store().deleteEntry(id);check(m.prefs.edit().remove(id).commit(),"Storage error.");
 }
 static void run(Main m,String id,String title,String sub,byte[] setup,Main.Done<byte[]> done){
  int token=m.session;
  boolean device=id.startsWith("device.");
  try{
   check(m.resumed&&m.valid(token),"Expired");
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   byte[] data;
   if(setup!=null){
    KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
    g.init(new KeyGenParameterSpec.Builder(id,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
      .setKeySize(256).setBlockModes("GCM").setEncryptionPaddings("NoPadding")
      .setUserAuthenticationRequired(true).setUserAuthenticationParameters(0,device?KeyProperties.AUTH_DEVICE_CREDENTIAL:KeyProperties.AUTH_BIOMETRIC_STRONG)
      .setInvalidatedByBiometricEnrollment(true).build());
    cipher.init(Cipher.ENCRYPT_MODE,g.generateKey());data=null;
   }else{
    String record=m.prefs.getString(id,"");data=bytes(record.substring(24),(record.length()-24)/2);
    cipher.init(Cipher.DECRYPT_MODE,store().getKey(id,null),new GCMParameterSpec(128,bytes(record.substring(0,24),12)));
   }
   m.busy=true;m.bioSecret=setup;
   CancellationSignal signal=m.bioSignal=new CancellationSignal();
   m.credentialPrompt=device;
   BiometricPrompt.Builder builder=new BiometricPrompt.Builder(m).setTitle(title).setSubtitle(sub)
    .setAllowedAuthenticators(device?BiometricManager.Authenticators.DEVICE_CREDENTIAL:BiometricManager.Authenticators.BIOMETRIC_STRONG)
    .setConfirmationRequired(true);
   if(!device)builder.setNegativeButton("Cancel",m.getMainExecutor(),(d,w)->cancel(m,signal));
   builder.build().authenticate(new BiometricPrompt.CryptoObject(cipher),signal,m.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
     public void onAuthenticationError(int code,CharSequence why){if(m.bioSignal==signal){cancel(m,signal);m.toast(why.toString());if(!m.visible)m.lock();}}
     public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){
      if(m.bioSignal!=signal)return;
      if(!m.resumed){m.afterAuth=()->onAuthenticationSucceeded(r);return;}
      m.credentialPrompt=false;m.busy=false;m.bioSignal=null;m.bioSecret=null;
      try{
       if(!m.valid(token)||!m.visible||r.getCryptoObject().getCipher()!=cipher)return;
       cipher.updateAAD(id.getBytes(UTF_8));
       if(setup!=null){
        String v=hex(cipher.getIV())+hex(cipher.doFinal(setup));
        // Main commits this wrapper and its vault with one editor.
        if(device){done.finish(bytes(v,v.length()/2));return;}
        check(m.prefs.edit().putString(id,v).commit(),"Storage error.");done.finish(null);
       }else done.finish(cipher.doFinal(data));
      }catch(Exception e){m.toast("Biometric failed. Use password or re-enable in Manage.");}
      finally{wipe(setup);}
     }
    });
  }catch(Exception e){wipe(setup);m.bioSecret=null;m.bioSignal=null;m.busy=false;m.credentialPrompt=false;m.toast(device?"Device verification unavailable. Check screen lock or restore your backup.":"Biometric unavailable. Use password or re-enable in Manage.");}
 }
 static void cancel(Main m,CancellationSignal signal){
  if(signal!=m.bioSignal)return;
  wipe(m.bioSecret);m.bioSecret=null;m.bioSignal=null;m.busy=false;m.credentialPrompt=false;
 }
}
