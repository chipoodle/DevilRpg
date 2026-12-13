import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
public final class FilterA2NavTraceEvents {
 private FilterA2NavTraceEvents(){}
 public static void main(String[] args)throws Exception{
  if(args.length<3)throw new IllegalArgumentException("Usage: java FilterA2NavTraceEvents.java <trace> <uuid> <token1,token2,...> [limit]");
  String uuid=args[1]; Set<String> tokens=new LinkedHashSet<>(Arrays.asList(args[2].split(",")));
  int limit=args.length>3?Integer.parseInt(args[3]):300; int count=0;
  for(String line:Files.readAllLines(Path.of(args[0]).toAbsolutePath().normalize())){
   if(!line.contains(uuid))continue;
   boolean match=false; for(String token:tokens)if(line.contains(token)){match=true;break;}
   if(match){System.out.println(line);if(++count>=limit){System.out.println("TRUNCATED "+count);break;}}
  }
  System.out.println("MATCHED="+count);
 }
}