package by.andd3dfx.ai.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OllamaHealthIndicator implements HealthIndicator {

    private final RestClient restClient;

    public OllamaHealthIndicator(RestClient.Builder restClientBuilder,
                                 @Value("${spring.ai.ollama.base-url:http://localhost:11434}") String baseUrl) {
        this.restClient = restClientBuilder.clone()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public Health health() {
        try {
            restClient.get()
                    .uri("/api/version")
                    .retrieve()
                    .toBodilessEntity();
            return Health.up().withDetail("endpoint", "/api/version").build();
        } catch (RuntimeException exception) {
            return Health.down(exception).build();
        }
    }
}
