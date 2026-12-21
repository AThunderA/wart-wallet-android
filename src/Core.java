package community.wart.beta;
import java.math.BigInteger;
import java.nio.*;
import java.util.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import org.bouncycastle.crypto.generators.SCrypt;
import org.bouncycastle.crypto.ec.CustomNamedCurves;
import org.bouncycastle.util.encoders.Hex;
import org.web3j.crypto.*;
import static java.nio.charset.StandardCharsets.UTF_8;
public final class Core {
 static final SecureRandom rng=new SecureRandom();
 static void check(boolean ok,String message){if(!ok)throw new IllegalArgumentException(message);}
 static byte[] random(int n){byte[] b=new byte[n];rng.nextBytes(b);return b;}
 static byte[] sha(byte[] b)throws Exception{return MessageDigest.getInstance("SHA-256").digest(b);}
 static byte[] bytes(String value,int size){
  check(value.length()==size*2&&value.matches("[a-fA-F0-9]+"),"Invalid hex length or characters.");
  return Hex.decodeStrict(value);
 }
 static String hex(byte[] b){return Hex.toHexString(b);}
 static byte[] body(String a)throws Exception{
  byte[] addr=bytes(a,24),b=Arrays.copyOf(addr,20);
  check(MessageDigest.isEqual(Arrays.copyOf(sha(b),4),Arrays.copyOfRange(addr,20,24)),"Wrong address checksum.");return b;
 }
 static String address(byte[] k)throws Exception{
  BigInteger v=new BigInteger(1,k);
  check(k.length==32&&v.signum()>0&&v.compareTo(CustomNamedCurves.getByName("secp256k1").getN())<0,"Invalid private key.");
  byte[] pub=Sign.publicKeyFromPrivate(v).toByteArray();
  byte[] xy=org.bouncycastle.util.BigIntegers.asUnsignedByteArray(64,new BigInteger(1,pub));
  byte[] compressed=new byte[33];compressed[0]=(byte)(2+(xy[63]&1));System.arraycopy(xy,0,compressed,1,32);
  RIPEMD160Digest d=new RIPEMD160Digest();d.update(sha(compressed),0,32);byte[] b=new byte[20];d.doFinal(b,0);
  return hex(b)+hex(Arrays.copyOf(sha(b),4));
 }
 static void wipe(byte[] b){if(b!=null)Arrays.fill(b,(byte)0);}
 static byte[] crypt(int mode,byte[] p,String a,byte[] salt,byte[] iv,byte[] input)throws Exception{
  byte[] key=SCrypt.generate(p,salt,65536,8,1,32);
  try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));c.updateAAD(a.getBytes(UTF_8));return c.doFinal(input);}
  finally{wipe(key);}
 }
 static byte[] seal(byte[] k,byte[] p)throws Exception{
  String a=address(k);byte[] salt=random(16),iv=random(12);
  return ByteBuffer.allocate(104).putInt(0x57525433).put(bytes(a,24)).put(salt).put(iv).put(crypt(Cipher.ENCRYPT_MODE,p,a,salt,iv,k)).array();
 }
 static String header(byte[] b)throws Exception{
  check(b.length==104&&ByteBuffer.wrap(b).getInt()==0x57525433,"Choose a .wartbackup file.");
  String a=hex(Arrays.copyOfRange(b,4,28));body(a);return a;
 }
 static byte[] open(byte[] b,byte[] p,String expected)throws Exception{
  String a=header(b);check(a.equals(expected),"Account mismatch.");
  byte[] k=crypt(Cipher.DECRYPT_MODE,p,a,Arrays.copyOfRange(b,28,44),Arrays.copyOfRange(b,44,56),Arrays.copyOfRange(b,56,104));
  if(!address(k).equals(a)){wipe(k);throw new GeneralSecurityException();}return k;
 }
 static long units(String s){
  check(s.matches("[0-9]{1,10}([.][0-9]{1,8})?"),"Use up to 8 decimal places.");
  return new java.math.BigDecimal(s).movePointRight(8).longValueExact();
 }
 static String fmt(long v){return java.math.BigDecimal.valueOf(v,8).toPlainString();}
 static byte[] digest(String pin,int height,int nonce,long fee,String to,long amount)throws Exception{
  return sha(ByteBuffer.allocate(79).put(bytes(pin,32)).putInt(height).putInt(nonce).put(new byte[3]).putLong(fee).put(body(to)).putLong(amount).array());
 }
 static String sign(byte[] k,byte[] hash)throws Exception{
  ECKeyPair pair=ECKeyPair.create(k);
  Sign.SignatureData sig=Sign.signMessage(hash,pair,false);
  check(Sign.signedMessageHashToKey(hash,sig).equals(pair.getPublicKey()),"Signature verification failed.");
  return hex(ByteBuffer.allocate(65).put(sig.getR()).put(sig.getS()).put((byte)(sig.getV()[0]-27)).array());
 }

 static boolean longEnough(String password){return password.codePointCount(0,password.length())>=8;}
 static int minutes(int choice){return choice==5||choice==15?choice:2;}
 static class Rules{
  long cap;
  Set<String> allowed=new LinkedHashSet<>();
  Rules(String limit,String list)throws Exception{
   cap=limit.isEmpty()?0:units(limit.replace(',','.'));
   check(limit.isEmpty()||cap>0,"Invalid limit.");
   if(!list.isEmpty())for(String item:list.split(",",-1)){
    String a=item.trim().toLowerCase(Locale.ROOT);body(a);allowed.add(a);
   }
   check(allowed.size()<=8,"Maximum 8 addresses.");
  }
  void enforce(String to,long total){
   check(cap==0||total<=cap,"Total exceeds transfer limit.");
   check(allowed.isEmpty()||allowed.contains(to),"Recipient not on allowlist.");
  }
  String describe(){return "Total per payment · "+(cap==0?"Unlimited":fmt(cap)+" WART")+"\nRecipients · "+(allowed.isEmpty()?"All":String.join("\n",allowed));}
  String save(String a,byte[] password)throws Exception{
   byte[] salt=random(16),iv=random(12);
   String data=(cap==0?"":fmt(cap))+"|"+String.join(",",allowed);
   return hex(salt)+hex(iv)+hex(crypt(Cipher.ENCRYPT_MODE,password,"rules."+a,salt,iv,data.getBytes(UTF_8)));
  }
  static Rules forPayment(String a,byte[] password,String record)throws Exception{
   return record==null?new Rules("",""):load(a,password,record);
  }
  static Rules load(String a,byte[] password,String record)throws Exception{
   check(record!=null&&record.length()>=90&&record.length()<1024,"Cannot read saved transfer rules. Payment blocked.");
   byte[] v=bytes(record,record.length()/2);
   String data=new String(crypt(Cipher.DECRYPT_MODE,password,"rules."+a,Arrays.copyOf(v,16),Arrays.copyOfRange(v,16,28),Arrays.copyOfRange(v,28,v.length)),UTF_8);
   int split=data.indexOf('|');return new Rules(data.substring(0,split),data.substring(split+1));
  }
 }
}
