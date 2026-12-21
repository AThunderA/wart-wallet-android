package community.wart.beta;
import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;
import static community.wart.beta.Core.*;
class QR{
 static String scan(String payload,boolean camera)throws Exception{
  BitMatrix m=new QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,512,512);
  int[] rgb=new int[512*512];byte[] y=new byte[rgb.length];
  for(int i=0;i<rgb.length;i++){boolean black=m.get(i%512,i/512);rgb[i]=black?0xff000000:0xffffffff;y[i]=(byte)(black?0:255);}
  return Scan.decode(camera?new PlanarYUVLuminanceSource(y,512,512,0,0,512,512,false):new RGBLuminanceSource(512,512,rgb));
 }
 public static void main(String[] args)throws Exception{
  String a=address(random(32));
  for(boolean camera:new boolean[]{true,false}){
   if(!scan(a,camera).equals(a)||!scan(a.toUpperCase(java.util.Locale.ROOT),camera).equals(a))throw new AssertionError();
   if(!scan("WART-QR-TEST-09",camera).equals("QR test passed. No payment address."))throw new AssertionError();
   if(!scan("wart://"+a,camera).equals(a))throw new AssertionError();
   for(String bad:new String[]{"0".repeat(48),"https://example.org","wart:"+a+"?amount=10","https://"+a,a+"?amount=1","1".repeat(64)})
    Offline.reject(()->scan(bad,camera));
  }
  System.out.println("Camera luminance and image QR tests passed.");
 }
}
