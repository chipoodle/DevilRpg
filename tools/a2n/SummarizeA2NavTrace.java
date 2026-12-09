import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

/** Bounded console summary for large A2 navigation traces that exceed the AegisDesk text-read limit. */
public final class SummarizeA2NavTrace {
    private SummarizeA2NavTrace() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: java SummarizeA2NavTrace.java <nav-trace.log>");
        }
        Path file = Path.of(args[0]).toAbsolutePath().normalize();
        if (!Files.isRegularFile(file)) throw new IllegalArgumentException("Trace not found: " + file);
        List<String> lines = Files.readAllLines(file);
        String[] tokens = {
                "SIEGE_LOCAL_SEARCH_PENDING", "SIEGE_LOCAL_SEARCH_COMPLETE",
                "GLOBAL_SEARCH_START", "GLOBAL_SEARCH_RESTART", "GLOBAL_SEARCH_COMPLETE",
                "REPLAN_SIGNATURE_DECISION", "BREAK_", "BUILD_", "DROP_"
        };
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String token : tokens) {
            counts.put(token, (int) lines.stream().filter(line -> line.contains(token)).count());
        }
        System.out.println("TRACE_SUMMARY path=" + file + " lines=" + lines.size()
                + " bytes=" + Files.size(file));
        counts.forEach((k, v) -> System.out.println("COUNT " + k + "=" + v));
        System.out.println("FIRST_LINES");
        lines.stream().limit(12).forEach(System.out::println);
        System.out.println("SIEGE_LOCAL_SEARCH_COMPLETE_LINES");
        lines.stream().filter(line -> line.contains("EVT SIEGE_LOCAL_SEARCH_COMPLETE"))
                .forEach(System.out::println);
        System.out.println("LAST_PENDING_LINES");
        lines.stream().filter(line -> line.contains("EVT SIEGE_LOCAL_SEARCH_PENDING"))
                .skip(Math.max(0, counts.get("SIEGE_LOCAL_SEARCH_PENDING") - 12))
                .forEach(System.out::println);
        System.out.println("LAST_RELEVANT_LINES");
        List<String> relevant = lines.stream()
                .filter(line -> line.startsWith("EVT ") && java.util.Arrays.stream(tokens).anyMatch(line::contains))
                .collect(Collectors.toList());
        relevant.stream().skip(Math.max(0, relevant.size() - 80)).forEach(System.out::println);
        System.out.println("LAST_ENTITY_SAMPLES");
        List<String> samples = lines.stream()
                .filter(line -> !line.startsWith("#") && !line.startsWith("EVT ") && !line.isBlank())
                .collect(Collectors.toList());
        samples.stream().skip(Math.max(0, samples.size() - 16)).forEach(System.out::println);
    }
}
