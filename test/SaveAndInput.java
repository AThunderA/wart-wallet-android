package community.wart.beta;

import org.json.JSONObject;
import static community.wart.beta.Core.units;

final class SaveAndInput {
 static void ok(boolean pass){if(!pass)throw new AssertionError();}
 static final class Memory implements AccountSave.Store {
  String vault,device="orphan";
  boolean fail,failRollback,interrupted;
  int writes;
  public boolean exists(String a){return vault!=null;}
  public boolean write(String a,String v,String d){
   writes++;vault=v;device=d;
   ok(!AccountSave.visible(a));
   if(interrupted)throw new IllegalStateException();
   return !fail;
  }
  public boolean discard(String a){
   if(failRollback)return false;
   vault=device=null;return true;
  }
 }
 static void storage(){
  Memory m=new Memory();m.fail=true;
  ok(!AccountSave.create(m,"a","vault","wrap"));
  ok(!m.exists("a")&&m.device==null);
  m.fail=false;
  ok(AccountSave.create(m,"a","restored",null));
  ok(m.device==null&&"restored".equals(m.vault)&&AccountSave.visible("a"));
  ok(!AccountSave.create(m,"a","replacement","bad"));
  ok("restored".equals(m.vault)&&m.writes==2);
  m=new Memory();ok(AccountSave.create(m,"b","vault","wrapped"));
  ok("wrapped".equals(m.device)&&m.writes==1);
  m=new Memory();m.interrupted=true;m.failRollback=true;
  ok(!AccountSave.create(m,"c","unsaved","wrapper"));
  ok(m.exists("c")&&!AccountSave.visible("c"));
  ok(!AccountSave.create(m,"c","other",null)&&m.writes==1);
  System.out.println("Account save, rollback, duplicate protection and quarantine passed");
 }
 static void money(){
  for(String s:new String[]{"1,25","1.25","0,01","0.01","1","0.00000001"}){
   ok(AmountEdit.valid("",0,0,s,0,s.length()));
   long n=units(s.replace(',','.'));
   ok(n==(s.length()==10?1L:s.length()==1?100000000L:s.startsWith("0")?1000000L:125000000L));
  }
  for(String s:new String[]{"-2","+3","1,2.3","2,000,000","1 234","1.000000001","1e2","1\n2","1..2","1,234.56","١٢"})
   ok(!AmountEdit.valid("99",0,2,s,0,s.length()));
  ok(AmountEdit.valid("1",1,1,",",0,1));
  ok(AmountEdit.valid("1,25",1,4,"x.4y",1,3));
  ok(!AmountEdit.valid("1,25",2,2,".",0,1));
  ok(AmountEdit.valid("1,25",0,4,"",0,0));
  System.out.println("Amount paste, selection, precision, typing and deletion passed");
 }
 static void history()throws Exception{
  String path="/account/"+"a".repeat(48)+"/history/9223372036854775807";
  JSONObject missing=new JSONObject().put("code",57).put("error","not found");
  ok(Network.response(path,missing).getJSONArray("perBlock").length()==0);
  ok(Network.response("/transaction/lookup/x",missing)==null);
  for(String p:new String[]{"/chain/head",path}){
   if(p.equals(path))missing.put("code",58);
   try{Network.response(p,missing);throw new AssertionError();}catch(java.io.IOException expected){}
  }
  System.out.println("History not-found and unrelated node errors passed");
 }
 public static void main(String[] args)throws Exception{storage();money();history();}
}
