import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Prints the final relevant events for one A2 entity. */
public final class TailA2NavTraceEntity {
    private TailA2NavTraceEntity() {}
    public static void main(String[] args) throws Exception {
        if (args.length < 2 || args.length > 3) throw new IllegalArgumentException("Usage: java TailA2NavTraceEntity.java <trace> <uuid> [limit]");
        Path file = Path.of(args[0]).toAbsolutePath().normalize();
        String uuid = args[1];
        int limit = args.length == 3 ? Integer.parseInt(args[2]) : 100;
        List<String> tail = new ArrayList<>();
        int matched = 0;
        for (String line : Files.readAllLines(file)) {
            if (!line.contains(uuid)) continue;
            if (line.startsWith("EVT ") || line.contains("BUILD_FEET") || line.contains("MOVE_COMMAND")
                    || line.contains("GLOBAL_SEARCH") || line.contains("SIEGE_LOCAL_SEARCH")
                    || line.contains("BREAK_") || line.contains("DROP_") || line.contains("STAIR_")) {
                matched++;
                tail.add(line);
                if (tail.size() > limit) tail.remove(0);
            }
        }
        System.out.println("ENTITY_TRACE_TAIL uuid=" + uuid + " matchedEvents=" + matched + " shown=" + tail.size());
        tail.forEach(System.out::println);
    }
}