package com.example.quadstore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class EntityExtractor {
    private EntityExtractor() {
    }

    static List<String> extract(String text, QuadStore... stores) {
        Set<String> candidates = new LinkedHashSet<>();
        for (QuadStore store : stores) {
            for (QuadStore.Quad quad : store.query()) {
                addEntityCandidate(candidates, quad.subject());
                addEntityCandidate(candidates, quad.object());
            }
        }

        String normalizedText = text.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        candidates.stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .filter(candidate -> containsPhrase(normalizedText, candidate.toLowerCase(Locale.ROOT)))
                .forEach(matches::add);
        matches.sort(Comparator
                .comparingInt((String candidate) -> normalizedText.indexOf(candidate.toLowerCase(Locale.ROOT)))
                .thenComparing(Comparator.comparingInt(String::length).reversed()));
        return List.copyOf(matches);
    }

    private static void addEntityCandidate(Set<String> candidates, String term) {
        String normalized = term.strip();
        if (normalized.length() < 2 || normalized.length() > 80
                || normalized.chars().noneMatch(Character::isLetter)
                || !isNameLike(normalized)) {
            return;
        }
        candidates.add(normalized);
    }

    private static boolean isNameLike(String term) {
        for (String word : term.split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            int firstLetter = -1;
            for (int index = 0; index < word.length(); index++) {
                if (Character.isLetter(word.charAt(index))) {
                    firstLetter = index;
                    break;
                }
            }
            if (firstLetter >= 0 && Character.isUpperCase(word.charAt(firstLetter))) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsPhrase(String text, String phrase) {
        int fromIndex = 0;
        while ((fromIndex = text.indexOf(phrase, fromIndex)) >= 0) {
            int endIndex = fromIndex + phrase.length();
            boolean startsAtBoundary = fromIndex == 0 || !Character.isLetterOrDigit(text.charAt(fromIndex - 1));
            boolean endsAtBoundary = endIndex == text.length() || !Character.isLetterOrDigit(text.charAt(endIndex));
            if (startsAtBoundary && endsAtBoundary) {
                return true;
            }
            fromIndex++;
        }
        return false;
    }
}
