package cn.xuetu.knowledge.infrastructure;

import java.util.ArrayList;
import java.util.List;

public final class TextChunker {
    private static final int SIZE = 420;
    private static final int OVERLAP = 65;

    private TextChunker() {}

    public static List<String> split(String text) {
        String clean = text.replace("\r\n", "\n").strip();
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < clean.length()) {
            int end = Math.min(start + SIZE, clean.length());
            if (end < clean.length()) {
                for (int i = end - 1; i >= start + 250; i--) {
                    if ("。！？\n".indexOf(clean.charAt(i)) >= 0) {
                        end = i + 1;
                        break;
                    }
                }
                if (Character.isHighSurrogate(clean.charAt(end - 1))) {
                    end--;
                }
            }
            String piece = clean.substring(start, end).strip();
            if (!piece.isEmpty()) {
                chunks.add(piece);
            }
            if (end == clean.length()) {
                break;
            }
            start = Math.max(start + 1, end - OVERLAP);
            if (Character.isLowSurrogate(clean.charAt(start))) {
                start++;
            }
        }
        return List.copyOf(chunks);
    }
}
