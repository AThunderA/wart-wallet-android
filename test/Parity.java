package community.wart.beta;
import static community.wart.beta.Core.*;
import java.nio.file.*;
public class Parity {
 public static void main(String[] args)throws Exception{
  Path file=Paths.get(args[0]);byte[] b=Files.readAllBytes(file),p=args[1].getBytes("UTF-8");
  byte[] k=open(b,p,args[2]);
  byte[] h=digest(args[4],5450368,Integer.parseUnsignedInt(args[5]),1000448,args[3],89000000);
  check(hex(h).equals(args[6]),"hash");check(sign(k,h).equals(args[7]),"signature");
  b[80]^=1;try{open(b,p,args[2]);throw new Error();}catch(javax.crypto.AEADBadTagException expected){}
  Files.write(file,seal(k,p));wipe(k);
 }
}
