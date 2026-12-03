# SecureAPI frontend

React research console for configuring targets, running baseline vs ownership-aware scans, reviewing
findings, running multi-scenario experiments and downloading reports.

## Stack

React 18, JavaScript (JSX), CSS3, Axios, React Router 6, Vite 6. No UI component library — plain CSS
kept intentionally small for a single research composition.

## Develop

```bash
# scanner must be on :8080 (Vite proxies /api)
npm install
npm run dev    # http://localhost:5173
```

## Build

```bash
npm run build  # output in dist/, served by Nginx in production
```

## Pages

| Route | Purpose |
|---|---|
| `/login`, `/register` | Researcher auth |
| `/` | Dashboard |
| `/targets`, `/targets/:id` | Target config, accounts, OpenAPI import, ownership declarations |
| `/scans`, `/scans/new`, `/scans/:id` | History, options, progress, comparison, test cases |
| `/findings`, `/findings/:id` | Findings list and detail / review |
| `/experiments` | Multi-scenario comparative campaigns |
| `/reports` | HTML/JSON preview and download |

Bearer tokens are held in memory (and optionally `sessionStorage` for refresh) and are never written
into report payloads or `console.log` by the API client.
