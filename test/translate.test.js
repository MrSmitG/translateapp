import { test } from "node:test";
import assert from "node:assert/strict";
import {
  translateText,
  assertValidRequest,
  SUPPORTED_LANGUAGES,
} from "../src/translate.js";

function mockFetch(translatedText, { ok = true, status = 200 } = {}) {
  return async () => ({
    ok,
    status,
    json: async () => ({ responseData: { translatedText } }),
  });
}

test("returns identity translation when source === target", async () => {
  const result = await translateText({
    text: "hello",
    source: "en",
    target: "en",
  });
  assert.equal(result.translatedText, "hello");
  assert.equal(result.provider, "identity");
});

test("uses upstream translation when available", async () => {
  const result = await translateText(
    { text: "hello world", source: "en", target: "es" },
    { fetchImpl: mockFetch("hola mundo") }
  );
  assert.equal(result.translatedText, "hola mundo");
  assert.equal(result.provider, "mymemory");
});

test("falls back offline when upstream fails", async () => {
  const failing = async () => {
    throw new Error("network down");
  };
  const result = await translateText(
    { text: "Hello", source: "en", target: "fr" },
    { fetchImpl: failing }
  );
  assert.equal(result.translatedText, "bonjour");
  assert.equal(result.provider, "offline-fallback");
});

test("throws when upstream fails and no offline entry exists", async () => {
  const failing = async () => {
    throw new Error("network down");
  };
  await assert.rejects(
    translateText(
      { text: "an untranslatable sentence", source: "en", target: "ja" },
      { fetchImpl: failing }
    ),
    /unavailable/i
  );
});

test("validation rejects empty text and unknown languages", () => {
  assert.throws(() => assertValidRequest({ text: "", source: "en", target: "es" }));
  assert.throws(() =>
    assertValidRequest({ text: "hi", source: "xx", target: "es" })
  );
  assert.doesNotThrow(() =>
    assertValidRequest({ text: "hi", source: "en", target: "es" })
  );
});

test("exposes a non-empty language list", () => {
  assert.ok(SUPPORTED_LANGUAGES.length >= 2);
});
