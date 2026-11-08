package com.webstore.util;

import java.util.Locale;

public final class Slugs {

    private Slugs() {
    }

    /** Turns a name into a search key, e.g. "Tommy Hilfiger" -> "tommy_hilfiger". */
    public static String of(String value) {
        if (value == null) {
            return null;
        }
        return value.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }
}
