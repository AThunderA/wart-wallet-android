package community.wart.beta;
class Refresh{
 public static void main(String[] args){
  BalanceLoop loop=new BalanceLoop();
  long first=loop.begin();
  if(first<0||loop.begin()!=-1)throw new AssertionError("duplicate read");
  loop.invalidate();
  loop.invalidate();
  if(loop.finish(first))throw new AssertionError("stale read");
  long next=loop.begin();
  if(next<0||!loop.finish(next)||BalanceLoop.INTERVAL!=30000L)throw new AssertionError("resume");
  if(!loop.finish(loop.begin()))throw new AssertionError("retry");
  System.out.println("Balance refresh duplicate, stale, resume and retry checks passed");
 }
}
