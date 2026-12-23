package by.andd3dfx.ai.health;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OllamaHealthIndicatorTest {

    @Test
    void upWhenOllamaResponds() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://localhost:11434/api/version"))
                .andRespond(withSuccess("{\"version\":\"0.40.25\"}", MediaType.APPLICATION_JSON));

        var health = new OllamaHealthIndicator(builder, "http://localhost:11434").health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        server.verify();
    }

    @Test
    void downWhenOllamaIsUnavailable() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://localhost:11434/api/version"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        var health = new OllamaHealthIndicator(builder, "http://localhost:11434").health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        server.verify();
    }
}
