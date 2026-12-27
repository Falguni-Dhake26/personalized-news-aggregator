package com.falguni.news.core;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Gives every article points and sorts by points.
 *   +5  the user follows this topic
 *   +2  for each word that also appears in articles the user read or saved (maximum +6)
 *   +2  the user often reads this topic
 *   +3  published in the last 6 hours, +1 in the last 24 hours
 *   -2  for each word that appears only in articles the user hid (maximum -6)
 */
public final class Recommender {

    public record Doc(long id, String title, String category, Instant publishedAt) {
    }

    public record Scored(long id, int points, String reason) {
    }

    private Recommender() {
    }

    public static List<Scored> rank(List<Doc> articles, Set<String> interests,
                                    List<Doc> liked, List<Doc> hidden, Instant now) {
        Set<String> likedWords = wordsOf(liked);
        Set<String> hiddenWords = wordsOf(hidden);
        hiddenWords.removeAll(likedWords);
        Map<String, Long> readsPerTopic = liked.stream()
                .collect(Collectors.groupingBy(Doc::category, Collectors.counting()));

        List<Scored> result = new ArrayList<>();
        for (Doc article : articles) {
            Set<String> words = new HashSet<>(TextTools.words(article.title()));
            int likedMatch = Math.min(6, 2 * common(words, likedWords));
            int hiddenMatch = Math.min(6, 2 * common(words, hiddenWords));
            int follows = interests.contains(article.category()) ? 5 : 0;
            int habit = readsPerTopic.getOrDefault(article.category(), 0L) >= 3 ? 2 : 0;
            long hours = Duration.between(article.publishedAt(), now).toHours();
            int fresh = hours < 6 ? 3 : hours < 24 ? 1 : 0;

            String reason = "Latest news";
            if (likedMatch >= 4) {
                reason = "Similar to stories you read";
            } else if (follows > 0) {
                reason = "You follow " + article.category();
            } else if (habit > 0) {
                reason = "You often read " + article.category();
            }
            result.add(new Scored(article.id(), follows + likedMatch + habit + fresh - hiddenMatch, reason));
        }
        // Highest points first. Articles with equal points keep their order (newest first).
        result.sort(Comparator.comparingInt(Scored::points).reversed());
        return result;
    }

    private static Set<String> wordsOf(List<Doc> articles) {
        Set<String> words = new HashSet<>();
        articles.forEach(article -> words.addAll(TextTools.words(article.title())));
        return words;
    }

    private static int common(Set<String> a, Set<String> b) {
        return (int) a.stream().filter(b::contains).count();
    }
}
