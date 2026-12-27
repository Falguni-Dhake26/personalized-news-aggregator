package com.falguni.news.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Splits text into useful words and finds trending words. */
public final class TextTools {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList((
            "about above after again against all also among and any are around back because been before being below between both but can "
            + "could day days did does doing down during each even every first for former from further get gets had has have having her here "
            + "hers him his how into its just last latest like live made make many may might more most much must near new news next not now "
            + "off old one only other our out over own people per report reports said same say says set she should since some such take than "
            + "that the their them then there these they this those three through time today told too two under until very want was watch way "
            + "week were what when where which while who whom why will with without would year years you your amid being top key big four five"
            ).split(" +")));

    private TextTools() {
    }

    public static List<String> words(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) {
            return result;
        }
        for (String word : text.toLowerCase(Locale.ENGLISH).replaceAll("['’]s\\b", "").split("[^\\p{L}\\p{Nd}]+")) {
            if (word.length() > 2 && !STOP_WORDS.contains(word) && !word.chars().allMatch(Character::isDigit)) {
                result.add(word);
            }
        }
        return result;
    }

    /** Words used in the largest number of different titles. A word must be in at least 2 titles. */
    public static List<String> trending(List<String> titles, int limit) {
        Map<String, Integer> counts = new HashMap<>();
        for (String title : titles) {
            for (String word : new HashSet<>(words(title))) {
                if (word.length() > 3) {
                    counts.merge(word, 1, Integer::sum);
                }
            }
        }
        return counts.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }
}
