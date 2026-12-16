package consumer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import dev.joaoqueiroz.coolify4j.CoolifyClient;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;

/**
 * Explicit local-lab read check; never invoked by ordinary consumer verification.
 */
public final class LocalCoolifySmoke {
    private LocalCoolifySmoke() {
    }

    /**
     * Reads local projects, servers and inventory using process-scoped TLS trust.
     * Refuses every base URL except the lab's fixed HTTPS loopback endpoint.
     *
     * @param arguments unused
     * @throws Exception if local configuration or an authorized read fails
     */
    public static void main(String[] arguments) throws Exception {
        String configuration = System.getenv("COOLIFY4J_LOCAL_ENV");
        if (configuration == null || configuration.isBlank()) {
            throw new IllegalArgumentException("Explicit local-lab configuration is required.");
        }
        Properties settings = new Properties();
        try (var reader = Files.newBufferedReader(Path.of(configuration), StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        String baseUrl = settings.getProperty("COOLIFY_URL");
        if (!"https://localhost:18443".equals(baseUrl)) {
            throw new IllegalArgumentException("Only the fixed local-lab HTTPS URL is allowed.");
        }
        CoolifyClient client = CoolifyClient.builder()
                .baseUrl(baseUrl)
                .apiToken(settings.getProperty("COOLIFY_API_TOKEN"))
                .build();
        try {
            int projects = client.projects().list().size();
            int servers = client.servers().list().size();
            int resources = client.resources().list().size();
            System.out.println("Local HTTPS SDK reads passed: projects=" + projects
                    + ", servers=" + servers + ", resources=" + resources + ".");
        } catch (CoolifyApiException exception) {
            // Remote diagnostics can contain secrets; report only the status here.
            throw new IllegalStateException("Local SDK read returned HTTP " + exception.statusCode() + ".");
        }
    }
}
