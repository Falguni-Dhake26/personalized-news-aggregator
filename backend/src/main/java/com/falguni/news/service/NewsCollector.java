package com.falguni.news.service;

import com.falguni.news.config.NewsProperties;
import com.falguni.news.core.RssParser;
import com.falguni.news.model.Article;
import com.falguni.news.repo.ArticleRepository;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Downloads every RSS feed on a timer and saves only new articles. */
@Service
public class NewsCollector {

    private static final Logger log = LoggerFactory.getLogger(NewsCollector.class);

    private final NewsProperties properties;
    private final ArticleRepository articles;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public NewsCollector(NewsProperties properties, ArticleRepository articles) {
        this.properties = properties;
        this.articles = articles;
    }

    @Scheduled(initialDelay = 1000, fixedDelayString = "${news.refresh-ms}")
    public void collect() {
        if (!properties.schedulerEnabled()) {
            return;
        }
        int added = 0;
        for (NewsProperties.Feed feed : properties.feeds()) {
            try {
                added += collect(feed);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // One broken feed must not stop the others.
                log.warn("Skipped {} ({}): {}", feed.source(), feed.category(), e.toString());
            }
        }
        log.info("News refresh finished. New articles: {}", added);
    }

    private int collect(NewsProperties.Feed feed) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(feed.url()))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "PersonalizedNewsAggregator/2.0 (student project)")
                .build();
        HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        int added = 0;
        try (InputStream body = response.body()) {
            if (response.statusCode() != 200) {
                throw new IOException("HTTP status " + response.statusCode());
            }
            for (RssParser.Item item : RssParser.parse(body, Instant.now())) {
                if (!articles.existsByLink(item.link())) {
                    articles.save(new Article(item.title(), item.summary(), item.link(), item.imageUrl(),
                            feed.source(), feed.category(), item.publishedAt()));
                    added++;
                }
            }
        }
        return added;
    }
}
