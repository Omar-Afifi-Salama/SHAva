// Generates the dotted-grid background used across the deck (matches the docs site).
const sharp = require("sharp");
const fs = require("fs");

const W = 2667, H = 1500; // 13.33 x 7.5 in at 200dpi
const STEP = 29;          // ~22px at 1x on the site

function dotGridSvg(bg, dot) {
  let dots = "";
  for (let y = STEP / 2; y < H; y += STEP) {
    for (let x = STEP / 2; x < W; x += STEP) {
      dots += `<circle cx="${x}" cy="${y}" r="1.4" fill="${dot}"/>`;
    }
  }
  return `<svg width="${W}" height="${H}" xmlns="http://www.w3.org/2000/svg">
    <rect width="${W}" height="${H}" fill="${bg}"/>${dots}</svg>`;
}

(async () => {
  await sharp(Buffer.from(dotGridSvg("#0D1117", "#1C222C")))
    .png()
    .toFile("bg-dark.png");
  await sharp(Buffer.from(dotGridSvg("#FFFFFF", "#E7EBF1")))
    .png()
    .toFile("bg-light.png");
  console.log("backgrounds written");
})();
