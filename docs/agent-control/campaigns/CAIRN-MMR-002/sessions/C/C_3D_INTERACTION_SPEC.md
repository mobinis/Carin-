# C — 3D / 2.5D Dimensional Interaction Specification

- **Current repo state:** `0` OpenGL / Filament / Sceneform / WebGL dependencies (`OPT-021`). Do **NOT** add a heavy 3D engine solely for decoration.
- **Approved lightweight 2.5D candidates (Compose `graphicsLayer` + `Canvas` only, zero extra SDK):**
  1. **Breathing Stone / Focus Cairn (`You` & `Home`):** Subtle stacked-stone parallax tilt + soft depth shadow (`cameraDistance`, specular edge) reacting gently to tap/drag — flat static stone alternative for `reducedMotion` / TalkBack.
  2. **Focused Vault Knowledge Map (`Vault`):** Layered z-depth between focal node, 1-hop neighbors, and dimmed outer ring during pan/zoom — mandatory accessible **List / Search alternative**.
- **Gesture arbitration:** Vertical list scroll & predictive Back always take priority over decorative parallax.
