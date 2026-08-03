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
