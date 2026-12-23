# Render sources for the AniBasic images

These files produce the two images in `docs/images/`:

| File | Output |
|---|---|
| `hero.html` | `../hero.png` - 1280x640 banner (README header, GitHub social preview) |
| `showcase.html` | `../showcase.png` - 1600x900 three-screen showcase |
| `discover.html`, `library.html`, `details.html` | 360x760 phone frames embedded by the two pages above |

The pages are a **design render**, not device screenshots: no emulator or device was available
when they were made. They are hand-built from the app's real theme values - Ink & Ember colours,
`AniGradients`, `AniSurfaces` translucency/sheen/border, `AniRadius` shapes, the bundled Poppins
and Roboto fonts (`../../../app/src/main/res/font/`) and the Discover / Library / Details layouts.
The artwork inside the phone frames is abstract CSS gradient art (no third-party images), and the
titles, scores and episode numbers are sample data.

## Re-rendering

Requires Microsoft Edge (or Chromium) and PowerShell. From this folder:

```powershell
.\shot.ps1 -page hero.html -w 1280 -h 640 -out ..\hero.png
.\shot.ps1 -page showcase.html -w 1600 -h 900 -out ..\showcase.png
```

`shot.ps1` opens the page in headless Edge, screenshots it at the given viewport and removes its
temporary browser profile. The font URLs are relative to the repository, so keep the folder in
place.
