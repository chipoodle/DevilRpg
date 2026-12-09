import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Extracts a bounded event timeline for one entity from an A2 nav trace. */
public final class ExtractA2NavTraceEntity {
    private ExtractA2NavTraceEntity() {}
    public static void main(String[] args) throws Exception {
        if (args.length < 2 || args.length > 3) {
            throw new IllegalArgumentException("Usage: java ExtractA2NavTraceEntity.java <trace> <uuid> [limit]");
        }
        Path file = Path.of(args[0]).toAbsolutePath().normalize();
        String uuid = args[1];
        int limit = args.length == 3 ? Integer.parseInt(args[2]) : 120;
        List<String> lines = Files.readAllLines(file);
        int first = -1, last = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains(uuid)) {
                if (first < 0) first = i;
                last = i;
            }
        }
        System.out.println("ENTITY_TRACE uuid=" + uuid + " lines=" + lines.size()
                + " firstLine=" + first + " lastLine=" + last);
        int emitted = 0;
        for (int i = Math.max(0, first); i <= last && i >= 0; i++) {
            String line = lines.get(i);
            if (!line.contains(uuid)) continue;
            if (line.startsWith("EVT ") || line.contains("BUILD_FEET")
                    || line.contains("MOVE_COMMAND") || line.contains("GLOBAL_SEARCH")
                    || line.contains("SIEGE_LOCAL_SEARCH") || line.contains("BREAK_")
                    || line.contains("DROP_") || line.contains("STAIR_")) {
                System.out.println(line);
                if (++emitted >= limit) {
                    System.out.println("TRUNCATED emitted=" + emitted + " limit=" + limit);
                    break;
                }
            }
        }
    }
}