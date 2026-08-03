# clojurescript-v0-ipod — Unified Agent Contract (Claude, Gemini & Codex)

An interactive, AST-first Lisp-based iPod Classic simulation and REPL environment built using ClojureScript, React, and Three.js.

## Shared agent entry points

`CLAUDE.md` is the project law — what must be true. `GEMINI.md` is the Artisan-MTS agent mandate — how the agent operates. They are separate files; neither is a symlink. If they disagree, `CLAUDE.md` wins and `GEMINI.md` is the bug.

## Instruments

Four root entry points make the prose rules below machine-checkable:

- **`./tasks/state.json`** — machine state: wave, active change, gate records, next queue, parked items. Every session reads it first and writes to it last.
- **`./status.sh`** — the derived board, read from `state.json`: active wave, change, next task, git status. Run it at session start.
- **`./verify.sh`** — the cumulative binary-truth gate: formatting check, eslint, compilation. `./verify.sh --quick` skips lint and format checks for rapid feedback.
- **`./tasks/dispatcher.sh`** — reads state.json and prints the next actionable unit.

## Session types — never mixed

A session is exactly one of three lanes. Mixing them is how specs acquire implementation bias.

- **Scholar session** — study reference code, tools, papers, and UI research → write entries in `DOCS/READINGS.md`. No spec text. No implementation.
- **Teacher session** — brainstorm → converge → write ONE spec as an OpenSpec change. Zero implementation code. Every non-obvious claim cites a READINGS entry.
- **Student session** — implement exactly one approved spec. If the spec is ambiguous, stop and flag it. Never improvise. Output is code that ticks the tasks and makes `verify.sh` green.

| Role | Output | Gate |
|------|--------|------|
| Scholar | `DOCS/READINGS.md` entries | source cited |
| Teacher | one OpenSpec change (proposal + design + tasks) | spec validated |
| Student | code that ticks the tasks | `verify.sh` green |

## Session start — do this before anything else

1. Identify your session type (Scholar / Teacher / Student). Read `DOCS/FACTORY.md` if this is your first session.
2. Run `./status.sh`, then `./tasks/dispatcher.sh` to confirm next action.
3. Run `./verify.sh --quick` if anything will be edited.

## Canonical product

A 3D simulation of the iPod Classic with a fully functional simulated operating system screen that updates in real-time. It contains:
- An in-browser ClojureScript editor and a live REPL powered by SCI (Small Clojure Interpreter).
- High-fidelity 3D modeling and light-source shaders using Three.js.
- Real-time 2D canvas texture updates mapped to the 3D screen, permitting Lisp-evaluated canvas draw loops.

## Canonical stack — LOCKED

| Concern | Ruling |
|---------|--------|
| Build tool / Compiler | **shadow-cljs** |
| Language | **ClojureScript** |
| React binding | **Reagent (React 18)** |
| 3D library | **Three.js** |
| Interpreter | **org.babashka/sci** |

## Docs layout

| Path | Purpose |
|------|---------|
| `CLAUDE.md` | This file — the law |
| `GEMINI.md` | Artisan-MTS agent mandate — tooling, cognition, operation |
| `DOCS/FACTORY.md` | Operating manual — how the law is executed |
| `DOCS/READINGS.md` | Scholar output — evidence for claims |
| `DOCS/DECISIONS.md` | Decision ledger — who decided what, when |
| `tasks/state.json` | Machine state — wave, change, gates, queue, parked |
| `tasks/dispatcher.sh` | Next action resolver |
| `tasks/session.log` | Append-only session trace |
| `tasks/timeline.sh` | Unified timeline (session.log + git log) |
| `README.md` | User-facing docs |
