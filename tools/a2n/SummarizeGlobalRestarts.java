import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public final class SummarizeGlobalRestarts {
    private static final Pattern EVENT = Pattern.compile(
        "uuid=([^ ]+).*oldStart=(.*?) oldGoal=(.*?) newStart=(.*?) newGoal=(.*?) oldExp=(\\d+)");
    private static final class Counts {
        int total, startChanged, goalChanged, bothChanged, sameEndpoints, zeroExpansion, positiveExpansion;
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: java SummarizeGlobalRestarts.java <nav-trace.log>");
        Map<String, Counts> byEntity = new TreeMap<>();
        List<String> examples = new ArrayList<>();
        int malformed = 0;
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            if (!line.startsWith("EVT GLOBAL_SEARCH_RESTART ")) continue;
            Matcher m = EVENT.matcher(line);
            if (!m.find()) { malformed++; continue; }
            String uuid=m.group(1), oldStart=m.group(2), oldGoal=m.group(3), newStart=m.group(4), newGoal=m.group(5);
            int oldExp=Integer.parseInt(m.group(6));
            Counts c=byEntity.computeIfAbsent(uuid,k->new Counts());
            c.total++;
            boolean sc=!oldStart.equals(newStart), gc=!oldGoal.equals(newGoal);
            if(sc)c.startChanged++;
            if(gc)c.goalChanged++;
            if(sc&&gc)c.bothChanged++;
            if(!sc&&!gc)c.sameEndpoints++;
            if(oldExp==0)c.zeroExpansion++; else c.positiveExpansion++;
            if(examples.size()<30) examples.add(line);
        }
        Counts all=new Counts();
        for(Counts c:byEntity.values()){
            all.total+=c.total; all.startChanged+=c.startChanged; all.goalChanged+=c.goalChanged;
            all.bothChanged+=c.bothChanged; all.sameEndpoints+=c.sameEndpoints;
            all.zeroExpansion+=c.zeroExpansion; all.positiveExpansion+=c.positiveExpansion;
        }
        System.out.printf(Locale.ROOT,"TOTAL=%d START_CHANGED=%d GOAL_CHANGED=%d BOTH_CHANGED=%d SAME_ENDPOINTS=%d OLD_EXP_ZERO=%d OLD_EXP_POSITIVE=%d MALFORMED=%d ENTITIES=%d%n",
            all.total,all.startChanged,all.goalChanged,all.bothChanged,all.sameEndpoints,all.zeroExpansion,all.positiveExpansion,malformed,byEntity.size());
        for(var e:byEntity.entrySet()){
            Counts c=e.getValue();
            System.out.printf(Locale.ROOT,"ENTITY=%s total=%d start=%d goal=%d both=%d same=%d exp0=%d expPositive=%d%n",
                e.getKey(),c.total,c.startChanged,c.goalChanged,c.bothChanged,c.sameEndpoints,c.zeroExpansion,c.positiveExpansion);
        }
        System.out.println("FIRST_EXAMPLES");
        examples.forEach(System.out::println);
    }
}