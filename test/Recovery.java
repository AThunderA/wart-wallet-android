package community.wart.beta;
import static community.wart.beta.Core.*;
import java.util.Arrays;
class Recovery{
 public static void main(String[] args)throws Exception{
  byte[] k=random(32),local=random(32),password=random(20);
  String a=address(k);
  byte[] record=seal(k,local);
  byte[] revealed=open(record,local,a);
  String copy=hex(revealed);
  check(copy.length()==64&&a.equals(address(bytes(copy,32))),"Private key restore failed");
  byte[] file=seal(revealed,password);
  check(a.equals(header(file))&&Arrays.equals(open(file,password,a),k),"Portable backup failed");
  for(byte[] wrong:new byte[][]{local,new byte[0]}){
   try{open(file,wrong,a);throw new AssertionError();}catch(javax.crypto.AEADBadTagException expected){}
  }
  wipe(k);wipe(local);wipe(password);wipe(revealed);
  System.out.println("Private key restore and separate encrypted file checks passed");
 }
}
