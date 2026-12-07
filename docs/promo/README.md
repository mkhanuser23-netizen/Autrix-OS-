# AUTRIX promo

| File | Format | Use it for |
|---|---|---|
| `autrix-promo.mp4` | 1920×1080, 37 s, with sound | YouTube, LinkedIn, X, website |
| `autrix-promo-vertical.mp4` | 1080×1920, 37 s, with sound | Instagram Reels, TikTok, YouTube Shorts, Stories |

Every screen in the video is rendered by the AUTRIX app's own UI code. Media, weather and vehicle
values are sample or labelled demo data, and the video says so on screen. The soundtrack is
generated (no licensed music). Rebuild after app changes:

```
AUTRIX_AD_SHOTS=1 ./gradlew :app:testDebugUnitTest --tests com.autrix.CockpitScreenshotTest
python3 docs/promo/make_promo.py && python3 docs/promo/make_promo.py --vertical
```

## Ready-to-post text

**Short (X, Threads, Instagram caption)**
> Meet AUTRIX: a cockpit-style launcher for Android car head units. OpenStreetMap maps, music from any
> app, real weather, and read-only OBD-II engine data, in Night Flight and Day Flight themes. Built
> for the road: big touch targets, no video while driving, and it never invents a number.
> Free test build on GitHub. #AndroidAuto #CarTech #HeadUnit #Android #OpenStreetMap

**Longer (LinkedIn, YouTube description)**
> AUTRIX (Automotive Intelligence System) turns an Android head unit into an aviation-style cockpit.
>
> • Live OpenStreetMap preview, with turn-by-turn handed to Google Maps or Waze
> • Speed from your car (OBD-II) or GPS, with a real compass heading
> • Music from any app: track, artwork and controls on the home screen
> • Weather from Open-Meteo, with the update time shown
> • Read-only OBD-II engine data through an ELM327 Bluetooth adapter
> • Night Flight and Day Flight themes; landscape and portrait
>
> Designed for driving: every control is at least 48dp, there is no video while driving, AUTRIX never
> changes anything in your car, and demo data is always labelled as demo.
>
> Free test build: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/tag/latest-test-build

## 37-second storyboard
| Time | On screen | Caption |
|---|---|---|
| 0–3.5 s | AUTRIX wordmark | Automotive Intelligence System |
| 3.5–8.5 s | Home, night | Your car's screen, rebuilt as a cockpit. |
| 8.5–12.5 s | Home, day | Night Flight. Day Flight. |
| 12.5–16.5 s | Media | Your music, from any app. |
| 16.5–20.5 s | Vehicle (demo data) | Live engine data over OBD-II. |
| 20.5–24.5 s | Weather | Real weather, never made up. |
| 24.5–28 s | Landscape + portrait | Landscape or portrait. |
| 28–32 s | Safety list | Designed for driving |
| 32–37 s | End card | Built for the road. Safe by design. |
