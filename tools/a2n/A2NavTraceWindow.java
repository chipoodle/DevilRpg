import java.nio.file.Files;
import java.nio.file.Path;
public final class A2NavTraceWindow {
 private A2NavTraceWindow(){}
 public static void main(String[] args)throws Exception{
  if(args.length!=4)throw new IllegalArgumentException("Usage: java A2NavTraceWindow.java <trace> <uuid> <startTick> <endTick>");
  String uuid=args[1];int start=Integer.parseInt(args[2]),end=Integer.parseInt(args[3]);
  int count=0;
  for(String line:Files.readAllLines(Path.of(args[0]).toAbsolutePath().normalize())){
   if(!line.contains(uuid))continue;
   int tick=-1;
   if(line.startsWith("EVT ")){
    int p=line.indexOf("tick=");
    if(p>=0){int e=p+5;while(e<line.length()&&Character.isDigit(line.charAt(e)))e++;try{tick=Integer.parseInt(line.substring(p+5,e));}catch(Exception ignored){}}
   }else if(!line.startsWith("#")){
    try{tick=Integer.parseInt(line.split(",",4)[1]);}catch(Exception ignored){}
   }
   if(tick>=start&&tick<=end){System.out.println(line);count++;}
  }
  System.out.println("MATCHED="+count);
 }
}