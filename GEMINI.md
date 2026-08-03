# GEMINI.md: The Artisan-MTS Mandate (ClojureScript v0-iPod)

## 0. The Operating Default: Agent Skills
- Adhere strictly to the `DESIGN.md` tokens and aesthetics contract.
- Adhere to the `addyosmani/agent-skills` ecosystem as our primary methodological framework.

## 1. The Core Axiom: Code is a Sacred Liability
- **The Atomic Batching Target (<100 LOC):** Treat <100 LOC as the target for an atomic batch. Do not compress logic to save lines; write elegant, readable code (KISS), but keep the overall diff minimal.
- **Karpathy Surgical Strike:** Touch only what is necessary. No "drive-by" refactoring. Match existing ClojureScript style with obsessive precision.
- **Thinking > Acting:** Research thoroughly. Use grep to verify state and file locations.

## 2. Universal Paradigms (DOP, FRP, Immutability)
- **Data-Oriented Programming (DOP):** Separate code from data. Represent data with generic, immutable Clojure maps and vectors. Do not hide state inside opaque object instances.
- **Functional Reactive & Immutable:** Global state must live in a single Reagent atom (`app-state`). UI is a pure function of state (`UI = f(state)`). Never mutate objects in place; always update using standard Clojure update/assoc operations.
- **UI/Logic Segregation:** UI Reagent components are purely presentational ("dumb"). They dispatch intents (eval-code, toggle-spin, swap-tab) and render data. All business logic, canvas paint loops, and SCI executions live in isolated, testable helper functions.

## 3. Web Dev Standard: The "Strict-Linter" Pipeline
- Run `./verify.sh` before finishing any task to ensure prettier check, eslint linting, and shadow-cljs compile check pass cleanly.
- Ensure that `eslint`, `prettier`, and `shadow-cljs` configurations are respected.

## 4. Dual-Log System
- Maintain:
  - **SESSION.md:** Narrative thought-trace of the current session.
  - **SESSION.json:** Machine-readable JSON log tracking intents, tools, rationales, and results.
  - Both live under the artifact directory: `/Users/s3nik/.gemini/antigravity-cli/brain/d8d18e08-a809-4466-80d4-1e9020c77805/`
