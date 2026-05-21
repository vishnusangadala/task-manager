package com.eulerity.taskmanager.ai;

import java.util.Optional;

public final class JsonObjectExtractor {

    private JsonObjectExtractor() {
    }

    public static Optional<String> extractFirstObject(String text) {

        if (text == null || text.isBlank()) {
            return Optional.empty();
        }

        int start = -1;
        int depth = 0;

        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < text.length(); i++) {

            char current = text.charAt(i);

            if (escaped) {
                escaped = false;
                continue;
            }

            if (current == '\\') {
                escaped = true;
                continue;
            }

            if (current == '"') {
                inString = !inString;
                continue;
            }

            if (inString) {
                continue;
            }

            if (current == '{') {

                if (depth == 0) {
                    start = i;
                }

                depth++;
            }
            else if (current == '}') {

                depth--;

                if (depth == 0 && start != -1) {
                    return Optional.of(
                            text.substring(start, i + 1)
                    );
                }

                if (depth < 0) {
                    return Optional.empty();
                }
            }
        }

        return Optional.empty();
    }
}