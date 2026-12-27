package com.falguni.news.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CoreTest {

    private static final Instant NOW = Instant.parse("2026-12-17T08:00:00Z");

    private static Recommender.Doc doc(long id, String title, String category, int hoursOld) {
        return new Recommender.Doc(id, title, category, NOW.minus(Duration.ofHours(hoursOld)));
    }

    private static List<RssParser.Item> parse(String xml) throws IOException {
        return RssParser.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), NOW);
    }

    @Test
    void followedTopicComesFirst() {
        var result = Recommender.rank(List.of(doc(1, "Budget passed", "business", 1), doc(2, "Cricket final", "sports", 1)),
                Set.of("sports"), List.of(), List.of(), NOW);
        assertEquals(2, result.get(0).id());
        assertEquals(8, result.get(0).points());
        assertEquals("You follow sports", result.get(0).reason());
    }

    @Test
    void similarStoryMovesUpAndHiddenWordsMoveDown() {
        var articles = List.of(doc(1, "Festival dance show", "world", 30), doc(2, "Cricket captain injured", "world", 30),
                doc(3, "Space rocket launch", "world", 30));
        var result = Recommender.rank(articles, Set.of(), List.of(doc(8, "Cricket captain wins trophy", "sports", 40)),
                List.of(doc(9, "Festival crowd", "world", 40)), NOW);
        assertEquals(List.of(2L, 3L, 1L), result.stream().map(Recommender.Scored::id).toList());
        assertEquals("Similar to stories you read", result.get(0).reason());
        assertEquals(-2, result.get(2).points());
    }

    @Test
    void trendingNeedsTwoTitles() {
        assertEquals(List.of("cricket"), TextTools.trending(List.of("Cricket final today", "India cricket win", "Rain in Mumbai"), 5));
    }

    @Test
    void readsFeedAndSkipsUnsafeLink() throws IOException {
        var items = parse("""
                <rss xmlns:media="http://search.yahoo.com/mrss/"><channel><title>Feed</title>
                <item><title>Hello &amp; welcome</title><link>https://example.com/1</link>
                <description><![CDATA[<p>First&nbsp;<b>story</b></p>]]></description>
                <pubDate>Thu, 17 Dec 2026 12:30:00 +0530</pubDate>
                <media:thumbnail url="http://example.com/a.jpg"/></item>
                <item><title>Bad</title><link>javascript:alert(1)</link></item>
                <item><title>No date</title><link>https://example.com/2</link></item>
                </channel></rss>""");
        assertEquals(2, items.size());
        assertEquals("Hello & welcome", items.get(0).title());
        assertEquals("First story", items.get(0).summary());
        assertEquals("https://example.com/a.jpg", items.get(0).imageUrl());
        assertEquals(Instant.parse("2026-12-17T07:00:00Z"), items.get(0).publishedAt());
        assertEquals(NOW, items.get(1).publishedAt());
        assertNull(items.get(1).imageUrl());
    }

    @Test
    void blocksXxeAttack() {
        assertThrows(IOException.class, () -> parse("<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><rss>&e;</rss>"));
    }
}
