# local DESIGN.md: ClojureScript iPod REPL Design System

## 1. Visual Identity & Theme
- **Theme Name:** Cyber-Retro iPod REPL
- **Vibe:** Sleek, high-fidelity dark mode with neon glows, glassmorphic panels, and digital retro accents. Combining the classic iPod aesthetic with modern developer tools.
- **Core Principle:** Code is primary; the 3D iPod visualizes the execution in real-time.

## 2. Color Palette (Tokens)
We use modern CSS variables with OKLCH values for uniform chroma and lightness:

```css
:root {
  --color-bg: oklch(14% 0.02 240);          /* Very deep slate blue-gray */
  --color-surface: oklch(20% 0.03 240);     /* Card / Panel background */
  --color-surface-el: oklch(26% 0.04 240);  /* Buttons / Sub-components */
  --color-primary: oklch(72% 0.18 190);     /* Glowing Cyan */
  --color-secondary: oklch(55% 0.12 190);   /* Soft Cyan */
  --color-accent: oklch(65% 0.25 330);      /* Cyber Pink/Magenta */
  --color-text-main: oklch(95% 0.01 240);   /* Bright text */
  --color-text-muted: oklch(70% 0.02 240);  /* Muted metadata */
  --color-success: oklch(75% 0.16 140);     /* Neon Green */
  --color-error: oklch(65% 0.2 25);         /* Soft Coral/Red */
  
  --shadow-neon: 0 0 20px oklch(72% 0.18 190 / 25%);
  --shadow-accent: 0 0 20px oklch(65% 0.25 330 / 25%);
  
  --font-sans: 'Inter', system-ui, -apple-system, sans-serif;
  --font-mono: 'JetBrains Mono', 'Fira Code', monospace;
}
```

## 3. Layout and Spacing
- **Sidebar-Main layout:** 
  - **Left Side:** Interactive Code Editor, API Docs, and Live REPL terminal.
  - **Right Side:** High-fidelity interactive 3D iPod canvas with overlay controls and visualizer.
- **Base Grid:** `8px` increments.
- **Border Radius:** `12px` for panels, `6px` for inline inputs, `50%` for circle wheels.
- **Transitions:** `0.2s cubic-bezier(0.4, 0, 0.2, 1)` for all hover and active states.
