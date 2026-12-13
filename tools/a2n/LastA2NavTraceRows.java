import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
public final class LastA2NavTraceRows {
    private LastA2NavTraceRows() {}
    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: java LastA2NavTraceRows.java <trace> <uuid...>");
        List<String> lines = Files.readAllLines(Path.of(args[0]).toAbsolutePath().normalize());
        for (int a = 1; a < args.length; a++) {
            String uuid = args[a];
            List<String> rows = new ArrayList<>();
            List<String> events = new ArrayList<>();
            for (String line : lines) if (line.contains(uuid)) {
                if (line.startsWith("EVT ")) { events.add(line); if (events.size()>5) events.remove(0); }
                else if (!line.startsWith("#") && !line.isBlank()) { rows.add(line); if (rows.size()>3) rows.remove(0); }
            }
            System.out.println("UUID " + uuid + " lastRows=" + rows.size() + " lastEvents=" + events.size());
            rows.forEach(System.out::println);
            events.forEach(System.out::println);
        }
    }
}