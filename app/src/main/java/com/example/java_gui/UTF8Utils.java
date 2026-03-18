package com.example.java_gui;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class UTF8Utils {

    // Convert UTF-8 string to array of UTF-32 code points
    public static int[] utf8ToUtf32(String utf8) {
        if (utf8 == null || utf8.isEmpty()) {
            return new int[0];
        }

        List<Integer> codePoints = new ArrayList<>();
        byte[] bytes = utf8.getBytes(StandardCharsets.UTF_8);

        int i = 0;
        while (i < bytes.length) {
            int c = bytes[i] & 0xFF;
            int codepoint;

            if (c < 0x80) { // 1-byte sequence
                codepoint = c;
                i += 1;
            }
            else if ((c & 0xE0) == 0xC0) { // 2-byte sequence
                if (i + 1 >= bytes.length) throw new RuntimeException("Invalid UTF-8");
                codepoint = ((c & 0x1F) << 6) | (bytes[i+1] & 0x3F);
                if (codepoint < 0x80) throw new RuntimeException("Overlong sequence");
                i += 2;
            }
            else if ((c & 0xF0) == 0xE0) { // 3-byte sequence
                if (i + 2 >= bytes.length) throw new RuntimeException("Invalid UTF-8");
                codepoint = ((c & 0x0F) << 12) | ((bytes[i+1] & 0x3F) << 6) | (bytes[i+2] & 0x3F);
                if (codepoint < 0x800) throw new RuntimeException("Overlong sequence");
                i += 3;
            }
            else if ((c & 0xF8) == 0xF0) { // 4-byte sequence
                if (i + 3 >= bytes.length) throw new RuntimeException("Invalid UTF-8");
                codepoint = ((c & 0x07) << 18) | ((bytes[i+1] & 0x3F) << 12) |
                        ((bytes[i+2] & 0x3F) << 6) | (bytes[i+3] & 0x3F);
                if (codepoint < 0x10000 || codepoint > 0x10FFFF) throw new RuntimeException("Invalid code point");
                i += 4;
            }
            else {
                throw new RuntimeException("Invalid UTF-8 start byte: " + c);
            }

            codePoints.add(codepoint);
        }

        // Convert List<Integer> to int[]
        int[] result = new int[codePoints.size()];
        for (int j = 0; j < codePoints.size(); j++) {
            result[j] = codePoints.get(j);
        }
        return result;
    }

    // Convenience method to convert string to code points and layout text
    public static void layoutText(Font font, String text, int startX, int startY) {
        int[] codePoints = utf8ToUtf32(text);
        font.layoutText(codePoints, startX, startY);
    }

    // Get text width for a string
    public static int getTextWidth(Font font, String text) {
        int[] codePoints = utf8ToUtf32(text);
        return font.getTextWidth(codePoints);
    }
}
