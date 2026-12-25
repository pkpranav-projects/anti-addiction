# Kite Artwork & Visual Identity Notes

**Companion name:** Kite (original tiny sky manta)  
**Authorship:** Original programmatic Bézier vector paths authored in-project specifically for Momentum (no external images, third-party character assets, or AI-generated sheets).

## Construction Rules
- Broad rounded cobalt wing-fins (`#2457C5`) with soft highlight (`#5384E8`) and darker tail shade (`#1B4196`).
- Small **asymmetrical notch on the left fin** for instant silhouette recognition at 36 dp.
- Pale icy-blue crescent belly (`#DCE8FF`).
- Two dark oval eyes (`#152942`) with subtle gleam; curved resting/proud variations per pose.
- S-curve ribbon tail tipped by one warm-gold four-point star (`#FFBD55`).
- Separate drawable layers: shadow, cloud/constellation, tail, tail star, left fin, right fin, body, belly, eyes, smile.

## Asset Locations
- Compose layered artwork & motion: `app/src/main/kotlin/dev/momentum/daily/core/design/artwork/KiteCompanion.kt`
- Widget bitmap renderer (Android 17 `6 * W * H` memory-cap compliant): `app/src/main/kotlin/dev/momentum/daily/core/design/artwork/KiteBitmapRenderer.kt`
- Adaptive launcher icons & monochrome icon: `app/src/main/res/drawable/ic_launcher_*.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`
- Notification status-bar icon: `app/src/main/res/drawable/ic_notif_kite.xml`
- Character-free alternative: Supported globally via Settings (`Show Kite companion` off) and per widget instance (`Numeric only`).
