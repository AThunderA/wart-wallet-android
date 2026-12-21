package community.wart.beta;
import android.hardware.Camera;
import android.view.*;
import android.app.*;
import android.os.SystemClock;
import com.google.zxing.PlanarYUVLuminanceSource;
import java.util.*;
class Lens implements SurfaceHolder.Callback{
 final Main m;final int session;final Main.Done<String> done;
 Camera camera;AlertDialog box;
 boolean reading;int frames;long last;
 Lens(Main m,Main.Done<String> done){
  this.m=m;this.done=done;session=m.session;
  SurfaceView v=new SurfaceView(m);v.getHolder().addCallback(this);
  box=new AlertDialog.Builder(m).setTitle("Starting camera…").setView(v).setNegativeButton("Cancel",null).create();
  m.dialog=box;box.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  box.setOnDismissListener(d->close());box.show();
  v.getLayoutParams().height=m.getResources().getDisplayMetrics().heightPixels/2;v.requestLayout();
  v.setOnClickListener(view->focus(camera));
 }
 void close(){Camera c=camera;camera=null;if(c!=null){try{c.setPreviewCallback(null);}finally{c.release();}}}
 void fail(){close();box.dismiss();done.finish("Camera unavailable. Choose an image.");}
 void focus(Camera c){
  if(c==null||c!=camera)return;
  try{
   c.cancelAutoFocus();
   c.autoFocus((ok,cam)->{
    if(cam!=camera)return;
    m.timer.postDelayed(()->{if(cam==camera)try{cam.cancelAutoFocus();}catch(RuntimeException ignored){}},1200);
   });
  }catch(RuntimeException ignored){}
 }
 public void surfaceDestroyed(SurfaceHolder h){close();}
 public void surfaceChanged(SurfaceHolder h,int f,int w,int z){}
 public void surfaceCreated(SurfaceHolder h){
  try{
   Camera.CameraInfo info=new Camera.CameraInfo();int id=0;
   for(;id<Camera.getNumberOfCameras();id++){Camera.getCameraInfo(id,info);if(info.facing==Camera.CameraInfo.CAMERA_FACING_BACK)break;}
   Camera c=camera=Camera.open(id);Camera.Parameters p=c.getParameters();
   Camera.Size best=null;
   for(Camera.Size s:p.getSupportedPreviewSizes())if(s.width<=1920&&s.height<=1080&&(best==null||s.width*s.height>best.width*best.height))best=s;
   if(best==null)for(Camera.Size size:p.getSupportedPreviewSizes())
    if(best==null||size.width*size.height<best.width*best.height)best=size;
   if(best==null)throw new Exception();
   p.setPreviewSize(best.width,best.height);p.setPreviewFormat(android.graphics.ImageFormat.NV21);
   List<String> modes=p.getSupportedFocusModes();
   if(modes!=null)for(String mode:new String[]{"continuous-picture","continuous-video","auto"})if(modes.contains(mode)){p.setFocusMode(mode);break;}
   c.setParameters(p);c.setDisplayOrientation((info.orientation+360-m.getDisplay().getRotation()*90)%360);
   Camera.Size s=c.getParameters().getPreviewSize();
   c.setPreviewDisplay(h);
   c.setPreviewCallbackWithBuffer((data,cam)->{
    if(camera!=cam)return;
    if(data==null){cam.setPreviewCallback((raw,lens)->frame(lens,s,raw));return;}
    try{frame(cam,s,data);}finally{if(camera==cam)cam.addCallbackBuffer(data);}
   });
   for(int n=0;n<3;n++)c.addCallbackBuffer(new byte[s.width*s.height*3/2]);
   c.startPreview();
   if("auto".equals(p.getFocusMode()))focus(c);
   box.setTitle("Center QR · Tap to focus");
   m.timer.postDelayed(()->{if(camera==c&&frames==0){
    box.setTitle("No frames · Retrying camera");
    c.setPreviewCallback((raw,lens)->frame(lens,s,raw));
   }},4000);
  }catch(Exception e){fail();}
 }
 void frame(Camera c,Camera.Size s,byte[] data){
  if(camera!=c||reading||data==null||data.length<s.width*s.height||!m.valid(session))return;
  long now=SystemClock.elapsedRealtime();if(now-last<240)return;
  last=now;reading=true;frames++;
  if(frames==1||frames%5==0)box.setTitle("Scanning · "+frames+"   Tap to focus");
  byte[] luma=Arrays.copyOf(data,s.width*s.height);
  m.pool.execute(()->{
   String value;
   try{value=Scan.decode(new PlanarYUVLuminanceSource(luma,s.width,s.height,0,0,s.width,s.height,false));}
   catch(com.google.zxing.NotFoundException e){value=null;}
   catch(IllegalArgumentException e){value=Scan.message(e);}
   catch(Exception|LinkageError e){value="Camera decoder failed · "+e.getClass().getSimpleName();}
   String result=value;
   m.timer.post(()->{
    reading=false;
    if(camera!=c||!m.valid(session)||!box.isShowing())return;
    if(result==null)return;
    close();box.dismiss();done.finish(result);
   });
  });
 }
}
