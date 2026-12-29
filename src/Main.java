package community.wart.beta;
import static community.wart.beta.Core.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import android.net.Uri;
import android.hardware.biometrics.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;

public final class Main extends Activity {
 int gold=0xfffdb913,ink=0xff101113,muted=0xffb7bac2,card=0xff222428,white=0xfffafafa;
 final Network net=new Network();
 final ExecutorService pool=Executors.newSingleThreadExecutor();
 final Handler timer=new Handler(Looper.getMainLooper());
 SharedPreferences prefs;
 LinearLayout page,bar;
 Typeface regular,bold;
 volatile String active=""; String tab="",exporting="";
 volatile long expiry; volatile int session;
 boolean busy; volatile boolean visible; final BalanceLoop balanceLoop=new BalanceLoop();
 final ExecutorService balanceWorker=Executors.newSingleThreadExecutor();
 Runnable balanceRead;
 void pauseBalance(){
  balanceLoop.invalidate();
  if(balanceRead!=null)timer.removeCallbacks(balanceRead);
 }
 void scheduleBalance(long delay){
  if(balanceRead!=null&&resumed&&visible&&valid(session)&&tab.equals("home")){
   timer.removeCallbacks(balanceRead);timer.postDelayed(balanceRead,delay);
  }
 }
 void watchBalance(String a,String url,TextView bal,TextView status){
  int token=session;
  String source=url.isEmpty()?" · Dual check":" · Unverified";
  balanceRead=()->{
   if(!resumed||!visible||!valid(token)||!a.equals(active)||!tab.equals("home"))return;
   long ticket=balanceLoop.begin();if(ticket<0)return;
   status.setText("Refreshing…"+source);
   balanceWorker.execute(()->{
    Network.Quote result=null;
    try{result=reader(url).quote(a,false);}catch(Exception ignored){}
    Network.Quote q=result;
    timer.post(()->{
     if(!balanceLoop.finish(ticket)){scheduleBalance(0);return;}
     if(!resumed||!visible||!valid(token)||!a.equals(active)||!tab.equals("home"))return;
     bal.setText(q==null?"— WART":fmt(q.balance)+" WART");
     status.setText(q==null?"Unavailable · Retrying in 30s":"Block "+q.height+source);
     scheduleBalance(BalanceLoop.INTERVAL);
    });
   });
  };
  scheduleBalance(0);
 }
 AlertDialog dialog;CancellationSignal prompt;
 final Runnable timeout=()->lock();
 int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
 GradientDrawable panel(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 LinearLayout row(LinearLayout p){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);p.addView(r,new LinearLayout.LayoutParams(-1,-2));return r;}
 TextView text(LinearLayout p,String s,int size,int color,boolean strong){
  TextView t=new TextView(this);t.setText(s);t.setTypeface(strong?bold:regular);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(7),0,dp(7));p.addView(t);return t;
 }
 TextView label(String s){return text(page,s,14,muted,false);}
 void title(String s){text(page,s,27,white,true);}
 void button(LinearLayout p,String s,boolean main,Runnable run){
  Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(14);b.setTypeface(bold);b.setMinWidth(0);b.setMinimumWidth(0);
  b.setTextColor(main?Color.BLACK:white);b.setBackground(panel(main?gold:card,14));b.setPadding(dp(8),dp(12),dp(8),dp(12));b.setFilterTouchesWhenObscured(true);
  LinearLayout.LayoutParams lp=p.getOrientation()==LinearLayout.HORIZONTAL?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
  lp.setMargins(dp(3),dp(6),dp(3),dp(4));p.addView(b,lp);b.setOnClickListener(v->{if(!busy)run.run();});
 }
 void btn(String s,boolean main,Runnable run){button(page,s,main,run);}
 EditText field(String name,boolean secret){
  if(secret)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  label(name);EditText e=new EditText(this);e.setTextSize(16);e.setSingleLine();e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
  e.setInputType(InputType.TYPE_CLASS_TEXT|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
  e.setBackground(panel(card,12));e.setTextColor(white);e.setPadding(dp(14),dp(14),dp(14),dp(14));page.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 String shortId(String a){return a.substring(0,8)+"…"+a.substring(40);}
 void screen(String name){
  pauseBalance();balanceRead=null;
  if(active.isEmpty()||option("secure",false)||!Arrays.asList("home","receive","history","manage","security","send","pending","review").contains(name))
   getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
  if(!name.equals("review"))reviewDraft=null;
  tab=name;page.removeAllViews();LinearLayout r=row(page);
  ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.mark);r.addView(icon,dp(34),dp(34));
  TextView logo=text(r,"  WART",20,white,true);logo.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  text(r,"BETA 0.14",11,ink==0xfffafafa?0xff865000:gold,true);
  text(page,"Unofficial · Use test funds only",12,muted,false);
  ((ScrollView)page.getParent()).scrollTo(0,0);
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  prefs=getSharedPreferences("vault",MODE_PRIVATE);
  if(prefs.getBoolean("light",false)){ink=0xfffafafa;white=0xff141517;card=0xffe9eaed;muted=0xff53555a;}
  regular=Typeface.createFromAsset(getAssets(),"Montserrat-Regular.ttf");bold=Typeface.createFromAsset(getAssets(),"Montserrat-Bold.ttf");
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(ink);
  root.setOnApplyWindowInsetsListener((v,i)->{Insets x=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(x.left,x.top,x.right,x.bottom);return i;});
  ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(21),dp(16),dp(21),dp(25));scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
  bar=row(root);bar.setPadding(dp(8),0,dp(8),dp(8));setContentView(root);lock();
 }
 @Override protected void onStart(){super.onStart();visible=true;}
 Runnable afterAuth;
 volatile boolean resumed;boolean credentialPrompt;byte[] exportRecord;
 @Override protected void onResume(){super.onResume();resumed=true;if(!active.isEmpty()&&!valid(session)){lock();return;}if(afterAuth!=null){Runnable action=afterAuth;afterAuth=null;action.run();}scheduleBalance(0);}
 @Override protected void onPause(){resumed=false;pauseBalance();super.onPause();}
 @Override protected void onStop(){visible=false;if(!credentialPrompt&&prompt==null&&afterAuth==null&&
    (active.isEmpty()||tab.equals("secret")||tab.equals("backup")||bioSignal!=null||(!picking()&&option("background",true))))lock();super.onStop();}
 @Override protected void onDestroy(){clearSendSecret();pauseBalance();balanceRead=null;balanceWorker.shutdownNow();if(bioSignal!=null){CancellationSignal signal=bioSignal;Bio.cancel(this,signal);signal.cancel();}timer.removeCallbacksAndMessages(null);pool.shutdown();super.onDestroy();}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("exporting",exporting);b.putByteArray("exportRecord",exportRecord);if(draft!=null)b.putString("pickerAccount",draft[0]);}
 @Override protected void onRestoreInstanceState(Bundle b){super.onRestoreInstanceState(b);exporting=b.getString("exporting","");exportRecord=b.getByteArray("exportRecord");
  String account=b.getString("pickerAccount","");
  if(draft==null&&prefs.contains("key."+account))draft=new String[]{account,"","",""};}
 String[] reviewDraft;
 @Override public void onUserInteraction(){
  super.onUserInteraction();
  if(resumed&&!active.isEmpty()&&valid(session)&&!tab.equals("secret"))armTimer();
 }
 @Override public void onBackPressed(){
  if(busy)return;
  if(active.isEmpty()){if(!tab.equals("accounts"))accounts();else super.onBackPressed();return;}
  if(!valid(session)){lock();return;}
  switch(tab){
   case "home":case "secret": lock();break;
   case "review": editPayment();break;
   case "release": pending();break;
   case "file": backup();break;
   case "bio":case "rules": security();break;
   case "security":case "rotate":case "backup": manage();break;
   default: home();
  }
 }
 void editPayment(){send(reviewDraft,null);}
 CancellationSignal bioSignal;byte[] bioSecret;
 Runnable openLens;String[] draft;int pickerSession=-1;
 boolean picking(){return draft!=null&&pickerSession==session&&active.equals(draft[0])&&valid(session);}
 boolean option(String key,boolean fallback){return prefs.getBoolean(key+"."+active,fallback);}
 int minutes(){return Core.minutes(prefs.getInt("minutes."+active,2));}
 void armTimer(){
  long delay=minutes()*60000L;
  expiry=SystemClock.elapsedRealtime()+delay;
  timer.removeCallbacks(timeout);timer.postDelayed(timeout,delay);
 }
 // Main thread only. Never persist the unlocked session or share its mutable array with a worker.
 private byte[] sendSecret;
 void clearSendSecret(){wipe(sendSecret);sendSecret=null;}
 void sendUnlocked(String a,String to,long n,Network.Quote q){
  if(!active.equals(a)||!valid(session)||!visible||sendSecret==null||option("sendPassword",false)){lock();return;}
  submit(a,to,n,q,sendSecret.clone());
 }
 void lock(){
  clearSendSecret();
  openLens=null;
  if(bioSignal!=null){CancellationSignal b=bioSignal;Bio.cancel(this,b);b.cancel();}
  ++session;busy=false;active="";expiry=0;timer.removeCallbacks(timeout);
  if(dialog!=null)dialog.dismiss();afterAuth=null;if(prompt!=null)prompt.cancel();prompt=null;bar.removeAllViews();accounts();
 }
 boolean valid(int id){return session==id&&!isDestroyed()&&(active.isEmpty()||SystemClock.elapsedRealtime()<expiry);}
 void enter(String a,byte[] secret){
  if(!AccountSave.visible(a)||!accountStore.exists(a)){toast("Account not saved.");return;}
  clearSendSecret();
  if(!device(a)&&!prefs.getBoolean("sendPassword."+a,false))sendSecret=secret.clone();
  ++session;active=a;armTimer();
  bar.removeAllViews();button(bar,"Wallet",false,this::home);button(bar,"Activity",false,this::activity);button(bar,"Manage",false,this::manage);button(bar,"Lock",false,this::lock);home();
 }
 interface Job<T>{T run()throws Exception;}
 interface Done<T>{void finish(T result);}
 <T> void work(String what,Job<T> job,Done<T> done){
  int id=session;busy=true;toast(what);
  pool.execute(()->{
   try{
    T value=job.run();runOnUiThread(()->{if(!valid(id)){if(value instanceof byte[])wipe((byte[])value);return;}busy=false;done.finish(value);});
   }catch(Exception e){
    String error=e instanceof IllegalArgumentException?e.getMessage():
      e instanceof javax.crypto.BadPaddingException?"Incorrect password or damaged wallet data.":
      e instanceof java.net.SocketTimeoutException?"Node timed out. Check your connection.":
      e instanceof java.net.UnknownHostException?"Cannot reach node. Check your connection.":
      e instanceof java.io.IOException?"Cannot read data. Check the connection or file.":"Operation failed. Check your settings.";
    runOnUiThread(()->{if(!valid(id))return;busy=false;toast(error);});
   }
  });
 }
 final AccountSave.Store accountStore=new AccountSave.Store(){
  public boolean exists(String a){return prefs.contains("key."+a);}
  public boolean write(String a,String vault,String wrapped){
   SharedPreferences.Editor edit=prefs.edit().putString("key."+a,vault);
   if(wrapped==null)edit.remove("device."+a);else edit.putString("device."+a,wrapped);
   return edit.commit();
  }
  public boolean discard(String a){return prefs.edit().remove("key."+a).remove("device."+a).commit();}
 };
 byte[] vault(String a){check(AccountSave.visible(a),"Account storage failed.");String s=prefs.getString("key."+a,null);check(s!=null,"Account not found.");return bytes(s,104);}
 void accounts(){
  screen("accounts");title("Your accounts");label("Encrypted on this device. Back up each account separately. Desktop limits and payment holds do not sync.");
  for(String key:new TreeSet<>(prefs.getAll().keySet()))if(key.startsWith("key.")){
   String a=key.substring(4);if(!AccountSave.visible(a))continue;btn(prefs.getString("label."+a,"")+"  "+shortId(a)+"     ›",false,()->unlock(a));
  }
  btn("+  Create account",true,()->create(null,false));
  btn("Import private key",false,()->create(null,true));
  btn("Restore Mac or Android backup",false,()->{
   Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");startActivityForResult(i,2);
  });
  btn("Verify backup without importing",false,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),3));
  btn(prefs.getBoolean("light",false)?"Dark mode":"Light mode",false,()->{prefs.edit().putBoolean("light",!prefs.getBoolean("light",false)).apply();recreate();});
  label("Mainnet · Real transfers are irreversible. Never use a primary key in this beta.");
 }
 void unlock(String a){unlock(a,()->{});}
 void unlock(String a,Runnable next){
  screen("unlock");title("Unlock wallet");label(shortId(a));EditText pass=passwordField(a);
  Done<byte[]> verify=p->work("Verifying…",()->{try{wipe(open(vault(a),p,a));return p;}catch(Exception e){wipe(p);throw e;}},v->{try{enter(a,v);}finally{wipe(v);}next.run();});
  btn(device(a)?"Use screen lock":"Unlock",true,()->access(a,pass,"Unlock wallet",verify));
  String id=Bio.alias(a,false);
  if(prefs.contains(id))btn("Biometric unlock",false,()->Bio.run(this,id,"Unlock wallet",shortId(a),null,verify));
  btn("Back",false,this::accounts);
 }
 byte[] take(EditText field){byte[] value=field.getText().toString().getBytes(UTF_8);field.setText("");return value;}
 boolean device(String a){return prefs.contains("device."+a);}
 EditText passwordField(String a){
  if(device(a)){label("Protected by your Android screen lock.");return null;}
  return field("Wallet password",true);
 }
 void access(String a,EditText pass,String title,Done<byte[]> next){
  if(device(a))Bio.run(this,"device."+a,title,shortId(a),null,next);
  else next.finish(take(pass));
 }
 void create(byte[] source,boolean importing){
  screen("create");title(source!=null?"Restore account":importing?"Import key":"Create account");
  EditText key=importing?field("Private key · 64 hex characters",true):null;
  if(source==null)label("Leave both fields blank to use your phone screen lock. Removing your screen lock may make this wallet inaccessible. Back up your private key.");
  EditText password=field(source==null?"Wallet password · optional, 8+ characters":"Backup password",true);
  EditText repeat=source==null?field("Repeat optional password",true):null;
  btn(source!=null?"Verify & restore":"Continue",true,()->{
   boolean local=source==null&&password.length()==0&&repeat.length()==0;
   if(local&&!getSystemService(KeyguardManager.class).isDeviceSecure()){toast("Set a phone screen lock or choose a wallet password.");return;}
   if(source==null&&!local&&(!longEnough(password.getText().toString())||!password.getText().toString().equals(repeat.getText().toString()))){toast("Use matching passwords of at least 8 characters.");return;}
   byte[] p=local?random(32):take(password);if(repeat!=null)repeat.setText("");
   byte[] imported=key==null?null:take(key);
   work("Preparing account…",()->{
    byte[] k=null;try{
     if(source!=null)k=open(source,p,header(source));
     else k=imported==null?random(32):bytes(new String(imported,UTF_8).trim(),32);
     String a=address(k);check(!prefs.contains("key."+a),"Account already exists.");
     byte[] record=source!=null?source:seal(k,p);wipe(open(record,p,a));
     return java.nio.ByteBuffer.allocate(104+p.length).put(record).put(p).array();
    }finally{wipe(k);wipe(p);wipe(imported);}
   },bundle->{
    byte[] record=Arrays.copyOf(bundle,104);
    String a=hex(Arrays.copyOfRange(record,4,28));
    byte[] secret=Arrays.copyOfRange(bundle,104,bundle.length);wipe(bundle);
    Done<byte[]> save=wrapped->{
     if(local!=(wrapped!=null)||!AccountSave.create(accountStore,a,hex(record),wrapped==null?null:hex(wrapped))){
      toast("Account not saved. Check storage and restart before retrying.");return;
     }
     enter(a,secret);onboard(a);
    };
    if(local)Bio.run(this,"device."+a,"Protect wallet",shortId(a),secret,save);
    else try{save.finish(null);}finally{wipe(secret);}
   });
  });btn("Cancel",false,this::accounts);
 }
 void onboard(String a){
  screen("onboard");title("Use fingerprint unlock?");
  label("Optional · Any strong biometric enrolled on this phone may unlock this account. Sending stays separate.");
  reminder();
  EditText pass=passwordField(a);
  btn("Enable biometric unlock",true,()->access(a,pass,"Confirm account",p->enableBio(a,false,p,()->backup())));
  btn("Not now",false,this::backup);
 }
 void enableBio(String a,boolean pay,byte[] p,Runnable next){
  work("Checking account…",()->{
   try{wipe(open(vault(a),p,a));return p;}catch(Exception e){wipe(p);throw e;}
  },secret->Bio.run(this,Bio.alias(a,pay),pay?"Enable biometric sending":"Enable biometric unlock",shortId(a),secret,ok->next.run()));
 }
 byte[] read(Uri uri)throws Exception{
  try(InputStream in=getContentResolver().openInputStream(uri)){
   byte[] b=new byte[104];new DataInputStream(in).readFully(b);check(in.read()==-1,"Unexpected file length.");header(b);return b;
  }
 }
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==42){
   boolean resumeSend=picking();String[] saved=draft;draft=null;pickerSession=-1;
   if(saved==null){toast("Reopen Send and select your image again.");return;}
   Uri image=result==RESULT_OK&&data!=null?data.getData():null;
   if(resumeSend){send(saved,image);return;}
   unlock(saved[0],()->send(saved,image));
   if(image!=null)label("Unlock to read the selected QR on this device.");return;
  }
  if(result!=RESULT_OK||data==null||data.getData()==null){if(code==1){exportRecord=null;exporting="";}return;}
  Uri uri=data.getData();if(!"content".equals(uri.getScheme()))return;
  if(code==3)work("Reading…",()->read(uri),b->{
   screen("verify");title("Verify backup");EditText password=field("Backup password",true);
   btn("Verify",true,()->{byte[] p=take(password);work("Checking…",()->{try{String a=header(b);wipe(open(b,p,a));return a;}finally{wipe(p);}},a->{screen("verified");title("Backup verified");label(a);btn("Done",true,this::accounts);});});
   btn("Cancel",false,this::accounts);
  });
  if(code==2)work("Reading backup…",()->read(uri),b->create(b,false));
  if(code==1&&!exporting.isEmpty()){
   String a=exporting;exporting="";byte[] record=exportRecord;exportRecord=null;if(record==null){toast("Retry export.");return;}
   work("Checking backup…",()->{
    byte[] b=record;check(header(b).equals(a),"Account mismatch.");try(OutputStream os=getContentResolver().openOutputStream(uri,"wt")){os.write(b);}
    check(Arrays.equals(read(uri),b),"Backup verification failed.");
    check(prefs.edit().putBoolean("saved."+a,true).commit(),"Storage error.");return true;
   },v->{toast("Backup verified. Keep it separate from your password.");lock();});
  }
 }
 void center(TextView t){t.setGravity(Gravity.CENTER);t.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));}
 LinearLayout tile(){
  LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(16),dp(14),dp(16),dp(14));c.setBackground(panel(card,22));
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.setMargins(0,dp(10),0,dp(6));page.addView(c,l);return c;
 }
 void action(LinearLayout parent,String symbol,String name,Runnable run){
  LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);col.setGravity(Gravity.CENTER);
  parent.addView(col,new LinearLayout.LayoutParams(0,-2,1));
  TextView icon=new TextView(this);icon.setGravity(Gravity.CENTER);icon.setText(symbol);icon.setTextSize(26);icon.setTextColor(Color.BLACK);icon.setBackground(panel(gold,28));col.addView(icon,dp(52),dp(52));
  text(col,name,12,white,true);col.setFilterTouchesWhenObscured(true);col.setOnClickListener(v->{if(!busy)run.run();});
 }
 void home(){
  String a=active;screen("home");
  String name=prefs.getString("label."+a,"");
  btn((name.isEmpty()?"Account":name)+"   ·   "+shortId(a)+"   ▾",false,this::lock);
  LinearLayout hero=tile();center(text(hero,"TOTAL BALANCE",11,muted,true));
  TextView bal=text(hero,"— WART",28,white,true);center(bal);bal.setSingleLine();bal.setAutoSizeTextTypeUniformWithConfiguration(14,28,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  String url=prefs.getString("node","");
  TextView status=text(hero,url.isEmpty()?"Refreshing… · Dual check":"Read only · Unverified",13,muted,false);center(status);
  LinearLayout actions=row(page);actions.setPadding(0,dp(16),0,dp(12));
  action(actions,"↗","Send",this::send);action(actions,"↙","Receive",this::receive);
  watchBalance(a,url,bal,status);
  action(actions,"↻","Refresh",()->scheduleBalance(0));

  if(prefs.contains("hold."+a)){btn("Pending · View transfer",false,this::pending);watchHold(a,label("Waiting for confirmations · Do not resend."));}
  text(page,"Assets",19,white,true);
  LinearLayout asset=row(tile());ImageView coin=new ImageView(this);coin.setImageResource(R.drawable.mark);asset.addView(coin,dp(38),dp(38));
  TextView token=text(asset,"   Warthog",16,white,true);token.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  text(asset,"WART",13,muted,true);
  asset.setOnClickListener(v->{if(!busy)receive();});
  if(!prefs.getBoolean("saved."+a,false)&&!option("copied",false)){
   reminder();btn("Back up wallet",true,this::backup);
  }
  label(url.isEmpty()?"Auto-refresh every 30s · Both public nodes see your address.":"Auto-refresh every 30s · Read-only queries via "+url);
 }
 void activity(){
  String a=active,url=prefs.getString("node","");
  work("Loading activity…",()->reader(url).history(a),rows->{screen("history");title("Activity");btn("Back",false,this::home);if(rows.isEmpty())label("No activity.");for(String s:rows)label(s);});
 }
 void receive(){
  String a=active;screen("receive");title("Receive WART");
  try{
   BitMatrix m=new QRCodeWriter().encode(a,BarcodeFormat.QR_CODE,512,512);Bitmap b=Bitmap.createBitmap(512,512,Bitmap.Config.RGB_565);
   for(int y=0;y<512;y++)for(int x=0;x<512;x++)b.setPixel(x,y,m.get(x,y)?Color.BLACK:Color.WHITE);
   ImageView img=new ImageView(this);img.setImageBitmap(b);page.addView(img,new LinearLayout.LayoutParams(-1,dp(236)));
  }catch(Exception ignored){label("QR unavailable");}
  label(a).setTypeface(Typeface.MONOSPACE);
  btn("Copy address",true,()->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("WART",a));toast("Address copied.");});
  if(!option("saved",false)&&!option("copied",false)){reminder();btn("Back up wallet",false,this::backup);}
 }
 void reminder(){
  LinearLayout note=tile();
  text(note,"Don’t forget to back up your wallet.",16,white,true);
  text(note,"Your private key, your wallet!",15,ink==0xfffafafa?0xff865000:gold,true);
  text(note,"Anyone with your key can spend your WART. Keep it offline and never share it.",13,muted,false);
 }
 void backup(){
  String a=active;screen("backup");title("Back up wallet");reminder();
  label("Write down all 64 characters in order. Restore with Import private key. Your phone lock cannot recover a lost wallet.");
  EditText pass=passwordField(a);
  btn("Reveal private key",true,()->access(a,pass,"Reveal private key",p->work("Verifying…",()->{
   try{return open(vault(a),p,a);}finally{wipe(p);}
  },this::reveal)));
  btn("Encrypted file · optional",false,this::fileBackup);
  btn("Later",false,this::home);
 }
 void reveal(byte[] k){
  if(!visible||!resumed){wipe(k);lock();return;}String a=active;screen("secret");title("Private key");label("Keep this offline. The key hides in 60 seconds.");
  String key=hex(k);wipe(k);
  TextView t=text(tile(),key,18,white,true);t.setTypeface(Typeface.MONOSPACE);t.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
  btn("Copy private key",false,()->{
   dialog=new AlertDialog.Builder(this).setTitle("Copy private key?").setMessage("Clipboard history, keyboards or synced devices may keep a copy. Writing it down offline is safer.").setNegativeButton("Cancel",null).setPositiveButton("Copy",(d,w)->{
    if(!tab.equals("secret")||!active.equals(a)||!visible)return;
    String tag="WART-"+UUID.randomUUID();
    ClipboardManager cm=getSystemService(ClipboardManager.class);
    ClipData clip=ClipData.newPlainText(tag,key);PersistableBundle flags=new PersistableBundle();flags.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(flags);
    cm.setPrimaryClip(clip);toast("Private key copied. Keep it secret.");
    timer.postDelayed(()->{try{ClipDescription desc=cm.getPrimaryClipDescription();if(desc!=null&&tag.equals(desc.getLabel()))cm.clearPrimaryClip();}catch(Exception ignored){}},30000);
   }).create();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.setOnDismissListener(d->{if(dialog==d)dialog=null;});dialog.show();
  });
  btn("I saved my private key",true,()->{prefs.edit().putBoolean("copied."+a,true).apply();home();});
  btn("Hide",false,this::home);
  Runnable hide=()->{if(tab.equals("secret")&&t.isAttachedToWindow())lock();};
  timer.postDelayed(hide,60000);
  t.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){}
   public void onViewDetachedFromWindow(View v){timer.removeCallbacks(hide);t.setText("");}
  });
 }
 void fileBackup(){
  String a=active;
  if(!device(a)){exportFile(a,vault(a));return;}
  screen("file");title("Encrypted backup");
  label("Choose a separate recovery password for this file. Your screen lock stays on this phone.");
  EditText first=field("File password · 8+ characters",true),again=field("Repeat file password",true);
  btn("Create file",true,()->{
   if(!longEnough(first.getText().toString())||!first.getText().toString().equals(again.getText().toString())){toast("Check both file passwords.");return;}
   access(a,null,"Export encrypted backup",p->{
    byte[] filePass=take(first);again.setText("");
    work("Encrypting…",()->{byte[] k=null;try{k=open(vault(a),p,a);byte[] record=seal(k,filePass);wipe(open(record,filePass,a));return record;}finally{wipe(p);wipe(filePass);wipe(k);}},b->exportFile(a,b));
   });
  });
 }
 void exportFile(String a,byte[] record){
  exporting=a;exportRecord=record;
  try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,a+".wartbackup"),1);}
  catch(ActivityNotFoundException e){exporting="";exportRecord=null;toast("No file picker available.");}
 }
 Network reader(String url)throws Exception{return url.isEmpty()?net:new Network(url);}
 String value(EditText e){return e.getText().toString().trim();}
 void toggle(String key,String title,boolean fallback){
  CheckBox c=new CheckBox(this);c.setText(title);c.setTextColor(white);c.setTextSize(15);
  c.setMinHeight(dp(50));c.setChecked(option(key,fallback));c.setFilterTouchesWhenObscured(true);
  c.setButtonTintList(android.content.res.ColorStateList.valueOf(white));page.addView(c);
  c.setOnCheckedChangeListener((v,on)->{
   prefs.edit().putBoolean(key+"."+active,on).apply();
   if(key.equals("sendPassword")){
    clearSendSecret();
    if(!on){lock();toast("Unlock again to enable password-free sending.");}
    return;
   }
   if(key.equals("secure")){
    if(on)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
   }
  });
 }
 void security(){
  screen("security");title("Security settings");label("For "+shortId(active)+" on this device. Changes save automatically.");
  if(!device(active)){
   if(prefs.contains(Bio.alias(active,true)))label("Biometric sending is on. Disable it in Biometric settings to change password prompts.");
   else toggle("sendPassword","Require wallet password before sending",false);
   label("Biometric sending takes priority. With both off, an unlocked wallet can send after confirmation.");
  }
  toggle("fullReview","Full review · custom fee and extra device check for password sends",false);
  toggle("suffix","Confirm last 8 recipient characters",false);
  toggle("background","Lock when leaving the app",true);
  label("Picking a QR image keeps this session open until the timer expires.");
  toggle("secure","Block screenshots",false);
  label("Allowing captures exposes balances and addresses. Password and private key screens stay protected.");
  text(page,"Auto-lock after inactivity",16,white,true);
  LinearLayout choices=row(page);
  for(int n:new int[]{2,5,15})button(choices,n+" min",minutes()==n,()->{
   prefs.edit().putInt("minutes."+active,n).apply();armTimer();security();
  });
  label("Activity resets the timer. Background time counts.");
  btn("Biometric settings",false,this::biometrics);
  btn("Transfer rules",false,this::rules);
  btn("Done",true,this::manage);
 }
 void manage(){
  String a=active;screen("manage");title("Manage account");label(a);
  EditText nickname=field("Local name · visible while locked",false);nickname.setText(prefs.getString("label."+a,""));
  btn("Save name",false,()->{if(nickname.length()>24){toast("Maximum 24 characters.");return;}prefs.edit().putString("label."+a,value(nickname)).apply();toast("Name saved.");});
  btn("Security settings",true,this::security);
  label("Biometrics, transfer rules and auto-lock");
  btn("Back up wallet",false,this::backup);
  btn(device(a)?"Set wallet password":"Change wallet password",false,this::rotate);
  label("For backup verification and theme, lock the wallet.");
  EditText url=field("Custom node · HTTPS origin",false);url.setText(prefs.getString("node",""));
  label("This node sees your queries. Payments require switching back to built-in nodes. History uses one server.");
  btn("Test & use read-only node",false,()->{String u=value(url);work("Testing chain head…",()->{Network n=new Network(u);Network.headCheck(n.call(0,"/chain/head",null));return n.custom;},v->{prefs.edit().putString("node",v).apply();home();});});
  btn("Use built-in nodes",false,()->{prefs.edit().remove("node").apply();home();});
 }
 void rules(){
  String a=active;screen("rules");title("Transfer rules");label("Optional for this account on this device. By default there is no payment cap or recipient list. Saving replaces all previous rules.");
  EditText limit=field("Maximum WART including fee · blank for unlimited",false),list=field("Up to 8 addresses, comma separated · blank allows all",false),pass=passwordField(a);
  if(prefs.contains("rules."+a))btn("Load current rules",false,()->{
   access(a,pass,"Load rules",p->work("Loading…",()->{try{return Rules.load(a,p,prefs.getString("rules."+a,null));}finally{wipe(p);}},r->{limit.setText(r.cap==0?"":fmt(r.cap));list.setText(String.join(",",r.allowed));}));
  });
  btn("Review replacement",true,()->{
   Rules r;try{r=new Rules(value(limit),value(list));}catch(Exception e){toast("Check limit and addresses.");return;}
   dialog=new AlertDialog.Builder(this).setTitle("Replace rules?").setMessage(r.describe()).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
    access(a,pass,"Save rules",p->work("Saving…",()->{try{wipe(open(vault(a),p,a));check(prefs.edit().putString("rules."+a,r.save(a,p)).commit(),"Storage error.");return true;}finally{wipe(p);}},ok->home()));
   }).show();
  });
 }
 void biometrics(){
  String a=active;screen("bio");title("Biometrics");label(shortId(a));
  label("Any strong biometric enrolled on this device may authorize enabled actions. Back up your private key separately.");
  EditText pass=passwordField(a);
  for(boolean pay:new boolean[]{false,true}){
   String id=Bio.alias(a,pay),name=pay?"biometric sending":"biometric unlock";
   boolean enabled=prefs.contains(id);
   btn((enabled?"Disable ":"Enable ")+name,false,()->{
    if(enabled){
     access(a,pass,"Disable "+name,p->work("Disabling…",()->{
      try{wipe(open(vault(a),p,a));Bio.remove(this,id);return true;}finally{wipe(p);}
     },v->biometrics()));return;
    }
    access(a,pass,"Verify account",p->enableBio(a,pay,p,this::biometrics));
   });
  }
  label("Biometric sending replaces the standard prompt. Disabling it restores "+(device(a)?"screen lock.":option("sendPassword",false)?"password verification.":"sending without a password after confirmation."));
  label("Changing the wallet password disables both options. If enrollment changes, use your usual login and set up biometrics again.");
 }
 void rotate(){
  String a=active;
  screen("rotate");title("Change password");label("Old backups still work with the old password. Export a new backup after changing.");
  EditText old=passwordField(a),next=field("New password · 8+ characters",true),again=field("Repeat new password",true);
  btn("Change & lock",true,()->{
   if(!longEnough(next.getText().toString())||!next.getText().toString().equals(again.getText().toString())){toast("Check new passwords.");return;}
   access(a,old,"Set wallet password",p->{byte[] n=take(next);again.setText("");
   work("Updating…",()->{byte[] k=null;try{
    k=open(vault(a),p,a);byte[] record=seal(k,n);wipe(open(record,n,a));
    SharedPreferences.Editor e=prefs.edit();String rules=prefs.getString("rules."+a,null);
    if(rules!=null)e.putString("rules."+a,Rules.load(a,p,rules).save(a,n));
    for(boolean pay:new boolean[]{true,false})if(prefs.contains(Bio.alias(a,pay)))Bio.remove(this,Bio.alias(a,pay));
    check(e.remove("device."+a).putString("key."+a,hex(record)).putBoolean("saved."+a,false).commit(),"Storage error.");try{Bio.store().deleteEntry("device."+a);}catch(Exception ignored){}return true;
   }finally{wipe(k);wipe(n);wipe(p);}},ok->{lock();toast("Password changed. Update any file backups.");});});
  });
 }
 void authenticate(String title,String subtitle,Runnable action){
  int token=session,methods=BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL;
  if(getSystemService(BiometricManager.class).canAuthenticate(methods)!=BiometricManager.BIOMETRIC_SUCCESS){toast("Enable a device screen lock.");return;}
  busy=true;
  prompt=new CancellationSignal();
  new BiometricPrompt.Builder(this).setTitle(title).setSubtitle(subtitle).setAllowedAuthenticators(methods).build().authenticate(prompt,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
   public void onAuthenticationError(int code,CharSequence why){if(token==session){prompt=null;busy=false;if(!visible||!valid(token))lock();else toast("Authorization cancelled.");}}
   public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
    if(token!=session)return;prompt=null;
    Runnable proceed=()->{if(!valid(token)){lock();return;}busy=false;action.run();};
    if(resumed)proceed.run();else afterAuth=proceed;
   }
  });
 }
 void clearHold(String a,String id){
  check(id.equals(prefs.getString("hold."+a,null))&&prefs.edit().remove("hold."+a).remove("pin."+a).commit(),"Hold changed or storage error.");
 }
 void pending(){
  String a=active,id=prefs.getString("hold."+a,null);if(id==null)return;
  screen("pending");title("Pending transfer");label(id);watchHold(a,label("Checking confirmations…"));label("Do not resend. Two confirmations on both built-in nodes are required. Missing transfers can be reviewed after 8,300 blocks.");
  btn("Check confirmation",true,()->work("Checking both nodes…",()->{
   int count=net.progress(a,id);
   if(count==2){clearHold(a,id);return -1L;}
   if(count>=0)return -2L-count;
   int height=net.commonHeight(),pin=prefs.getInt("pin."+a,0);
   if(pin==0){pin=height;check(prefs.edit().putInt("pin."+a,pin).commit(),"Storage error.");}
   return Math.max(0L,pin+8301L-height);
  },left->{
   if(left==-1){confirmedPage(id);return;}
   if(left<-1){toast("Confirmations: "+(-2-left)+"/2");return;}
   pending();if(left>0){label("Missing on both nodes. Blocks until review · "+left);return;}
   btn("Review expired hold",false,()->authenticate("Review expired hold",shortId(a),()->{
    screen("release");title("Release local hold?");label(id);label("Check history independently first. Clearing does not cancel or resend the payment. A duplicate could cost funds.");
    EditText pass=passwordField(a);
    btn("Clear hold without resending",true,()->access(a,pass,"Clear local hold",p->{int token=session;
     work("Rechecking…",()->{try{wipe(open(vault(a),p,a));int pin=prefs.getInt("pin."+a,0);
      check(pin>0&&net.commonHeight()>pin+8300L&&!net.confirm(a,id)&&valid(token),"Cannot release hold.");clearHold(a,id);return true;
     }finally{wipe(p);}},ok->home());}));
   }));
  }));
 }
 @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
  super.onRequestPermissionsResult(code,names,results);
  if(code!=41)return;
  Runnable action=openLens;openLens=null;
  if(action!=null&&results.length>0&&results[0]==0)action.run();else toast("Camera permission required. You can choose an image.");
 }
 String imageAddress(Uri uri){
  Bitmap b=null;
  try{
   check("content".equals(uri.getScheme()),"Choose a local image file.");
   b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,source)->{
    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
    check((long)w*h<=64000000L,"Image too large.");
    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
    int max=Math.max(w,h);
    if(max>3000)decoder.setTargetSize(Math.max(1,(int)(w*3000L/max)),Math.max(1,(int)(h*3000L/max)));
   });
   int w=b.getWidth(),h=b.getHeight();int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
   b.recycle();b=null;
   try{return Scan.decode(new com.google.zxing.RGBLuminanceSource(w,h,pixels));}
   catch(IllegalArgumentException e){return Scan.message(e);}
  }catch(com.google.zxing.NotFoundException e){return "Image opened, no QR found. Crop around the code and keep its border.";}
  catch(IllegalArgumentException e){return "Cannot load image. Try a smaller PNG or JPEG.";}
  catch(Exception|LinkageError e){return "Image read failed · "+e.getClass().getSimpleName();}
  finally{if(b!=null)b.recycle();}
 }
 void quickSend(String a,EditText amount,EditText dest){
  int token=session;
  TextView summary=text(page,"Fetching fee…",15,white,true);
  EditText tail=option("suffix",false)?field("Confirm last 8 address characters",false):null;
  boolean quick=prefs.contains(Bio.alias(a,true));
  EditText pass=quick||device(a)||!option("sendPassword",false)?null:field("Wallet password",true);
  Network.Quote[] quote={null};
  Runnable update=()->{
   Network.Quote q=quote[0];if(q==null)return;
   String s="Auto fee  "+fmt(q.fee)+" WART";
   try{
    long n=units(value(amount).replace(',','.'));
    Network.validate(q,n);
    s+="  ·  Total  "+fmt(n+q.fee)+" WART";
   }catch(Exception ignored){}
   summary.setText(s);
  };
  android.text.TextWatcher changed=new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(android.text.Editable e){
    if(pass!=null)pass.setText("");
    if(tail!=null)tail.setText("");
    update.run();
   }
  };
  dest.addTextChangedListener(changed);amount.addTextChangedListener(changed);
  boolean[] fetching={false};int[] retries={0};Runnable[] retry=new Runnable[1];
  Runnable fetch=()->{
   if(fetching[0])return;
   fetching[0]=true;
   quote[0]=null;summary.setText("Fetching fee…");
   if(pass!=null)pass.setText("");
   balanceWorker.execute(()->{
    Network.Quote result=null;
    try{result=Network.price(net.quote(a,true),"");}catch(Exception ignored){}
    Network.Quote q=result;
    timer.post(()->{
     if(!valid(token)||summary.getParent()!=page||!a.equals(active))return;
     fetching[0]=false;quote[0]=q;
     if(q==null){
      boolean again=retries[0]++<2;
      summary.setText(again?"Fee unavailable. Retrying…":"Fee unavailable. Tap to retry.");
      if(again)timer.postDelayed(retry[0],3000);
     }else{retries[0]=0;update.run();}
    });
   });
  };
  retry[0]=()->{if(valid(token)&&resumed&&!busy&&summary.getParent()==page&&quote[0]==null)fetch.run();};
  summary.setOnClickListener(v->{if(!busy)fetch.run();});
  if(quick)label("Biometric verification follows confirmation.");
  btn("Send WART",true,()->{
    Network.Quote q=quote[0];
    if(q==null){if(fetching[0])toast("Waiting for fee…");else fetch.run();return;}
    String to=value(dest).toLowerCase(Locale.ROOT);
    long n;
    try{
     body(to);check(!a.equals(to),"Cannot send to self.");
     n=units(value(amount).replace(',','.'));Network.validate(q,n);
     if(tail!=null)check(to.substring(40).equals(value(tail).toLowerCase(Locale.ROOT)),"Address mismatch.");
    }catch(Exception e){toast(e.getMessage()==null?"Check amount and recipient.":e.getMessage());return;}
    if(!quick&&pass!=null&&pass.length()==0){pass.requestFocus();toast("Enter wallet password.");return;}
    String title="Send "+fmt(n+q.fee)+" WART total";
    Done<byte[]> sign=p->{
     if(!valid(token)||!a.equals(active)||!dest.isAttachedToWindow()){wipe(p);return;}
     submit(a,to,n,q,p);
    };
    if(dialog!=null&&dialog.isShowing())return;
    String details="Amount: "+fmt(n)+" WART\nNetwork fee: "+fmt(q.fee)
      +" WART\nTotal: "+fmt(n+q.fee)+" WART\n\nTo:\n"+to;
    dialog=new AlertDialog.Builder(this).setTitle("Confirm transfer").setMessage(details)
      .setNegativeButton("Cancel",null).setPositiveButton("Confirm",(d,w)->{
       if(dialog!=d||busy||!valid(token)||!visible||!resumed||!a.equals(active)
          ||!dest.isAttachedToWindow()||quote[0]!=q)return;
       dialog=null;
       if(quick){if(pass!=null)pass.setText("");Bio.run(this,Bio.alias(a,true),title,"To "+shortId(to),null,sign);}
       else if(pass==null&&!device(a))sendUnlocked(a,to,n,q);
       else access(a,pass,title+" to "+shortId(to),sign);
      }).create();
    dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    dialog.setOnDismissListener(d->{if(dialog==d)dialog=null;});
    dialog.show();
   });
  btn("Max",false,()->{
   Network.Quote q=quote[0];
   if(q!=null)amount.setText(fmt(Math.max(0,q.balance-q.fee)));else fetch.run();
  });
  fetch.run();
 }
 void watchHold(String a,TextView status){
  String id=prefs.getString("hold."+a,null);if(id==null)return;
  int token=session;
  timer.postDelayed(new Runnable(){
   public void run(){
    if(!valid(token)||!status.isAttachedToWindow()||!a.equals(active)||!id.equals(prefs.getString("hold."+a,null)))return;
    if(!visible||!resumed||busy){timer.postDelayed(this,5000);return;}
    pool.execute(()->{
     int result;
     try{result=net.progress(a,id);}catch(Exception e){result=-2;}
     int count=result;
     timer.post(()->{
      if(!valid(token)||!a.equals(active)||!id.equals(prefs.getString("hold."+a,null)))return;
      if(!status.isAttachedToWindow())return;
      status.setText(count==-2?"Cannot verify both nodes. Retrying…":count==-1?"Not yet found on either node · 0/2":"Confirmations · "+count+"/2");
      if(count==2&&!busy){
       try{clearHold(a,id);}catch(Exception e){toast("Could not update pending status.");return;}
       confirmedPage(id);
      }else if(status.isAttachedToWindow())timer.postDelayed(this,15000);
     });
    });
   }
  },1500);
 }
 void loadFullFee(String a,EditText fee,TextView status,int token,int attempt){

  balanceWorker.execute(()->{
   try{
    Network.Quote q=net.quote(a,true);
    timer.post(()->{
     if(valid(token)&&status.getParent()==page&&status.getText().equals("Fetching fee…"))
      status.setText("Minimum "+fmt(q.minimum)+" WART");
    });
   }catch(Exception e){
    timer.postDelayed(()->{
     if(!valid(token)||status.getParent()!=page||!status.getText().equals("Fetching fee…"))return;
     if(attempt<2&&resumed)loadFullFee(a,fee,status,token,attempt+1);
     else status.setText("Fee unavailable. Tap Check fee.");
    },3000);
   }
  });
 }
 void send(){send(null,null);}
 void send(String[] saved,Uri image){
  String a=active;if(prefs.contains("hold."+a)){pending();return;}

  if(!prefs.getString("node","").isEmpty()){toast("Switch to built-in nodes to send.");manage();return;}
  screen("send");title("Send WART");label("From "+shortId(a));
  boolean full=option("fullReview",false);
  EditText amount=field("Amount · WART",false);
  // Keep the text key listener: DigitsKeyListener silently strips commas and signs.
  amount.setRawInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
  amount.setFilters(new android.text.InputFilter[]{(src,start,end,dst,from,to)->{
   if(AmountEdit.valid(dst,from,to,src,start,end))return null;
   amount.setError("Use one decimal point or comma, up to 8 decimal places. No grouping or signs.");
   return dst.subSequence(from,to);
  }});
  EditText dest=field("Recipient",false);
  dest.setSingleLine(false);dest.setMaxLines(3);dest.setHorizontallyScrolling(false);
  LinearLayout scan=row(page);
  TextView feedback=label("Scan one WART address. Check the full result.");
  EditText fee=full?field("Custom fee · blank for Auto",false):new EditText(this);
  if(saved!=null){dest.setText(saved[1]);amount.setText(saved[2]);fee.setText(saved[3]);}
  int token=session;
  Done<String> fill=v->{
   if(!valid(token)||!tab.equals("send"))return;
   if(v==null||!v.matches("[0-9a-f]{48}")){
    dest.setText("");feedback.setText(v==null?"Could not read QR.":v);return;
   }
   dest.setText(v);dest.setSelection(0);
   dest.clearFocus();
   getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(dest.getWindowToken(),0);
   feedback.setText(v.equals(a)?"QR read · This is your own account. Choose another recipient.":"QR read · Verify recipient before sending\n"+v);
  };
  button(scan,"Scan QR",false,()->{
   Runnable show=()->{if(valid(token)&&dest.isAttachedToWindow()){dest.setText("");feedback.setText("Scan one WART address.");new Lens(this,fill);}};
   if(checkSelfPermission(android.Manifest.permission.CAMERA)==0)show.run();
   else{openLens=show;requestPermissions(new String[]{android.Manifest.permission.CAMERA},41);}
  });
  button(scan,"From image",false,()->{
   pickerSession=session;draft=new String[]{a,value(dest),value(amount),value(fee)};
   try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),42);}
   catch(ActivityNotFoundException e){draft=null;toast("No image picker available.");}
  });
  if(image!=null){dest.setText("");feedback.setText("Reading image…");work("Reading QR locally…",()->imageAddress(image),fill);}
  if(!full){quickSend(a,amount,dest);return;}
  label("Auto uses the higher node minimum and pauses above 0.3 WART. Higher custom fees require extra confirmation.");
  TextView status=label("Fetching fee…");
  loadFullFee(a,fee,status,session,0);
  LinearLayout r=row(page);
  for(String name:new String[]{"Check fee","Max"})button(r,name,false,()->{
   String f=value(fee);work("Checking…",()->Network.price(net.quote(a,true),f),q->{
    status.setText("Minimum "+fmt(q.minimum)+" · Selected "+fmt(q.fee)+" WART");
    if(name.equals("Max")&&value(fee).equals(f))amount.setText(fmt(Math.max(0,q.balance-q.fee)));
   });
  });
  btn("Review transfer",true,()->{
   if(!value(fee).isEmpty()){
    try{
     long raw=units(value(fee).replace(',','.')),step=1L<<Math.max(0,53-Long.numberOfLeadingZeros(raw));
     if(raw%step!=0&&raw<(1L<<54)){
      String rounded=fmt(raw-raw%step);
      dialog=new AlertDialog.Builder(this).setTitle("Round fee down?").setMessage(fmt(raw)+" → "+rounded+" WART. Review again to check the minimum.").setNegativeButton("Cancel",null).setPositiveButton("Use rounded fee",(d,w)->fee.setText(rounded)).show();return;
     }
    }catch(IllegalArgumentException e){toast("Invalid fee.");return;}
   }
   String to=value(dest).toLowerCase(Locale.ROOT),s=value(amount).replace(',','.'),f=value(fee);
   work("Checking fees and balance…",()->{body(to);check(!a.equals(to),"Cannot send to self.");long n=units(s);
    Network.Quote q=Network.price(net.quote(a,true),f);Network.validate(q,n);return q;},q->review(a,to,units(s),q));
  });
 }
 void review(String a,String to,long n,Network.Quote q){
  reviewDraft=new String[]{a,to,fmt(n),q.manual?fmt(q.fee):""};
  screen("review");title("Review payment");label("Mainnet · irreversible · From "+shortId(a));label("Node minimums · "+fmt(q.low)+" / "+fmt(q.minimum)+" WART");label("Recipient");text(page,to,15,white,true);
  label("Amount   "+fmt(n)+" WART\n"+(q.manual?"Custom":"Auto")+" fee   "+fmt(q.fee)+" WART");
  if(q.manual)text(page,"Custom fee overrides Auto safeguards. Check fee carefully.",15,white,true);
  text(page,"Total   "+fmt(n+q.fee)+" WART",20,white,true);
  EditText tail=option("suffix",false)?field("Confirm last 8 address characters",false):null;
  boolean quick=prefs.contains(Bio.alias(a,true));
  EditText pass=quick||device(a)||!option("sendPassword",false)?null:passwordField(a);
  label(quick?"Confirm with biometrics.":"Device verification required.");
  btn("Confirm & send",true,()->{
    if(pass!=null&&pass.length()==0){toast("Enter wallet password.");return;}
    if(tail!=null&&!to.substring(40).equals(value(tail).toLowerCase(Locale.ROOT))){toast("Address mismatch.");return;}
    Runnable proceed=()->{
     String title="Send "+fmt(n+q.fee)+" WART total";
     if(quick)Bio.run(this,Bio.alias(a,true),title,"To "+shortId(to),null,p->submit(a,to,n,q,p));
     else if(device(a))access(a,null,title+" to "+shortId(to),p->submit(a,to,n,q,p));
     else authenticate(title,"To "+shortId(to),()->{if(pass!=null)submit(a,to,n,q,take(pass));else sendUnlocked(a,to,n,q);});
    };
    if(q.manual&&Network.highFee(q.fee)){
     dialog=new AlertDialog.Builder(this).setTitle("High fee").setMessage("Pay "+fmt(q.fee)+" WART in fees alone?").setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->proceed.run()).show();
    }else proceed.run();
   });
  btn("Cancel",false,this::editPayment);
 }
 void confirmedPage(String id){
  screen("confirmed");title("Transfer confirmed");label("Confirmations · 2/2");label(id);
  btn("Done",true,this::home);
 }
 void submittedPage(String a,String to,long n,Network.Quote q,String hash){
  screen("submitted");title("Transfer submitted");
  label("Amount  "+fmt(n)+" WART\nNetwork fee  "+fmt(q.fee)+" WART");
  text(page,"Total  "+fmt(n+q.fee)+" WART",20,white,true);
  label("To");label(to);label("Transaction ID");label(hash);
  watchHold(a,label("Waiting for confirmations · 0/2"));
  btn("Done",true,this::home);
 }
 void submit(String a,String to,long n,Network.Quote q,byte[] p){
    int token=session;
    boolean full=option("fullReview",false);
    work("Rechecking and sending…",()->{
     byte[] k=null;
     try{
      Rules.forPayment(a,p,prefs.getString("rules."+a,null)).enforce(to,n+q.fee);
      Network.Quote current=net.quote(a,true);
      if(Network.needsReview(q,current))return "";
      Network.price(current,q.manual?fmt(q.fee):"");Network.validate(current,n);
      k=open(vault(a),p,a);
      check(valid(token)&&visible,"Session expired.");
      Network.Signed tx=new Network.Signed(k,to,n,current);
      net.broadcast(tx,()->{
       check(valid(token)&&visible&&resumed,"Stopped before submission.");
       check(!prefs.contains("hold."+a)&&prefs.edit().putString("hold."+a,tx.hash)
        .putInt("pin."+a,current.ref).commit(),"Payment paused. Check local storage.");
       if(!valid(token)||!visible||!resumed){
        clearHold(a,tx.hash);
        throw new IllegalArgumentException("Stopped before submission.");
       }
      });
      return tx.hash;
     }catch(Exception e){if(prefs.contains("hold."+a))return null;throw e;}
     finally{wipe(k);wipe(p);}
    },hash->{
     if(hash==null){pending();label("Submission result unknown. Do not resend.");}
     else if(hash.isEmpty()){
      send(new String[]{a,to,fmt(n),""},null);
      toast("Fee changed. Check the updated automatic fee and confirm again.");
      if(full)label("Fee changed. Auto selected. Review the new quote before sending.");
     }else submittedPage(a,to,n,q,hash);
    });
 }
}
