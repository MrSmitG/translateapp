package com.smitg.translateapp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class MyMemoryParserTest {

    @Test
    public void parsesTranslatedText() throws Exception {
        String json = "{\"responseStatus\":200,\"responseData\":{\"translatedText\":\"Hola mundo\"}}";
        assertEquals("Hola mundo", MyMemoryParser.translatedText(json));
    }

    @Test
    public void emptyBodyThrowsRecoverableError() {
        try {
            MyMemoryParser.translatedText("  ");
            fail("expected TranslateException");
        } catch (TranslateException e) {
            assertTrue(e.getMessage().contains("Empty"));
        }
    }

    @Test
    public void malformedJsonThrowsRecoverableError() {
        try {
            MyMemoryParser.translatedText("not-json");
            fail("expected TranslateException");
        } catch (TranslateException e) {
            assertTrue(e.getMessage().toLowerCase().contains("parse"));
        }
    }

    @Test
    public void missingTranslationThrowsRecoverableError() {
        try {
            MyMemoryParser.translatedText("{\"responseStatus\":403,\"responseDetails\":\"quota\"}");
            fail("expected TranslateException");
        } catch (TranslateException e) {
            assertEquals("quota", e.getMessage());
        }
    }
}
