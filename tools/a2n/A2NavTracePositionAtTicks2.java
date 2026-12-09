import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
public final class A2NavTracePositionAtTicks2 {
  private A2NavTracePositionAtTicks2() {}
  private static int raidTick(String line){ return Integer.parseInt(line.split(",",4)[1]); }
  public static void main(String[] args) throws Exception {
    if(args.length<3) throw new IllegalArgumentException("Usage: java A2NavTracePositionAtTicks2.java <trace> <tick1,tick2,...> <uuid...>");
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
      Map<Integer,String> rows=result.get(c[3]);
      if(rows==null) continue;
      for(int target:targets) if(tick<=target) {
        String old=rows.get(target);
        if(old==null || raidTick(old)<tick) rows.put(target,line);
      }
    }
    for(var e:result.entrySet()){
      System.out.println("UUID "+e.getKey());
      for(int t:targets) System.out.println("target="+t+" row="+e.getValue().getOrDefault(t,"NO_ROW"));
    }
  }
}