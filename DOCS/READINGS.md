# Readings: clojurescript-v0-ipod Scholar Ledger

Documentation and reference readings compiled by the Scholar role.

---

## 1. Small Clojure Interpreter (SCI)
- **Source:** [org.babashka/sci](https://clojars.org/org.babashka/sci) (GitHub: [babashka/sci](https://github.com/babashka/sci))
- **Notes:** SCI is a sandboxed, configurable interpreter for Clojure and ClojureScript. It allows runtime execution of Lisp expressions in JS/Node/JVM runtimes by parsing strings into an AST and evaluating it step-by-step.
- **Key usage:** We initialize the context with `sci/init` mapping standard Math operations (`sin`, `cos`, `tan`, `random`) and custom mutable state operations (`set-color!`, `toggle-spin!`, `set-screen-text!`, `set-screen-effect!`, `set-custom-draw!`, `log!`, `get-state`).

## 2. Reagent and React 18 Interop
- **Source:** [Reagent docs](https://reagent-project.github.io/)
- **Notes:** Reagent uses Hiccup-style syntax (vectors represent tags) to compile down to React components. The global state uses `reagent.core/atom` which automatically tracks dependencies. When a derefed value changes (`@app-state`), Reagent schedules a redraw.
- **Warning:** `reagent.dom/dom-node` is deprecated but remains supported in `v1.2.0` for legacy canvas attachments. Direct React refs or `component-did-mount` lifecycle triggers are standard for Three.js mounts.

## 3. Three.js Procedural Extrusion
- **Source:** [Three.js Documentation (ExtrudeGeometry)](https://threejs.org/docs/#api/en/geometries/ExtrudeGeometry)
- **Notes:** Drawing custom shapes using `THREE.Shape` and calling `ExtrudeGeometry` with a depth and bevel allows building rounded corners without loading `.gltf` or `.obj` models, ensuring a standalone bundle of `< 2MB` and instant loading.

## 4. High-Fidelity Reference Video Study (iPod Classic 'Hey Hey' Story)
- **Source:** `/Users/s3nik/Downloads/ipod-3d-crane-boomerang-story-60s-1785799429014.mp4` and `/Users/s3nik/Downloads/hey-hey-fred-again.jpg`.
- **iPod Physical Configuration:**
  - **Body color:** Black (high-gloss, sleek black plastic front plate with metal chrome back).
  - **Click wheel:** Flat dark-grey/charcoal ring with black center button. Markings (MENU, play/pause, forward, backward) are pure white.
- **Screen Interface Layout & UI Aesthetics:**
  - **Background:** Crisp light grey/white (`#ffffff` or `#f2f2f2`).
  - **Top status bar:** Subtle grey bar containing "Now Playing" on the left, blue play icon and green battery outline on the right.
  - **Album Art:** Located on the left side of the screen with a nice glossy reflection fade directly underneath it. Shows `hey-hey-fred-again.jpg` (Fred again.. & LATIN MAFIA cover art).
  - **Track metadata:** Song Title ("Hey Hey" in bold black), scrolling Artist marquee ("Fred again.. & LATIN MAFIA"), Album ("9 months & 50 hours"), 5-star rating (`★★★★★`), and Track position ("1 of 14").
  - **Playback Seek Bar:** Flat bar at the bottom with a solid blue fill (`#0a84ff`) and no rounded knob handle (ends in a vertical blue bar). Black timestamps showing elapsed time (e.g. `0:05`) and remaining time (e.g. `-1:56`).
- **Camera Path Dynamics (Crane Boomerang):**
  - Continuous camera movement orbiting around the iPod.
  - Cycle period is exactly 25 seconds.
  - Front-facing camera at `t = 0s`, `t = 25s`, `t = 50s`. Maximum rotation/tilt (looking slightly down and from the left side) at `t = 12.5s` and `t = 37.5s`.
  - Path can be mathematically modeled with a cosine function: `pos = (1 - cos(t * 2 * PI / 25)) / 2` where `pos` scales the interpolation from front view `(0, 0, 8)` to rotated/tilted view `(-2.0, 1.5, 7.6)`.

## 5. High-Fidelity Reference Codebase Analysis (v0-ipod)
- **Source:** `/Users/s3nik/Desktop/v0-ipod/` and `https://ipod-music.stussysenik.com/`.
- **Anodized Brushed Metal Grain:**
  - Generated procedurally on a `1024x1024` canvas.
  - Draws `600` horizontal random strokes with varying opacity (`rgba(255,255,255, alpha)` where `alpha` is between `0.03` and `0.11`) and random widths (`0.3` to `1.3px`).
  - Max anisotropy (`texture.anisotropy = 16`) is configured on the `CanvasTexture` to prevent aliasing and crawling moiré.
- **Physical Material Shader Signatures (PBR):**
  - **Specular Separation:** The click wheel elements separate by distinct roughness gaps to prevent blending into a void under dark colors:
    - Anodized aluminum face: `metalness: 0.08, roughLight: 0.52, clearcoat: 0.1, clearcoatRoughness: 0.5`
    - Touch ring: `metalness: 0.0, roughLight: 0.44, clearcoat: 0.15, clearcoatRoughness: 0.6`
    - Select button/dish: `metalness: 0.0, roughLight: 0.36, clearcoat: 0.22, clearcoatRoughness: 0.5`
    - Muted glyph printing: `metalness: 0.0, roughLight: 0.8, clearcoat: 0.0, clearcoatRoughness: 1.0`
  - **Dark Boost:** When finish color relative luminance is below `0.35`, the roughness is sharpened (roughness decreases by up to `0.08` at black) and environment map intensity is boosted to prevent "black hole" rendering.
  - **Stainless Steel Back:** Polished stainless steel back shell uses `MeshPhysicalMaterial` with:
    - `color`: `#cfd3d7`
    - `metalness`: `1.0`
    - `roughness`: `0.13` (minimum floor to prevent specular crawl)
    - `clearcoat`: `1.0`
    - `clearcoatRoughness`: `0.18`
    - `envMapIntensity`: `0.85`
    - `reflectivity`: `1.0`
- **Environmental Studio Reflection Strategy:**
  - High-fidelity product shots derive their realism from environment softbox reflections rather than direct spotlight flooding.
  - In vanilla Three.js, this can be achieved by generating a procedural `1024x512` equirectangular canvas texture containing soft gradient rectangles (front fill panel, top horizontal crown highlight, left cool shoulder, right warm shoulder) and setting `scene.environment = envTexture` with `THREE.EquirectangularReflectionMapping`.


