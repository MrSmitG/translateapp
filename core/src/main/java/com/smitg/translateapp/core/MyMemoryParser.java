package com.smitg.translateapp.core;

import org.json.JSONObject;

/**
 * Parses the MyMemory translation API JSON body. Isolated from Android so
 * crashes from malformed upstream payloads can be unit-tested.
 */
public final class MyMemoryParser {

    private MyMemoryParser() {}

    public static String translatedText(String json) throws TranslateException {
        if (json == null || json.isBlank()) {
            throw new TranslateException("Empty translation response.");
        }
        try {
            JSONObject root = new JSONObject(json);
            int status = root.optInt("responseStatus", 0);
            JSONObject data = root.optJSONObject("responseData");
            String text = data == null ? null : data.optString("translatedText", "");
            if (status != 200 || text == null || text.isBlank()) {
                String details = root.optString("responseDetails", "Translation failed.");
                throw new TranslateException(details.isBlank() ? "Translation failed." : details);
            }
            return text;
        } catch (TranslateException e) {
            throw e;
        } catch (Exception e) {
            throw new TranslateException("Could not parse translation response.", e);
        }
    }
}
