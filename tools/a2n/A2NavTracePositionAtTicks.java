import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
public final class A2NavTracePositionAtTicks {
  private A2NavTracePositionAtTicks() {}
  public static void main(String[] args) throws Exception {
    if(args.length<3) throw new IllegalArgumentException("Usage: java A2NavTracePositionAtTicks.java <trace> <tick1,tick2,...> <uuid...>");
    Path file=Path.of(args[0]).toAbsolutePath().normalize();
    Set<Integer> targets=new TreeSet<>();
    for(String t:args[1].split(",")) targets.add(Integer.parseInt(t));
    Map<String,Map<Integer,String>> result=new LinkedHashMap<>();
    for(int i=2;i<args.length;i++) result.put(args[i],new LinkedHashMap<>());
    for(String line:Files.readAllLines(file)){
      if(line.isBlank()||line.startsWith("#")||line.startsWith("EVT ")) continue;
      String[] c=line.split(",",14);
      if(c.length<8) continue;
      int tick; try{tick=Integer.parseInt(c[1]);}catch(Exception e){continue;}
      String uuid=c[3];
      Map<Integer,String> rows=result.get(uuid);
      if(rows==null) continue;
      for(int target:targets) if(tick<=target) {
        String old=rows.get(target);
        if(old==null || Integer.parseInt(old.substring(0,old.indexOf(',')))<tick) rows.put(target,line);
      }
    }
    for(var e:result.entrySet()){
      System.out.println("UUID "+e.getKey());
      for(int t:targets) System.out.println("target="+t+" row="+e.getValue().getOrDefault(t,"NO_ROW"));
    }
  }
}