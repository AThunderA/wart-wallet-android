package community.wart.beta;

import java.util.HashSet;
import java.util.Set;

// SharedPreferences can publish a change in memory even when commit returns false.
// Serialize new accounts across Activity instances and keep uncertain saves hidden.
final class AccountSave {
 interface Store {
  boolean exists(String address);
  boolean write(String address,String vault,String device);
  boolean discard(String address);
 }
 private static final Set<String> uncertain=new HashSet<>();
 static synchronized boolean visible(String a){return !uncertain.contains(a);}
 static synchronized boolean create(Store store,String a,String vault,String device){
  if(store.exists(a)||!visible(a))return false;
  uncertain.add(a);
  try {
   if(store.write(a,vault,device)){uncertain.remove(a);return true;}
  } catch(RuntimeException failed) { /* fail closed */ }
  try {
   if(store.discard(a)&&!store.exists(a))uncertain.remove(a);
  } catch(RuntimeException failed) { /* quarantined until restart */ }
  return false;
 }
}
