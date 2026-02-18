# SpiceDB + OWASP Presentation (Slidev)

This folder contains a standalone Slidev deck and speaker material for a 30-40 minute talk.

## Contents

- `slides.md`: Main deck (24 core slides + hidden appendix)
- `demo-runbook.md`: Minute-by-minute live demo script (12-15 min)
- `demo-checklist.md`: Preflight and reliability checklist
- `command-cheatsheet.md`: Quick commands for setup/reset/logs
- `owasp-examples.md`: OWASP permission mistakes mapped to this repo
- `fallback-plan.md`: Backup flow if live demo has issues
- `snippets/`: Schema and relationship excerpts used in slides
- `assets/`: Optional screenshots/diagrams

## Run

```bash
npm --prefix presentation install
npm --prefix presentation run dev
```

Open the URL shown by Slidev (typically `http://localhost:3030`).

## Build and Export

```bash
npm --prefix presentation run build
npm --prefix presentation run export
```

Notes:
- PDF export requires Playwright/Chromium dependencies in your environment.
- If export fails, run the talk in presenter mode from `slidev dev`.

## Deck Profile

- Language: English
- Audience: Dev/Sec engineers
- Runtime target: 30-40 minutes
  - 18-20 min concepts
  - 12-15 min live demo
  - ~5 min Q&A
