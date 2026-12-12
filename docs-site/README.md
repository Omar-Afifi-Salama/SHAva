# SHAva docs site

The documentation website (React + Vite + TypeScript), themed after the SHAva logo.

## Develop

```bash
pnpm install
pnpm run dev        # local dev server
```

## Build

```bash
pnpm run build      # type-checks (tsc) and outputs static files to dist/
```

## Deploy on Vercel

1. Push this repo to GitHub.
2. On [vercel.com](https://vercel.com), click **Add New → Project** and import the repo.
3. Set **Root Directory** to `docs-site` — `vercel.json` pins the build command and output directory.
4. Deploy (Vercel auto-detects pnpm).

Or with the CLI:

```bash
npm i -g vercel
vercel              # from docs-site/, follow the login + prompts
```
