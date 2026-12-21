package community.wart.beta;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import com.google.zxing.*;
class MacQR{
 public static void main(String[] args)throws Exception{
  int failed=0;
  for(String f:args){
   BufferedImage img=ImageIO.read(new File(f));
   int w=img.getWidth(),h=img.getHeight();
   int[] rgb=img.getRGB(0,0,w,h,null,0,w);
   byte[] y=new byte[w*h];
   for(int j=0;j<y.length;j++)y[j]=(byte)(rgb[j]&255);
   for(boolean camera:new boolean[]{false,true}){
    try{
     String found=Scan.decode(camera?new PlanarYUVLuminanceSource(y,w,h,0,0,w,h,false):new RGBLuminanceSource(w,h,rgb));
     if(!Frames.addr.equals(found))throw new AssertionError();
    }catch(Exception e){failed++;System.out.println(f+" camera="+camera+" "+e);}
   }
  }
  if(failed>0)throw new AssertionError(failed+" missed");
  System.out.println(args.length*2+" independent QR fixtures passed");
 }
}
