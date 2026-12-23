package by.andd3dfx.ai;

import by.andd3dfx.ai.controller.dto.MsgRequest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.docker.compose.skip.in-tests=false")
class MainAppTest {

    @LocalServerPort
    private int port;

    @BeforeEach
    public void setUp() {
        RestAssured.port = port;
    }

    @Test
    void loadContextAndAskQuestion() {
        var response = given()
                .body(new MsgRequest("Write code of bubble sort using Java", null))
                .when()
                .contentType(ContentType.JSON)
                .post("/api/generate")
                .then()
                .assertThat()
                .statusCode(200)
                .extract().asString();

        log.info("Got an answer: {}", response);
        assertThat(response).contains("\"answer\"").isNotBlank();
    }
}
