const els = {
  source: document.getElementById("source"),
  target: document.getElementById("target"),
  swap: document.getElementById("swap"),
  input: document.getElementById("input"),
  output: document.getElementById("output"),
  translate: document.getElementById("translate"),
  error: document.getElementById("error"),
  charcount: document.getElementById("charcount"),
  provider: document.getElementById("provider"),
};

async function loadLanguages() {
  const res = await fetch("/api/languages");
  const { languages } = await res.json();
  for (const { code, name } of languages) {
    els.source.add(new Option(name, code));
    els.target.add(new Option(name, code));
  }
  els.source.value = "en";
  els.target.value = "es";
}

function setError(message) {
  els.error.textContent = message || "";
}

async function translate() {
  const text = els.input.value.trim();
  setError("");
  els.provider.textContent = "";
  if (!text) {
    setError("Please enter some text to translate.");
    return;
  }

  els.translate.disabled = true;
  els.translate.textContent = "Translating…";
  try {
    const res = await fetch("/api/translate", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        text,
        source: els.source.value,
        target: els.target.value,
      }),
    });
    const data = await res.json();
    if (!res.ok) {
      throw new Error(data.error || "Translation failed.");
    }
    els.output.textContent = data.translatedText;
    els.provider.textContent = `via ${data.provider}`;
  } catch (err) {
    setError(err.message);
  } finally {
    els.translate.disabled = false;
    els.translate.textContent = "Translate";
  }
}

els.swap.addEventListener("click", () => {
  const s = els.source.value;
  els.source.value = els.target.value;
  els.target.value = s;
  const inputText = els.input.value;
  els.input.value = els.output.textContent;
  els.output.textContent = inputText;
});

els.input.addEventListener("input", () => {
  els.charcount.textContent = `${els.input.value.length} / 5000`;
});

els.translate.addEventListener("click", translate);

els.input.addEventListener("keydown", (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
    translate();
  }
});

loadLanguages().catch(() => setError("Failed to load languages."));
