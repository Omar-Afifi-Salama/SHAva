# SHAva presentation and report

- `SHAva_Presentation.pptx`: the 15-minute deck. Dark theme matching the docs
  site (`#0d1117` background, dotted grid, `#f5f467` accent). 14 slides with
  speaker notes for both presenters.
- `SHAva_Technical_Report.docx`: the technical report following the course
  guidelines structure, 20 pages, with UML figures rendered from `docs/UML.md`.
- `assets/`: live screenshots captured from the running demo (login, welcome,
  full feed, feed hero) and `assets/report/`, the rendered UML figures. The
  full-resolution class diagrams are here too if you need to zoom.
- `build/`: the scripts that generate everything. To rebuild:

```bash
npm i pptxgenjs sharp docx playwright
node build/bg.js                 # dotted background images
node build/render_diagrams.js    # UML figures into ../assets/report/
node build/build_deck.js         # the .pptx
node build/build_report.js       # the .docx
```

`render_diagrams.js` needs a running Chrome/Chromium (it launches Playwright
with `channel: "chrome"`) and pulls mermaid from the CDN.

Fill in before submission: student IDs on the report cover, the team
contributions split if you want to adjust it, and the AI-assistance disclosure
line in the references, per the course policy.
