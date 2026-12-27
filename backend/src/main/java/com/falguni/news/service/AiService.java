package com.falguni.news.service;

import com.falguni.news.model.Article;
import com.falguni.news.repo.ArticleRepository;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/** Asks the Google GenAI API to explain a news item in simple words. */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/interactions";
    private static final Set<String> LANGUAGES = Set.of("English", "Hindi", "Marathi");

    private final ArticleRepository articles;
    private final JsonMapper json;
    private final String apiKey;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public AiService(ArticleRepository articles, JsonMapper json,
                     @Value("${gemini.api-key}") String apiKey, @Value("${gemini.model}") String model) {
        this.articles = articles;
        this.json = json;
        this.apiKey = apiKey;
        this.model = model;
    }

    public String explain(Long articleId, String language) {
        if (!LANGUAGES.contains(language)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown language");
        }
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI key is not set");
        }
        Article article = articles.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        String prompt = "Explain this news in simple " + language + " in 2 or 3 short sentences. "
                + "Use only the facts given here and add nothing new. Plain text only.\n"
                + "Title: " + article.getTitle() + "\nDescription: " + article.getSummary();
        try {
            // "minimal" thinking gives a fast answer for a short explanation.
            String body = json.writeValueAsString(Map.of("model", model, "input", prompt,
                    "generation_config", Map.of("thinking_level", "minimal")));
            HttpRequest request = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json").header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = sendWithRetry(request);
            if (response.statusCode() != 200) {
                log.warn("AI call failed with status {}: {}", response.statusCode(), response.body());
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI service did not answer");
            }
            return findText(json.readValue(response.body(), Map.class));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI call stopped");
        } catch (IOException e) {
            log.warn("AI call failed: {}", e.toString());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI service did not answer");
        }
    }

    /** If the connection drops, try once more before giving up. */
    private HttpResponse<String> sendWithRetry(HttpRequest request) throws IOException, InterruptedException {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            log.warn("AI call dropped, trying again: {}", e.toString());
            Thread.sleep(1000);
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    
    static String findText(Map<?, ?> response) {
        if (response.get("steps") instanceof List<?> steps) {
            for (int i = steps.size() - 1; i >= 0; i--) {
                if (steps.get(i) instanceof Map<?, ?> step && step.get("content") instanceof List<?> parts) {
                    for (Object part : parts) {
                        if (part instanceof Map<?, ?> map && map.get("text") instanceof String text && !text.isBlank()) {
                            return text.trim();
                        }
                    }
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI service sent no text");
    }
}
