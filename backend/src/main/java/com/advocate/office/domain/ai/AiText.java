package com.advocate.office.domain.ai;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import com.advocate.office.common.ApiException;

final class AiText {
    // Conservative budget for byte-fallback tokenizers. Message framing is reserved separately.
    static int estimate(String text) { return text.getBytes(StandardCharsets.UTF_8).length; }

    static List<String> chunks(String text, int budget) {
        if (text == null || text.isBlank() || budget < 4) throw ApiException.badRequest("AI input is empty or its limit is invalid.");
        if (text.length() > 16000) throw ApiException.badRequest("Select a shorter source for this operation.");
        List<String> parts = new ArrayList<>();
        int start = 0, offset = 0, used = 0, boundary = 0;
        while (offset < text.length()) {
            int cp = text.codePointAt(offset);
            int size = cp < 128 ? 1 : cp < 2048 ? 2 : cp < 65536 ? 3 : 4;
            if (used + size > budget) {
                int end = boundary > start ? boundary : offset;
                parts.add(text.substring(start, end));
                offset = start = boundary = end;
                used = 0;
                continue;
            }
            used += size;
            offset += Character.charCount(cp);
            if (Character.isWhitespace(cp)) boundary = offset;
        }
        parts.add(text.substring(start));
        return List.copyOf(parts);
    }
}
