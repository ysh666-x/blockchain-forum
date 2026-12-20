package com.example.forum.common;

import java.nio.charset.StandardCharsets;

public final class TextLimits {

    private TextLimits() {
    }

    public static int utf8Length(String text) {
        return text == null ? 0 : text.getBytes(StandardCharsets.UTF_8).length;
    }
}
