# Kite Artwork & Visual Identity Notes

**Companion name:** Kite (original tiny sky manta)

## Asset Sources & Process
1. **Illustrated Sky Scenes (`app/src/main/res/drawable-nodpi/kite_scene_*.jpg`, 640×640, ~203 KB total):**
   - Generated using the approved in-session image-generation tool (`gemini-nano-banana-3` via `image-generator` subagent) strictly from an original character brief (no external screenshots, competitor art, or user data).
   - `kite_scene_win.jpg` (`41.0 KB`) served as the single style/character anchor for `kite_scene_morning.jpg` (`41.8 KB`), `kite_scene_evening.jpg` (`33.4 KB`), `kite_scene_grace.jpg` (`42.3 KB`), and `kite_scene_focus.jpg` (`44.9 KB`) to maintain consistent proportions, left-fin notch, icy belly, blush cheeks, eyes, ribbon tail, and gold four-point star.
   - Resized with bicubic interpolation from 1024×1024 to 640×640 JPEG (Q88) in `drawable-nodpi/`; decoded inside `MomentumGlanceWidget.provideGlance` as `RGB_565` (capped strictly under `6 * W * H` bytes) with a baked bottom readability scrim.
2. **Programmatic Layered Compose Vector (`KiteCompanion.kt`):**
   - Original Bézier vector paths drawn live with separate wing-fins, asymmetrical left-fin notch, belly, rosy blush, blinking oval eyes, phase-delayed S-curve tail, glowing gold star, and ambient sparkles. Honors `LocalReduceMotion`.
3. **Adaptive & Monochrome Launcher Icons (`res/drawable/ic_launcher_*.xml`):**
   - Hand-authored Android VectorDrawables matching the same silhouette and palette.
4. **Character-Free Alternative:**
   - Global toggle (`Show Kite companion` off) and per-widget configuration (`Numeric only`).
