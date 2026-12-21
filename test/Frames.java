package community.wart.beta;
import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;
import java.util.Arrays;
class Frames {
 static final String addr="e3b5f8a07ad76d5564b14059ddd37c71eb4ac08fb52e1271";
 static LuminanceSource frame(boolean camera,boolean invert,int size,int angle)throws Exception{
  int w=camera?1280:720,h=camera?720:1560;
  BitMatrix m=new QRCodeWriter().encode(addr,BarcodeFormat.QR_CODE,512,512);
  int[] rgb=new int[w*h];byte[] y=new byte[w*h];
  double c=Math.cos(Math.toRadians(angle)),s=Math.sin(Math.toRadians(angle));
  for(int i=0;i<w*h;i++){
   double x=i%w-w/2,z=i/w-(camera?h/2:1080);
   int u=(int)(256+(x*c-z*s)*512/size),v=(int)(256+(z*c+x*s)*512/size);
   int b=u>=0&&v>=0&&u<512&&v<512?(m.get(u,v)?12:246):34;
   if(invert)b=255-b;rgb[i]=b*65793;y[i]=(byte)b;
  }
  return camera?new PlanarYUVLuminanceSource(y,w,h,0,0,w,h,false):new RGBLuminanceSource(w,h,rgb);
 }
 public static void main(String[] args)throws Exception{
  int failed=0;
  for(boolean camera:new boolean[]{true,false})for(boolean invert:new boolean[]{false,true})for(int size:new int[]{164,290})for(int angle:new int[]{0,17,90}){
   try{if(!addr.equals(Scan.decode(frame(camera,invert,size,angle))))throw new AssertionError();}
   catch(Exception e){failed++;System.out.println("camera="+camera+" inverted="+invert+" size="+size+" angle="+angle+" "+e);}
  }
  if(failed>0)throw new AssertionError(failed+" failed");System.out.println("24 frame checks passed");
 }
}
