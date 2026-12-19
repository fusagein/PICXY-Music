# PICXY Music

Part of the **PICXY Suite** (`Media`) — a 100% native minimalist Android music player powered by **Kotlin**, **Jetpack Compose**, and **AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)**.

## Features
- **Liquid Glass UI** powered by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) + new PICXY color palette + **Inter** typography (`tnum`) + 100% official **Tabler Icons**
- **AndroidX Media3 `MediaSessionService`**: Full lock-screen media controls, system notification scrubber, Bluetooth headset buttons, and background playback
- Native `MediaStore.Audio` library scanner (Tracks, Albums, Artists, Folders, Favorites, Custom Playlists) with LRU Album Artwork cache
- **Real 5-Band Native Equalizer** (`android.media.audiofx.Equalizer`) + **Bass Boost** + Studio Presets
- **Sleep Timer** (`15m / 30m / 45m / 60m / End of Track`), Live Queue Manager, Shuffle & Repeat (`Off / All / One`)
- Optional **Monochrome Album Art Filter** & Complete Settings Control Center

---

## 🎨 Color Palette

| Role | Hex |
| :--- | :--- |
| Main Background | `#080808` |
| Secondary Background | `#151515` |
| Cards & Panels | `#1B1B1B` |
| Inner Surface | `#202020` |
| Primary White | `#F4F4F0` |
| Secondary White | `#EDEDE8` |
| Soft White | `#E3E3DC` |

## 🏗 Architecture
Media3 (ExoPlayer) playback service + Compose library UI; pure playlist/format logic in `MusicLogic` (unit-tested).

> **Manifest note:** the playback service declares `exported="true"` — this is required by Android for the `MediaSessionService` intent-filter; it exposes only the media session (play/pause/next/previous), never file paths or user data.

## 🔐 Permissions
- `android.permission.READ_MEDIA_AUDIO`
- `android.permission.POST_NOTIFICATIONS`
- `android.permission.FOREGROUND_SERVICE`
- `android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `android.permission.WAKE_LOCK`

All permissions are requested at runtime with an explanation; nothing is uploaded — every operation is local to the device.

## ✅ Testing
- `./gradlew testDebugUnitTest` — playlist and format helpers — pure JVM, no device needed.
- CI on every push: debug + release assemble, `bundleRelease`, non-blocking osv-scanner dependency report, and SHA-256 checksums published with the GitHub release.

## Liquid Glass UI

Premium-audio identity: backdrop-wired liquid toggles and controls over solid player surfaces.

- Shared design system in `ui/theme/` (`PicxyColors`, `PicxyTypography`, `PicxyShapes`, `PicxyDimensions`, `PicxyMotion`) and `ui/glass/PicxyGlass.kt` (`GlassSurface`, `GlassButton` variants, `GlassIconButton`, `GlassToggle`, `GlassChip`, `GlassProgress`, `GlassToolbar`, `GlassTabBar`, `GlassDialog`, `glassSheet`, `GlassScrim`).
- Real backdrop rendering via [Kyant0/AndroidLiquidGlass `backdrop` 1.0.0](https://github.com/Kyant0/AndroidLiquidGlass): one `rememberLayerBackdrop` host per activity, `drawBackdrop { vibrancy + blur + lens }` in every glass component — no fake translucency, no generic blur rectangles.
- Every control keeps a **functional opaque fallback** when no backdrop is present; 48dp touch targets, TalkBack roles, reduced-motion springs.
- Monochrome 9-hex palette, Inter typeface, Tabler Outline icons only (see `STANDARDS.md` in the suite).

## License

Licensed under the [GNU General Public License v3.0](LICENSE) — see [LICENSE](LICENSE) for the full text.
