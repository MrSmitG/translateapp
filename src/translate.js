export const SUPPORTED_LANGUAGES = [
  { code: "en", name: "English" },
  { code: "es", name: "Spanish" },
  { code: "fr", name: "French" },
  { code: "de", name: "German" },
  { code: "it", name: "Italian" },
  { code: "pt", name: "Portuguese" },
  { code: "nl", name: "Dutch" },
  { code: "ja", name: "Japanese" },
];

const SUPPORTED_CODES = new Set(SUPPORTED_LANGUAGES.map((l) => l.code));

// Offline fallback used when the upstream translation API is unreachable.
// Keyed by "source>target" then by lowercased phrase. Keeps the demo and
// tests deterministic without depending on network access.
const FALLBACK = {
  "en>es": {
    hello: "hola",
    "hello world": "hola mundo",
    "good morning": "buenos días",
    "thank you": "gracias",
    goodbye: "adiós",
  },
  "en>fr": {
    hello: "bonjour",
    "hello world": "bonjour le monde",
    "good morning": "bonjour",
    "thank you": "merci",
    goodbye: "au revoir",
  },
  "en>de": {
    hello: "hallo",
    "hello world": "hallo welt",
    "good morning": "guten morgen",
    "thank you": "danke",
    goodbye: "auf wiedersehen",
  },
};

function fallbackTranslate(text, source, target) {
  const table = FALLBACK[`${source}>${target}`];
  if (!table) return null;
  const hit = table[text.trim().toLowerCase()];
  return hit ?? null;
}

export function assertValidRequest({ text, source, target }) {
  if (typeof text !== "string" || text.trim() === "") {
    throw new Error("`text` is required and must be a non-empty string.");
  }
  if (text.length > 5000) {
    throw new Error("`text` must be 5000 characters or fewer.");
  }
  if (!SUPPORTED_CODES.has(source)) {
    throw new Error(`Unsupported source language: ${source}`);
  }
  if (!SUPPORTED_CODES.has(target)) {
    throw new Error(`Unsupported target language: ${target}`);
  }
}

async function callMyMemory(text, source, target, fetchImpl) {
  const url =
    "https://api.mymemory.translated.net/get?q=" +
    encodeURIComponent(text) +
    `&langpair=${encodeURIComponent(source)}|${encodeURIComponent(target)}`;

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 4000);
  try {
    const res = await fetchImpl(url, { signal: controller.signal });
    if (!res.ok) throw new Error(`Upstream responded ${res.status}`);
    const data = await res.json();
    const translated = data?.responseData?.translatedText;
    if (typeof translated !== "string" || translated.trim() === "") {
      throw new Error("Upstream returned an empty translation.");
    }
    return translated;
  } finally {
    clearTimeout(timeout);
  }
}

/**
 * Translate `text` from `source` to `target`.
 * Tries the upstream API first, then falls back to the offline table so the
 * app degrades gracefully when there is no network access.
 */
export async function translateText(
  { text, source, target },
  { fetchImpl = globalThis.fetch } = {}
) {
  assertValidRequest({ text, source, target });

  if (source === target) {
    return { translatedText: text, provider: "identity" };
  }

  try {
    const translatedText = await callMyMemory(text, source, target, fetchImpl);
    return { translatedText, provider: "mymemory" };
  } catch (err) {
    const offline = fallbackTranslate(text, source, target);
    if (offline !== null) {
      return { translatedText: offline, provider: "offline-fallback" };
    }
    const error = new Error(
      "Translation service is unavailable and no offline translation exists for this input."
    );
    error.cause = err;
    error.code = "TRANSLATION_UNAVAILABLE";
    throw error;
  }
}
