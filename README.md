# translateapp

A fast, simple text translation web app. It has a small Express backend that
proxies the free [MyMemory](https://mymemory.translated.net/) translation API,
with an offline fallback for common phrases so it still works without network
access. The frontend is a modern, dependency-free single page.

## Requirements

- Node.js >= 20 (developed against Node 22)

## Getting started

```bash
npm install
npm run dev      # starts with auto-reload on http://localhost:3000
# or
npm start        # production start
```

Then open http://localhost:3000.

## API

- `GET /api/health` → `{ "status": "ok" }`
- `GET /api/languages` → list of supported languages
- `POST /api/translate` with JSON body:

  ```json
  { "text": "Hello world", "source": "en", "target": "es" }
  ```

  responds with:

  ```json
  { "translatedText": "Hola Mundo", "provider": "mymemory", "source": "en", "target": "es" }
  ```

## Tests

```bash
npm test
```

Unit tests cover the translation logic, including the upstream call, the
offline fallback, and request validation (network is mocked).

## Project layout

```
server.js            Express server (static frontend + JSON API)
src/translate.js     Translation logic + supported languages
public/              Frontend (HTML, CSS, JS)
test/                Unit tests (node:test)
.cursor/             Cloud Agent development environment config
```

## Development environment (Cursor Cloud Agents)

`.cursor/environment.json` configures the Cloud Agent environment:

- `install`: `npm install`
- `terminals`: runs `npm run dev` in a `dev-server` terminal
- `ports`: exposes port `3000`
