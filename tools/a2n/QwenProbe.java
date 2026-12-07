import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class QwenProbe {
    public static void main(String[] args) throws Exception {
        URI uri = URI.create("http://host.docker.internal:55392/v1/models");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("HTTP_STATUS=" + response.statusCode());
            System.out.println("BODY_BEGIN");
            System.out.println(response.body());
            System.out.println("BODY_END");
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                System.exit(2);
            }
        } catch (Exception e) {
            System.out.println("QWEN_CONNECTION_FAILED=" + e.getClass().getName() + ": " + e.getMessage());
            System.exit(3);
        }
    }
}
