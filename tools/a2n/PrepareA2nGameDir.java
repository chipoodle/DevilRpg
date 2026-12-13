import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Creates a fresh disposable A2N server directory for Linux/AegisDesk runs.
 * EULA acceptance must be explicit via --accept-eula.
 */
public final class PrepareA2nGameDir {
    private PrepareA2nGameDir() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !"--accept-eula".equals(args[1])) {
            throw new IllegalArgumentException(
                    "Usage: java PrepareA2nGameDir.java <unique-run-id> --accept-eula");
        }
        String runId = args[0];
        if (!runId.matches("[A-Za-z0-9._-]{1,80}")) {
            throw new IllegalArgumentException("Invalid run id: " + runId);
        }

        Path runRoot = Path.of("build", "a2n", runId).toAbsolutePath().normalize();
        if (Files.exists(runRoot)) {
            throw new IllegalStateException("Run directory already exists; refusing reuse: " + runRoot);
        }
        Path game = runRoot.resolve("game");
        Files.createDirectories(game);
        Files.writeString(game.resolve("eula.txt"), "eula=true\n", StandardCharsets.US_ASCII,
                StandardOpenOption.CREATE_NEW);
        String properties = String.join("\n",
                "level-seed=12345",
                "gamemode=survival",
                "enable-command-block=false",
                "enable-query=false",
                "level-name=a2n",
                "motd=DevilRpg A2 disposable diagnostic",
                "difficulty=normal",
                "max-tick-time=120000",
                "max-players=8",
                "online-mode=false",
                "enable-status=false",
                "allow-flight=true",
                "view-distance=8",
                "simulation-distance=8",
                "server-port=25575",
                "sync-chunk-writes=true",
                "spawn-protection=0",
                "");
        Files.writeString(game.resolve("server.properties"), properties, StandardCharsets.US_ASCII,
                StandardOpenOption.CREATE_NEW);
        Files.writeString(runRoot.resolve("prepare.txt"),
                "runId=" + runId + "\n"
                        + "gameDirectory=" + game + "\n"
                        + "worldDirectory=" + game.resolve("a2n") + "\n"
                        + "eulaAccepted=true (explicit helper argument)\n",
                StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        System.out.println("A2N_GAME_DIR_READY " + game);
        System.out.println("WORLD_WILL_BE_NEW " + game.resolve("a2n"));
    }
}
