package dev.neonlyrics.lyrics;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Locale;

public final class LyricWords {
    private LyricWords() {}

    // Split long unspaced Japanese runs only for display and estimated timing.
    // The original line and explicit word timestamps are kept intact.
    public static String[] split(String text) {
        if (text.isBlank()) return new String[0];
        var result = new ArrayList<String>();
        for (String word : text.trim().split("(?U)\\s+")) {
            if (word.length() <= 6 || word.codePoints().noneMatch(LyricWords::japanese)) {
                result.add(word);
                continue;
            }
            var boundaries = BreakIterator.getCharacterInstance(Locale.JAPANESE);
            boundaries.setText(word);
            int start = 0, count = 0;
            for (int end = boundaries.next(); end != BreakIterator.DONE; end = boundaries.next()) {
                if (++count >= 6 && (end == word.length() || "、。！？）」』".indexOf(word.charAt(end)) < 0)) {
                    result.add(word.substring(start,end));
                    start = end;
                    count = 0;
                }
            }
            if (start < word.length()) result.add(word.substring(start));
        }
        return result.toArray(String[]::new);
    }

    private static boolean japanese(int cp) {
        return switch (Character.UnicodeScript.of(cp)) {
            case HIRAGANA, KATAKANA, HAN -> true;
            default -> false;
        };
    }
}
