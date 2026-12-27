package com.falguni.news.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Reads the news.* settings from application.properties. */
@ConfigurationProperties("news")
public record NewsProperties(boolean schedulerEnabled, long refreshMs, List<Feed> feeds) {

    public record Feed(String source, String category, String url) {
    }

    public List<String> categories() {
        return feeds.stream().map(Feed::category).distinct().sorted().toList();
    }
}
