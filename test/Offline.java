package community.wart.beta;
import org.json.*;
import static community.wart.beta.Core.*;
public class Offline extends Network{
 boolean mismatch,feesBad,blockBad;
 String a,to,pin="a1".repeat(32),hash="ab".repeat(32);
 Signed signed;
 JSONObject call(int i,String path,JSONObject tx)throws Exception{
  if(path.equals("/chain/head"))return new JSONObject().put("height",99).put("pinHeight",96).put("hash",hash).put("pinHash",pin).put("synced",true);
  if(path.endsWith("/balance"))return new JSONObject().put("address",a).put("balance","2").put("balanceE8",200000000+(mismatch?i:0));
  if(path.endsWith("/minfee"))return new JSONObject().put("16bit",20386).put("amount","0.01000448").put("E8",1000448+(feesBad?i:0));
  if(path.endsWith("/hash"))return new JSONObject().put("hash",i==1&&blockBad?hash:pin);
  if(path.startsWith("/transaction/lookup/"))return new JSONObject().put("transaction",new JSONObject(signed.json.toString()).put("type","Transfer").put("txHash",signed.hash).put("confirmations",3).put("fromAddress",a).put("toAddress",to).put("blockHeight",98).put("feeE8",1000448).put("amountE8",89000000));
  throw new AssertionError("unexpected request");
 }
 interface Task{void run() throws Exception;}
 static void reject(Task r)throws Exception{try{r.run();throw new AssertionError("expected rejection");}catch(IllegalArgumentException expected){}}
 void run()throws Exception{
  byte[] key=random(32);a=address(key);to=address(random(32));
  mismatch=true;reject(()->quote(a,true));mismatch=false;
  feesBad=true;reject(()->quote(a,true));feesBad=false;
  Quote q=quote(a,true);validate(q,1);
  Quote edge=new Quote();edge.balance=200000000;edge.low=1;
  for(long fee:new long[]{1000448,29999999,30000000}){
   edge.fee=fee;validate(edge,1);if(highFee(fee))throw new AssertionError();
  }
  edge.fee=30000001;reject(()->validate(edge,1));
  edge.manual=true;validate(edge,1);if(!highFee(edge.fee))throw new AssertionError();
  edge.fee=0;reject(()->validate(edge,1));reject(()->validate(q,200000000));
  signed=new Signed(key,to,89000000,q);confirm(a,signed.hash);
  blockBad=true;reject(()->confirm(a,signed.hash));
  reject(()->body("00".repeat(24)));reject(()->units("0.000000001"));
  System.out.println("Offline node, address, fee, balance, transaction and confirmation checks passed.");
 }
 public static void main(String[] args)throws Exception{new Offline().run();}
}
