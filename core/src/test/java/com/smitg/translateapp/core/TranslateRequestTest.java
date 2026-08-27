package com.smitg.translateapp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class TranslateRequestTest {

    @Test
    public void acceptsSupportedPair() throws Exception {
        TranslateRequest req = TranslateRequest.of("Hello", "en", "es");
        assertEquals("Hello", req.text);
        assertEquals("en", req.source);
        assertEquals("es", req.target);
    }

    @Test
    public void identityWhenSameLanguage() throws Exception {
        assertTrue(TranslateRequest.of("Hello", "en", "en").isIdentity());
    }

    @Test
    public void rejectsBlankText() {
        try {
            TranslateRequest.of("   ", "en", "es");
            fail();
        } catch (TranslateException e) {
            assertTrue(e.getMessage().toLowerCase().contains("text"));
        }
    }

    @Test
    public void normalizesRegionalCodes() throws Exception {
        TranslateRequest req = TranslateRequest.of("你好", "zh-CN", "en-US");
        assertEquals("zh", req.source);
        assertEquals("en", req.target);
    }

    @Test
    public void rejectsUnsupportedLanguage() {
        try {
            TranslateRequest.of("Hello", "xx", "en");
            fail();
        } catch (TranslateException e) {
            assertTrue(e.getMessage().contains("xx"));
        }
    }
}
