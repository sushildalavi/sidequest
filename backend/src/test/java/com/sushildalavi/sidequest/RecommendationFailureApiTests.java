package com.sushildalavi.sidequest;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class RecommendationFailureApiTests {

    private enum Mode {
        TIMEOUT,
        HTTP_ERROR,
        MALFORMED
    }

    private static final HttpServer SERVER;
    private static volatile Mode mode = Mode.TIMEOUT;

    static {
        try {
            SERVER = HttpServer.create(new InetSocketAddress(0), 0);
            SERVER.createContext("/v1/responses", RecommendationFailureApiTests::handle);
            SERVER.setExecutor(Executors.newCachedThreadPool());
            SERVER.start();
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("openai.api-key", () -> "test-key");
        registry.add("openai.base-url", () -> "http://localhost:" + SERVER.getAddress().getPort() + "/v1");
        registry.add("openai.request-timeout-ms", () -> "100");
        registry.add("openai.model", () -> "gpt-4o-mini");
    }

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterAll
    static void tearDown() {
        SERVER.stop(0);
    }

    @Test
    void timeoutFallsBackToLocalRecommendations() throws Exception {
        mode = Mode.TIMEOUT;

        mockMvc.perform(get("/api/v1/recommendations").param("q", "brew").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reason", containsString("Using a local fallback")));
    }

    @Test
    void httpErrorFallsBackToLocalRecommendations() throws Exception {
        mode = Mode.HTTP_ERROR;

        mockMvc.perform(get("/api/v1/recommendations").param("q", "brew").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reason", containsString("Using a local fallback")));
    }

    @Test
    void malformedResponseFallsBackToLocalRecommendations() throws Exception {
        mode = Mode.MALFORMED;

        mockMvc.perform(get("/api/v1/recommendations").param("q", "brew").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reason", containsString("Using a local fallback")));
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try {
            if (mode == Mode.TIMEOUT) {
                sleep(350);
                write(exchange, 200, """
                        {"output_text":"{\"recommendations\":[]}"}
                        """);
                return;
            }

            if (mode == Mode.HTTP_ERROR) {
                write(exchange, 503, "{\"error\":\"service unavailable\"}");
                return;
            }

            write(exchange, 200, "{\"output_text\":\"not-json\"}");
        } finally {
            exchange.close();
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static void write(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }
}
