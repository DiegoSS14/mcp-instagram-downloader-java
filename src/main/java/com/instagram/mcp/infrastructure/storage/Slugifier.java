package com.instagram.mcp.infrastructure.storage;

import java.text.Normalizer;
import java.util.Locale;

public final class Slugifier {

    private Slugifier() {
    }

    public static String slugify(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("value must not be blank");
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("^@+", "")
                .replaceAll("[^a-z0-9._-]+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");
        return normalized.isBlank() ? "instagram-profile" : normalized;
    }
}
