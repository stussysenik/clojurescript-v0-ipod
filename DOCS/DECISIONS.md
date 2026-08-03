# Decisions: clojurescript-v0-ipod Ledger

Design decisions tracked in chronological order.

---

## D1: Language and Tooling Selection
- **Status:** APPROVED (2026-08-04)
- **Problem:** Need a robust Lisp/REPL environment running react/three.js.
- **Decision:** Use ClojureScript compiled via `shadow-cljs`. Use `reagent` for React interop, and `org.babashka/sci` for in-browser Clojure code evaluation.
- **Alternative:** Common Lisp compiled to JS (e.g., Parenscript, JSCL). ClojureScript chosen for native, seamless integration with React, npm ecosystem (Three.js), and mature tooling.

## D2: 3D Screen Rendering Pattern
- **Status:** APPROVED (2026-08-04)
- **Problem:** How to let evaluated Lisp scripts draw custom animations dynamically on the 3D iPod screen.
- **Decision:** Draw iPod UI and custom user-provided graphics to an offscreen HTML5 Canvas. Map this canvas as a `THREE.CanvasTexture` onto the iPod's 3D display plane, calling `texture.needsUpdate = true` on every frame tick. Expose the canvas `2d` context directly to the interpreter.

## D3: 3D Model Sourcing
- **Status:** APPROVED (2026-08-04)
- **Problem:** Avoid loading heavy GLTF model files which can fail to resolve in various browser sandbox locations.
- **Decision:** Build a procedural 3D model in Three.js using `THREE.ExtrudeGeometry` of a rounded corner `THREE.Shape` for the body, a metallic standard material for the back chrome cover, and custom 2D-textured ring shapes for the click wheel.
