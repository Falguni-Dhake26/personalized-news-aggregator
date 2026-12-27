package com.falguni.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.falguni.news.config.TokenVerifier;
import com.falguni.news.model.Article;
import com.falguni.news.repo.ArticleRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Starts the real backend with an empty in-memory database and a pretend Firebase. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:test", "news.scheduler-enabled=false", "gemini.api-key="})
class ApiTest {

    @TestConfiguration
    static class FakeFirebase {
        @Bean
        @Primary
        TokenVerifier fakeVerifier() {
            return token -> {
                if (!token.equals("good-token")) {
                    throw new IllegalArgumentException("bad token");
                }
                return new TokenVerifier.LoginUser("user-1", "asha@example.com");
            };
        }
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    ArticleRepository articles;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> call(String method, String path, String body, String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json").header("Authorization", "Bearer " + token)
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> call(String method, String path, String body) throws Exception {
        return call(method, path, body, "good-token");
    }

    @Test
    void fullUserJourney() throws Exception {
        Article cricket = articles.save(new Article("Cricket final tonight", "Big match", "https://example.com/1", null,
                "Test", "sports", Instant.now()));
        articles.save(new Article("Budget passed", "Money news", "https://example.com/2", null, "Test", "business", Instant.now()));

        assertEquals(401, call("GET", "/api/me", "", "wrong").statusCode());
        assertTrue(call("GET", "/api/me", "").body().contains("asha@example.com"));

        assertEquals(400, call("PUT", "/api/me/interests", "{\"interests\":[\"unknown\"]}").statusCode());
        assertEquals(204, call("PUT", "/api/me/interests", "{\"interests\":[\"sports\"]}").statusCode());
        String feed = call("GET", "/api/news/feed", "").body();
        assertTrue(feed.indexOf("Cricket final") < feed.indexOf("Budget passed"), feed);
        assertTrue(feed.contains("You follow sports"), feed);

        assertTrue(call("GET", "/api/news?q=budget", "").body().contains("Budget passed"));
        assertFalse(call("GET", "/api/news?category=sports", "").body().contains("Budget passed"));

        String action = "/api/news/" + cricket.getId() + "/actions/";
        assertEquals(204, call("PUT", action + "SAVE", "").statusCode());
        assertTrue(call("GET", "/api/news/saved", "").body().contains("Cricket final"));
        assertEquals(204, call("DELETE", action + "SAVE", "").statusCode());
        assertFalse(call("GET", "/api/news/saved", "").body().contains("Cricket final"));
        assertEquals(204, call("PUT", action + "HIDE", "").statusCode());
        assertFalse(call("GET", "/api/news/feed", "").body().contains("Cricket final"));

        assertEquals(503, call("POST", "/api/news/" + cricket.getId() + "/explain", "").statusCode());
    }
}
