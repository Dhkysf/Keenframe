---
trigger: glob
globs: "app/**/ui/**, app/**/camera/**, app/**/guide/**, app/**/scan/**"
description: Smoked-glass UI design tokens, sizes, backdrop blur rules, and camera overlay layout.
---

# Smoked-Glass UI Design

- **Tokens (`ui/glass/Glass.kt`):** Accent `#FFC94D` (`GlassAccent`), on-accent `#141414` (`GlassOnAccent`), text white.
- **Text on glass:** white ≥ 92 % alpha. Amber only for fills (with #141414 text), icons, rings, borders, never for text on glass.
- **Glass surface:** `HazeStyle(backgroundColor = Black, tint = #990C0C10, blurRadius = 20.dp, noiseFactor = 0.05f, fallbackTint = #B30C0C10)`, 1 dp white 18 % border, top highlight (white 8 % → 0 over top half).
- **Shapes & sizes:** Circle/capsule for pills and icon buttons (44 dp visual, ≥ 48 dp touch target, including 44 dp thumbnail with 1.5 dp white 60 % border); 24 dp rounded corners for cards (`ScanTipCard`, `ManualPanel`); 32 dp visual height for `GlassChip` (48 dp touch if clickable); 72 dp shutter; 13 sp Medium labels, 12 sp SemiBold chips.
- **Backdrop blur:** One `rememberHazeState()` in `CameraPreviewScreen`; `Modifier.hazeSource` only on `CameraXViewfinder` with `ImplementationMode.EMBEDDED` when "Glass blur" is ON (default mode + fallback tint when OFF).
- **Camera layout:** Top bar (`16.dp` margins, `SpaceBetween`); viewfinder aligned under top bar (`topBarHeight + 8.dp`) for 1:1/3:4 and centered for 9:16; adaptive `ScanTipCard` (below preview when `freeGap >= 104.dp`, else compact above zoom chip); bottom scrim (transparent → black 45 % over 280 dp, outside haze source); bottom controls (`ManualPanel` → 3-column info row → centered `Auto | Manual | ✦ Scan` capsule → 3-column main row); `GlassSnackbar` above bottom controls.
