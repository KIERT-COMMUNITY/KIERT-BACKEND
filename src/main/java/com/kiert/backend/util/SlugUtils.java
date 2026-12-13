package com.kiert.backend.util;

import java.text.Normalizer;

public final class SlugUtils {

    private static final int MAX_LENGTH = 50;
    private static final int MIN_LENGTH = 2;

    private SlugUtils() {}

    public static String normalizarCategoria(String raw) {
        if (raw == null) return null;

        String s = Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");

        s = s.toLowerCase().trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+", "")
                .replaceAll("-+$", "")
                .replaceAll("-{2,}", "-");

        if (s.isEmpty()) return null;

        if (s.length() > MAX_LENGTH) {
            s = s.substring(0, MAX_LENGTH).replaceAll("-+$", "");
        }

        return s;
    }

    public static boolean esValida(String slug) {
        return slug != null
                && slug.length() >= MIN_LENGTH
                && slug.length() <= MAX_LENGTH;
    }

    public static String normalizarYValidar(String raw) {
        String slug = normalizarCategoria(raw);
        return esValida(slug) ? slug : null;
    }
}