package community.wart.beta;

// All state changes happen on the UI thread. Only one network read runs at once.
final class BalanceLoop {
 static final long INTERVAL=30000L;
 private long generation,flight;
 private boolean running;
 void invalidate(){generation++;}
 long begin(){
  if(running)return -1;
  running=true;
  return flight=generation;
 }
 boolean finish(long ticket){
  if(!running||ticket!=flight)throw new IllegalStateException();
  running=false;
  return ticket==generation;
 }
}
