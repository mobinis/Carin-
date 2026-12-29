# C — Material & Texture Specification

- **Tactile Matte Paper (Vault / Reflect / Journal):** Subtle luminance grain (`<= 2.5%` opacity static tiled procedural noise or tiny 128x128 WebP tile — NOT full-screen high-res bitmap) to prevent banding without reducing text contrast. `NEW_PROPOSAL`, gated behind `DEV-LOW-01` fallback (`STATIC_PLAIN`).
- **Translucent Atmospheric Glass (Floating Dock, Modal Headers ONLY):** Allowed only on floating chrome where background contrast remains `>= 4.5:1`. On API < 31 or `DEV-LOW-01`, fall back to high-opacity matte tint (`0.94f` alpha + `1dp` luminous top hairline). **Never blur Calendar grids, Timeline blocks, or dense task rows.**
- **Hero Illustration Integration:** Optimize the `4` `drawable-nodpi` JPEGs (`3.74 MB`) to WebP (`TASK-G-007`) with subtle edge scrims matching light/dark surface tokens so overlaid headings keep `>= 4.5:1` contrast.
