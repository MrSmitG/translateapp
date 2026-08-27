import express from "express";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import {
  SUPPORTED_LANGUAGES,
  translateText,
} from "./src/translate.js";

const __dirname = dirname(fileURLToPath(import.meta.url));
const PORT = process.env.PORT || 3000;
const HOST = process.env.HOST || "0.0.0.0";

const app = express();
app.use(express.json({ limit: "128kb" }));
app.use(express.static(join(__dirname, "public")));

app.get("/api/health", (_req, res) => {
  res.json({ status: "ok" });
});

app.get("/api/languages", (_req, res) => {
  res.json({ languages: SUPPORTED_LANGUAGES });
});

app.post("/api/translate", async (req, res) => {
  const { text, source = "en", target = "es" } = req.body ?? {};
  try {
    const result = await translateText({ text, source, target });
    res.json({ ...result, source, target });
  } catch (err) {
    if (err.code === "TRANSLATION_UNAVAILABLE") {
      return res.status(503).json({ error: err.message });
    }
    res.status(400).json({ error: err.message });
  }
});

// Only start the server when run directly, so tests can import the app logic.
if (process.argv[1] === fileURLToPath(import.meta.url)) {
  app.listen(PORT, HOST, () => {
    console.log(`translateapp listening on http://${HOST}:${PORT}`);
  });
}

export { app };
