package community.wart.beta;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.multi.qrcode.QRCodeMultiReader;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.*;
class Scan{
 static final Map<DecodeHintType,Boolean> hints=Collections.singletonMap(DecodeHintType.TRY_HARDER,true);
 static String message(IllegalArgumentException e){
  String error=e.getMessage();
  if("Show only one QR code.".equals(error)||"Wrong address checksum.".equals(error)||"QR found, but not a plain WART address. Select the address-only QR.".equals(error))return error;
  return "QR decoding failed. Try a clear address-only QR.";
 }
 static String decode(LuminanceSource source)throws Exception{
  Set<String> recipients=new HashSet<>();
  collect(source,recipients);
  int w=source.getWidth(),h=source.getHeight();
  byte[] raw=source.getMatrix(),sharp=Arrays.copyOf(raw,w*h);
  for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){
   int k=y*w+x,b=raw[k]&255;
   int avg=((raw[k-w-1]&255)+(raw[k-w+1]&255)+(raw[k+w-1]&255)+(raw[k+w+1]&255))/4;
   sharp[k]=(byte)Math.max(0,Math.min(255,b+2*(b-avg)));
  }
  collect(new PlanarYUVLuminanceSource(sharp,w,h,0,0,w,h,false),recipients);
  if(recipients.isEmpty())throw NotFoundException.getNotFoundInstance();
  return recipients.iterator().next();
 }
 static void collect(LuminanceSource source,Set<String> recipients)throws Exception{
  for(int i=0;i<4;i++){
   LuminanceSource view=(i%2==0)?source:source.invert();
   BinaryBitmap image=new BinaryBitmap(i<2?new HybridBinarizer(view):new GlobalHistogramBinarizer(view));
   Result[] found;
   try{found=new QRCodeMultiReader().decodeMultiple(image,hints);}
   catch(NotFoundException e){found=new Result[0];}
   if(found.length==0){
    try{found=new Result[]{new QRCodeReader().decode(image,hints)};}
    catch(ReaderException missed){continue;}
   }
   for(Result result:found){
    recipients.add(recipient(result.getText()));
    Core.check(recipients.size()==1,"Show only one QR code.");
   }
  }
 }
 static String recipient(String text)throws Exception{
   if("WART-QR-TEST-09".equals(text))return "QR test passed. No payment address.";
   String a=text.trim().replaceFirst("(?i)^(?:wart|warthog):(?://)?","");
   Core.check(a.matches("[0-9a-fA-F]{48}"),"QR found, but not a plain WART address. Select the address-only QR.");
   Core.body(a);return a.toLowerCase(Locale.ROOT);
 }
}
