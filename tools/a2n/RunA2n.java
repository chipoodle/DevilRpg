import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Runs the A2N Gradle campaign with output redirected to its run directory. */
public final class RunA2n {
    public static void main(String[] args) throws Exception {
        if (args.length < 4 || args.length > 5) {
            throw new IllegalArgumentException(
                    "usage: RunA2n <runId> <phaseA> <phaseB> <globalSlice> [javaHome]");
        }
        String runId = args[0];
        int phaseA = Integer.parseInt(args[1]);
        int phaseB = Integer.parseInt(args[2]);
        int globalSlice = Integer.parseInt(args[3]);
        String configuredJavaHome = args.length == 5 ? args[4] : System.getenv("A2N_JAVA_HOME");
        Path javaHome = configuredJavaHome == null || configuredJavaHome.isBlank()
                ? Path.of("/opt/jdk-21") : Path.of(configuredJavaHome);
        Path javaExecutable = javaHome.resolve("bin").resolve("java");
        if (!Files.isExecutable(javaExecutable)) {
            javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java");
        }

        Path root = Path.of("/workspace");
        Path runDir = root.resolve("build/a2n").resolve(runId);
        Path gameDir = runDir.resolve("game");
        Path log = runDir.resolve("gradle-run.log");
        Path jnaTmp = runDir.resolve("jna-tmp");
        Files.createDirectories(gameDir);
        Files.createDirectories(jnaTmp);
        if (!Files.isRegularFile(gameDir.resolve("eula.txt"))
                || !Files.isRegularFile(gameDir.resolve("server.properties"))) {
            throw new IllegalStateException(
                    "PrepareA2nGameDir must create eula.txt and server.properties before RunA2n");
        }

        List<String> command = new ArrayList<>();
        command.add(javaExecutable.toString());
        command.add("-classpath");
        command.add("gradle/wrapper/gradle-wrapper.jar");
        command.add("org.gradle.wrapper.GradleWrapperMain");
        command.add("--no-daemon");
        command.add("--max-workers=1");
        command.add("-Dorg.gradle.jvmargs=-Xmx1G");
        command.add("-Dorg.gradle.parallel=false");
        command.add("--console=plain");
        command.add("runServer");
        // Main classes were compiled and validated in the preceding Java 21 gate; do not repeat the full
        // compile in this isolated runtime launch.
        command.add("-x");
        command.add("compileJava");
        // The AegisDesk workspace is Windows-backed: Gradle's processResources tries chmod(0777)
        // on the source assets directory. The existing resource output was hash-verified 495/495.
        command.add("-x");
        command.add("createMinecraftArtifacts");
        command.add("-x");
        command.add("processResources");
        command.add("-x");
        command.add("processTestResources");
        command.add("-Pa2nGameDirectory=" + root.relativize(gameDir));
        command.add("-Pa2nMode=raid");
        command.add("-Pa2nPhaseA=" + phaseA);
        command.add("-Pa2nPhaseB=" + phaseB);
        command.add("-Pa2nRecoveryTicks=1200");
        command.add("-Pa2nRunId=" + runId);
        command.add("-Pa2nTraceNav=true");
        command.add("-Pa2nTraceGlobalSearch=true");
        command.add("-Pa2nTraceStair=true");
        command.add("-Pa2nTraceStairCandidates=true");
        command.add("-Pa2nTraceCombat=true");
        command.add("-Pa2nDiagnostics=true");
        command.add("-Pa2nPopulationQueryHarness=true");
        command.add("-Pa2nMaintenanceHook=true");
        command.add("-Pa2nGlobalBudget=32000");
        command.add("-Pa2nNavBudget=20000");
        command.add("-Pa2nGlobalSlice=" + globalSlice);

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(root.toFile());
        builder.redirectErrorStream(true);
        builder.redirectOutput(log.toFile());
        builder.environment().put("JDK_JAVA_OPTIONS", "-Djna.tmpdir=" + jnaTmp);
        Process process = builder.start();
        Files.writeString(runDir.resolve("gradle-wrapper.pid"),
                "pid=" + process.pid() + System.lineSeparator()
                        + "startedAt=" + Instant.now() + System.lineSeparator());
        int exit = process.waitFor();
        Files.writeString(runDir.resolve("exit.txt"),
                "exitCode=" + exit + System.lineSeparator()
                        + "completedAt=" + Instant.now() + System.lineSeparator());
        System.out.println("A2N_WRAPPER_EXIT=" + exit);
        System.out.println("A2N_GRADLE_LOG=" + log);
        if (exit != 0) {
            throw new IllegalStateException("Gradle A2N campaign exited with " + exit);
        }
    }
}