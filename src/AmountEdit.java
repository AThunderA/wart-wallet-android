package community.wart.beta;
final class AmountEdit {
 static boolean valid(CharSequence text,int from,int to,CharSequence src,int start,int end){
  if(start==end)return true;
  if(text.length()-(to-from)+(end-start)>19)return false;
  String next=text.subSequence(0,from).toString()+src.subSequence(start,end)+text.subSequence(to,text.length());
  return next.matches("[0-9]{0,10}([.,][0-9]{0,8})?");
 }
}
