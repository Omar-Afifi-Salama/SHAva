# SHAva docs site

The documentation website (React + Vite), themed after the SHAva logo.

## Develop

```bash
npm install
npm run dev        # local dev server
```

## Build

```bash
npm run build      # outputs static files to dist/
```

## Deploy on Vercel

1. Push this repo to GitHub.
2. On [vercel.com](https://vercel.com), click **Add New → Project** and import the repo.
3. Set **Root Directory** to `docs-site` — Vercel auto-detects Vite (`vercel.json` also pins the build command and output directory).
4. Deploy.

Or with the CLI:

```bash
npm i -g vercel
vercel             # from docs-site/, follow the login + prompts
```
