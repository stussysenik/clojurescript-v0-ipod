# ClojureScript v0 iPod

An iPod Classic whose screen is a live canvas that evaluated ClojureScript can draw on.

**Reviewed 2026-11-27** · 2026-08-04 → 2026-08-20 · 5 commits

- **What it is** — A Three.js iPod model with an SCI REPL mounted behind its click wheel.
- **Focus** — Let code edit the device itself instead of driving it through a fixed UI.
- **Learning outcome** — Evaluate Lisp in the browser and watch the result paint onto a 3D screen texture.
- **Innovation** — The virtual screen is a 2D canvas used as a Three.js texture, so REPL output lands directly on the hardware model.
- **Build** — 16 days, 5 commits

## Screenshots / evidence

![Album art shipped with the demo](public/hey-hey-fred-again.jpg)
Real cover asset in the repo — no interface capture was recorded.

## Run

```bash
npm install
npx shadow-cljs watch app
npx shadow-cljs release app
```

## Details

- Dev loop at `http://localhost:3000`.
- Board scripts: `./status.sh`, `./tasks/dispatcher.sh`, and `./verify.sh` (`--quick` skips style checks).
