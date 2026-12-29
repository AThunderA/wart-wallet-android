package community.wart.beta;
import org.json.*;
import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;
import java.util.*;
import static community.wart.beta.Core.*;
class Community extends Offline{
 int mode;
 static void ok(boolean b){if(!b)throw new AssertionError();}
 JSONObject call(int i,String path,JSONObject req)throws Exception{
  if(path.equals("/chain/block/0/hash"))throw new AssertionError();
  JSONObject j=super.call(i,path,req);
  if(path.endsWith("/balance")&&mode>=5){
   j.put("address",JSONObject.NULL).put("accountId",JSONObject.NULL).put("balance","0").put("balanceE8",0);
   if(mode==6)j.put("balance","1").put("balanceE8",100000000);
   if(mode==7)j.remove("accountId");
   if(mode==8)j.put("accountId",1);
   if(mode==9&&i==1)j.put("address",a).put("accountId",4);
  }
  if(path.contains("/lookup/")){
   JSONObject t=j.getJSONObject("transaction");
   t.put("blockHeight",0).put("confirmations",0);
   if(mode==1&&i==1)t.put("blockHeight",98).put("confirmations",1);
   if(mode==2)t.put("confirmations",2);
   if(mode==3&&i==1)t.put("toAddress",a);
   if(mode==4&&i==1)return null;
  }
  return j;
 }
 void network(String which)throws Exception{
  byte[] k=random(32);a=address(k);to=address(random(32));
  if(which.equals("balance")){
   mode=5;ok(quote(a,false).balance==0);
   for(mode=6;mode<=9;mode++)reject(()->quote(a,false));
  }else{
   signed=new Signed(k,to,89000000,quote(a,true));
   ok(progress(a,signed.hash)==0);reject(()->confirm(a,signed.hash));
   for(mode=1;mode<=4;mode++)reject(()->progress(a,signed.hash));
  }
 }
 static LuminanceSource pair(String a,String b,boolean flip,boolean camera)throws Exception{
  byte[] raw=new byte[1000*520];int[] rgb=new int[raw.length];
  QRCodeWriter w=new QRCodeWriter();
  BitMatrix l=w.encode(a,BarcodeFormat.QR_CODE,380,380),r=w.encode(b,BarcodeFormat.QR_CODE,380,380);
  for(int i=0;i<raw.length;i++){
   int x=i%500-60,y=i/1000-70;boolean right=i%1000>=500;
   boolean ink=x>=0&&x<380&&y>=0&&y<380&&(right?r:l).get(x,y);
   boolean black=ink^right^flip;
   raw[i]=(byte)(black?0:255);rgb[i]=black?0xff000000:0xffffffff;
  }
  return camera?new PlanarYUVLuminanceSource(raw,1000,520,0,0,1000,520,false):new RGBLuminanceSource(1000,520,rgb);
 }
 public static void main(String[] args)throws Exception{
  if(args[0].equals("qr")){
   String a=address(random(32)),b=address(random(32));
   for(boolean flip:new boolean[]{false,true})for(boolean cam:new boolean[]{false,true}){
    try{Scan.decode(pair(a,b,flip,cam));throw new AssertionError("accepted ambiguous QR");}
    catch(IllegalArgumentException e){ok("Show only one QR code.".equals(e.getMessage()));}
    ok(Scan.decode(pair(a,a,flip,cam)).equals(a));
   }
  }else new Community().network(args[0]);
  System.out.println(args[0]+" passed");
 }
}
