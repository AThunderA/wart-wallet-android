package community.wart.beta;
import static community.wart.beta.Core.*;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;
class Network {
 final String custom;
 Network(){custom="";}
 Network(String url)throws Exception{
  URI u=new URI(url.trim());
  check("https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null&&u.getQuery()==null&&u.getFragment()==null&&u.getPort()!=0&&u.getPort()<65536&&u.getPath().matches("/?"),"Use an HTTPS origin without credentials.");
  custom="https://"+u.getHost()+(u.getPort()<0?"":":"+u.getPort());
 }
 static long number(JSONObject obj,String key)throws Exception{
  Object v=obj.get(key);check(v instanceof Integer||v instanceof Long,"Invalid node number.");
  long n=((Number)v).longValue();check(n>=0,"Negative node value.");return n;
 }
 static int height(JSONObject obj,String key)throws Exception{
  long n=number(obj,key);check(n<=Integer.MAX_VALUE,"Height out of range.");return (int)n;
 }
 static void headCheck(JSONObject head)throws Exception{
  int h=height(head,"height"),r=height(head,"pinHeight");
  check(Boolean.TRUE.equals(head.get("synced"))&&r>0&&r%32==0&&h>=r&&h-r<=32,"Stale or unsynced node.");
  bytes(head.getString("pinHash"),32);bytes(head.getString("hash"),32);
 }
 static final String[] nodes={"https://warthognode.duckdns.org","https://mainnet.wartnode.com"};
 interface BeforeWrite {void run()throws Exception;}
 static void writePayment(OutputStream out,byte[] data,BeforeWrite before)throws Exception{
  check(before!=null,"Missing payment guard.");
  before.run();
  out.write(data);
 }
 static boolean needsReview(Quote approved,Quote fresh){
  return approved.manual?fresh.minimum>approved.fee:fresh.minimum!=approved.fee;
 }
 JSONObject call(int i,String path,JSONObject tx)throws Exception{return call(i,path,tx,null);}
 private JSONObject call(int i,String path,JSONObject tx,BeforeWrite before)throws Exception{
  check(custom.isEmpty()||tx==null,"Read-only node.");
  HttpsURLConnection c=(HttpsURLConnection)new URL((custom.isEmpty()?nodes[i]:custom)+path).openConnection();
  c.setConnectTimeout(7000);c.setReadTimeout(9000);c.setInstanceFollowRedirects(false);c.setUseCaches(false);
  try{
   if(tx!=null){
    byte[] data=tx.toString().getBytes(UTF_8);
    c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(data.length);
    c.setRequestProperty("Content-Type","application/json");
    try(OutputStream out=c.getOutputStream()){writePayment(out,data,before);}
   }
   if(c.getResponseCode()!=200)throw new IOException();
   ByteArrayOutputStream buffer=new ByteArrayOutputStream();
   try(InputStream in=c.getInputStream()){
    byte[] block=new byte[8192];int n;
    while((n=in.read(block))!=-1){if(n+buffer.size()>2000000)throw new IOException();buffer.write(block,0,n);}
   }
   JSONObject reply=new JSONObject(buffer.toString("UTF-8"));
   return response(path,reply);
  }finally{c.disconnect();}
 }
 static JSONObject response(String path,JSONObject reply)throws Exception{
   if(path.startsWith("/transaction/lookup/")&&number(reply,"code")==57&&"not found".equals(reply.opt("error")))return null;
   if(path.matches("/account/[0-9a-fA-F]{48}/history/9223372036854775807")&&number(reply,"code")==57&&"not found".equals(reply.opt("error")))
    return new JSONObject().put("perBlock",new JSONArray());
   if(number(reply,"code")!=0||!reply.isNull("error"))throw new IOException();
   return reply.getJSONObject("data");
 }
 static final class Quote {
  String pin,hash;int height,ref;long balance,fee,low,minimum; boolean manual,unregistered;
 }
 Quote quote(String a,boolean fees)throws Exception{
  body(a);
  if(!custom.isEmpty()){check(!fees,"Read-only node.");return fetch(a,false,0);}
  java.util.concurrent.FutureTask<Quote> other=new java.util.concurrent.FutureTask<>(()->fetch(a,fees,1));
  new Thread(other,"Wart-check").start();
  Quote q=fetch(a,fees,0),b;
  try{b=other.get();}catch(java.util.concurrent.ExecutionException e){if(e.getCause() instanceof Exception)throw (Exception)e.getCause();throw e;}
  check(b.unregistered==q.unregistered&&b.balance==q.balance&&Math.abs(b.height-q.height)<=2&&b.ref==q.ref&&b.pin.equals(q.pin)&&(b.height!=q.height||b.hash.equals(q.hash)),"Nodes disagree. Try again later.");
  q.low=Math.min(q.fee,b.fee);q.minimum=q.fee=Math.max(q.fee,b.fee);return q;
 }
 Quote fetch(String a,boolean fees,int i)throws Exception{
   Quote q=new Quote();
   JSONObject head=call(i,"/chain/head",null);
   headCheck(head);int h=head.getInt("height"),ref=head.getInt("pinHeight");
   String pin=head.getString("pinHash"),hash=head.getString("hash");bytes(pin,32);bytes(hash,32);
   check(head.getBoolean("synced")&&h>=ref&&ref>0,"Node not synced.");
   JSONObject bal=call(i,"/account/"+a+"/balance",null);
   long value=units(bal.getString("balance"));
   q.unregistered=bal.has("address")&&bal.isNull("address");
   check(value==number(bal,"balanceE8")&&(q.unregistered
    ? value==0&&bal.has("accountId")&&bal.isNull("accountId")
    : a.equalsIgnoreCase(bal.getString("address"))),"Balance check failed.");
   
   q.pin=pin;q.hash=hash;q.height=h;q.ref=ref;q.balance=value;
   if(fees){
    JSONObject d=call(i,"/transaction/minfee",null);
    int raw=height(d,"16bit");long f=number(d,"E8");
    check(raw>=0&&raw<55296&&f>0&&f==units(d.getString("amount"))&&f==(((1024L+(raw&1023))<<(raw>>10))>>>10),"Invalid fee response.");
    q.fee=f;
   }
  return q;
 }
 static Quote price(Quote q,String input){
  q.manual=!input.isEmpty();q.fee=q.manual?units(input.replace(',','.')):q.minimum;
  long step=1L<<Math.max(0,53-Long.numberOfLeadingZeros(q.fee));
  check(q.fee>=q.minimum&&q.fee>0&&q.fee<(1L<<54),"Fee below minimum or out of range.");
  check(q.fee%step==0,"Unsupported fee precision. Use Auto or a multiple of "+fmt(step));return q;
 }
 static boolean highFee(long feeE8){return feeE8>30_000_000L;}
 static void validate(Quote q,long n){
  check(n>0&&n<=q.balance-q.fee,"Insufficient balance including fees.");
  check(q.fee>0&&(q.manual||!highFee(q.fee)),"Auto fee exceeds 0.3 WART. Payment paused.");
 }
 static final class Signed {
  final String hash;final JSONObject json;
  Signed(byte[] k,String to,long n,Quote q)throws Exception{
   validate(q,n);
   int nonce=rng.nextInt();
   byte[] d=digest(q.pin,q.ref,nonce,q.fee,to,n);hash=hex(d);
   json=new JSONObject().put("pinHeight",q.ref).put("nonceId",Integer.toUnsignedLong(nonce)).put("toAddr",to).put("amount",fmt(n)).put("fee",fmt(q.fee)).put("signature65",sign(k,d));
  }
 }
 void broadcast(Signed tx,BeforeWrite before)throws Exception{
  check(call(0,"/transaction/add",tx.json,before).getString("txHash").equalsIgnoreCase(tx.hash),"Unverified submission.");
 }
 String block(int height)throws Exception{
  String path="/chain/block/"+height+"/hash";
  String hash=call(0,path,null).getString("hash");bytes(hash,32);
  check(hash.equals(call(1,path,null).getString("hash")),"Block mismatch.");return hash;
 }
 boolean confirm(String a,String id)throws Exception{
  int count=progress(a,id);
  check(count<0||count>=2,"Awaiting confirmation.");
  return count>=2;
 }
 // -1 means both nodes explicitly returned not found. Never release a hold on partial evidence.
 int progress(String a,String id)throws Exception{
  int count=2;
  check(custom.isEmpty(),"Use built-in nodes.");bytes(id,32);String pin=null;
  String lookup="/transaction/lookup/"+id;
  JSONObject[] replies={call(0,lookup,null),call(1,lookup,null)};
  if(replies[0]==null&&replies[1]==null)return -1;
  check(replies[0]!=null&&replies[1]!=null,"Nodes disagree. Hold retained.");int height=0,ref=0;
  for(int i=0;i<2;i++){
   JSONObject tx=replies[i].getJSONObject("transaction");
   check("Transfer".equals(tx.getString("type"))&&a.equalsIgnoreCase(tx.getString("fromAddress"))&&id.equalsIgnoreCase(tx.getString("txHash")),"Awaiting confirmation.");
   long confirmations=number(tx,"confirmations");
   count=(int)Math.min(count,confirmations);
   int h=height(tx,"blockHeight"),r=height(tx,"pinHeight");
   check(number(tx,"nonceId")<=4294967295L&&number(tx,"amountE8")==units(tx.getString("amount"))&&number(tx,"feeE8")==units(tx.getString("fee")),"Transaction fields disagree.");
   check(r>0&&r%32==0&&(h==0?confirmations==0:confirmations>0&&h>r&&h-r<=8192),"Invalid block.");
   if(i==0){height=h;ref=r;pin=block(ref);if(h>0)block(h);}
   check(h==height&&r==ref&&id.equals(hex(digest(pin,r,(int)tx.getLong("nonceId"),tx.getLong("feeE8"),tx.getString("toAddress"),tx.getLong("amountE8")))),"Transaction mismatch.");
  }
  return count;
 }
 int commonHeight()throws Exception{
  check(custom.isEmpty(),"Use built-in nodes.");
  JSONObject x=call(0,"/chain/head",null),y=call(1,"/chain/head",null);headCheck(x);headCheck(y);
  int a=height(x,"height"),b=height(y,"height");check(Math.abs(a-b)<=2,"Nodes disagree.");
  int h=Math.min(a,b);check(block(h).equals((a==h?x:y).getString("hash"))&&(a!=b||x.getString("hash").equals(y.getString("hash"))),"Block mismatch.");return h;
 }
 List<String> history(String a)throws Exception{
  body(a);List<String> rows=new ArrayList<>();
  JSONArray blocks=call(0,"/account/"+a+"/history/9223372036854775807",null).getJSONArray("perBlock");
  for(int j=0;j<blocks.length();j++){
   JSONObject b=blocks.getJSONObject(j),list=b.getJSONObject("transactions");
   for(String name:new String[]{"transfers","rewards"}){
    JSONArray items=list.optJSONArray(name);if(items==null)continue;
    for(int z=0;z<items.length();z++){
     JSONObject t=items.getJSONObject(z);
     boolean incoming=a.equalsIgnoreCase(t.getString("toAddress"));
     if(!incoming&&!a.equalsIgnoreCase(t.optString("fromAddress")))continue;
     String hash=t.getString("txHash");bytes(hash,32);
     rows.add((name.equals("rewards")?"Reward":incoming?"Received":"Sent")+"   "+fmt(units(t.getString("amount")))+" WART\nBlock "+b.getInt("height")+"   ·   "+b.getInt("confirmations")+" confirmations\n"+hash);
    }
   }
  }
  return rows;
 }
}
