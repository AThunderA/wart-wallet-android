package community.wart.beta;
class Live {public static void main(String[] args)throws Exception{
 Network n=new Network();String a="e3b5f8a07ad76d5564b14059ddd37c71eb4ac08fb52e1271";
 Network.Quote q=n.quote(a,true);
 System.out.println("head "+q.height+" fee "+q.fee+" rows "+n.history(a).size());
 n.confirm("703f8db9735c1649651f19437da117164d0ef8420434b944","fa0e45b89a86f5fda8e4151f6b9b016af765fed2f8c85776b0e3c67d834f73c6");
 System.out.println("confirmed public record");}}
