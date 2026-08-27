package com.smitg.translateapp.core;

import java.util.Locale;
import java.util.Set;

public final class TranslateRequest {

    public static final int MAX_CHARS = 5000;

    public static final Set<String> SUPPORTED_CODES = Set.of(
            "en", "es", "fr", "de", "it", "pt", "nl", "ja", "ko", "zh", "hi", "ar"
    );

    public final String text;
    public final String source;
    public final String target;

    private TranslateRequest(String text, String source, String target) {
        this.text = text;
        this.source = source;
        this.target = target;
    }

    public static TranslateRequest of(String text, String source, String target)
            throws TranslateException {
        if (text == null || text.isBlank()) {
            throw new TranslateException("Enter or capture some text to translate.");
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_CHARS) {
            throw new TranslateException("Text must be " + MAX_CHARS + " characters or fewer.");
        }
        String src = normalizeLang(source);
        String dst = normalizeLang(target);
        if (!SUPPORTED_CODES.contains(src)) {
            throw new TranslateException("Unsupported source language: " + source);
        }
        if (!SUPPORTED_CODES.contains(dst)) {
            throw new TranslateException("Unsupported target language: " + target);
        }
        return new TranslateRequest(trimmed, src, dst);
    }

    public boolean isIdentity() {
        return source.equals(target);
    }

    private static String normalizeLang(String code) {
        if (code == null) return "";
        String lower = code.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("zh")) return "zh";
        int dash = lower.indexOf('-');
        return dash > 0 ? lower.substring(0, dash) : lower;
    }
}
