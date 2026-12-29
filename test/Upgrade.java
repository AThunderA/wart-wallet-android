package community.wart.beta;
import static community.wart.beta.Core.*;
import org.json.*;
public class Upgrade extends Offline{
 int mode;
 JSONObject call(int i,String path,JSONObject tx)throws Exception{
  JSONObject d=super.call(i,path,tx);
  if(path.contains("/lookup/")){
   if(mode==4||mode==5&&i==1)return null;
   JSONObject t=d.getJSONObject("transaction");
   if(mode==6&&i==1)t.put("confirmations",1);
   if(mode==7)t.put("confirmations",0).put("blockHeight",0);
   if(i==1&&mode==1)t.put("nonceId",t.getLong("nonceId")+4294967296L);
   if(i==1&&mode==2)t.put("fee","1");
  }
  if(mode==3&&path.equals("/chain/head"))d.put("height",9999999);
  return d;
 }
 void test()throws Exception{
  byte[] k=random(32);a=address(k);to=address(random(32));Quote q=quote(a,true);signed=new Signed(k,to,89000000,q);
  for(int m:new int[]{4,6,7,0}){
   mode=m;int expected=m==4?-1:m==6?1:m==7?0:2;
   if(progress(a,signed.hash)!=expected)throw new AssertionError();
   if(m==6||m==7)reject(()->confirm(a,signed.hash));
  }
  Quote fresh=new Quote();fresh.minimum=q.fee;
  if(needsReview(q,fresh))throw new AssertionError();
  fresh.minimum++;
  if(!needsReview(q,fresh))throw new AssertionError();
  fresh.minimum-=2;
  if(!needsReview(q,fresh))throw new AssertionError();
  Quote customFee=new Quote();customFee.manual=true;customFee.fee=q.fee;
  if(needsReview(customFee,fresh))throw new AssertionError();
  fresh.minimum+=2;
  if(!needsReview(customFee,fresh))throw new AssertionError();
  java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
  reject(()->writePayment(out,k,null));
  reject(()->writePayment(out,k,()->{throw new IllegalArgumentException("Paused");}));
  if(out.size()!=0)throw new AssertionError();
  writePayment(out,new byte[]{1},()->{if(out.size()!=0)throw new AssertionError();});
  if(out.size()!=1)throw new AssertionError();
  mode=1;reject(()->confirm(a,signed.hash));mode=2;reject(()->confirm(a,signed.hash));
  mode=3;reject(()->quote(a,true));mode=4;if(confirm(a,signed.hash))throw new AssertionError();
  mode=5;reject(()->confirm(a,signed.hash));mode=0;
  reject(()->price(q,"0.01"));reject(()->price(q,"0.01000449"));
  if(price(q,"0,01000448").fee!=1000448)throw new AssertionError();
  reject(()->new Network("http://example.org"));reject(()->new Network("https://user@example.org"));
  reject(()->new Network("https://example.org").quote(a,true));
  byte[] p=random(20),n=random(24);
  Rules r=new Rules("1,0",to);String record=r.save(a,p);
  if(longEnough("1234567")||longEnough("123456🔐")||!longEnough("12345678")||!longEnough("1234567🔐"))throw new AssertionError();
  if(minutes(0)!=2||minutes(2)!=2||minutes(5)!=5||minutes(15)!=15||minutes(60)!=2)throw new AssertionError();
  Rules defaults=Rules.forPayment(a,p,null);
  defaults.enforce(to,100000001L);defaults.enforce(address(random(32)),200000000L);
  reject(()->Rules.forPayment(a,p,""));
  Rules saved=Rules.forPayment(a,p,record);
  saved.enforce(to,100000000L);
  reject(()->saved.enforce(to,100000001L));reject(()->saved.enforce(a,1L));
  try{Rules.forPayment(a,n,record);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
  Rules next=Rules.load(a,n,Rules.load(a,p,record).save(a,n));next.enforce(to,100000000);
  reject(()->next.enforce(a,1));reject(()->next.enforce(to,100000001));
  try{Rules.load(to,p,record);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
  System.out.println("Upgrade checks passed");
 }
 public static void main(String[] args)throws Exception{new Upgrade().test();}
}
