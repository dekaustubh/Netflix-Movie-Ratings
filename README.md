# Netflix Rating Bubble 🎬⭐

A floating overlay app that shows IMDB & Rotten Tomatoes ratings when you browse Netflix title pages.

## How It Works

1. **Accessibility Service** monitors the Netflix app's UI tree for title detail pages
2. When detected, **BubbleOverlayService** draws a small ★ bubble using `SYSTEM_ALERT_WINDOW`
3. Tap the bubble → ratings panel slides up with:
   - IMDB score + vote count
   - Rotten Tomatoes critics & audience score
   - Critics consensus blurb
   - Top 3 most-helpful IMDB reviews
4. Tap ✕ to dismiss

## Build Requirements

- Android Studio Hedgehog or newer
- Android SDK 34
- Min SDK 26 (Android 8)
- Kotlin 1.9.22

## First-Time Setup

Open the app and grant two permissions:

### 1. Draw Over Other Apps
Settings → Apps → Rating Bubble → Display over other apps → Enable

### 2. Accessibility Service
Settings → Accessibility → Rating Bubble → Enable

The app's setup screen guides you through both with direct deep-links.

## Architecture

```
MainActivity           - Permission setup UI (Compose)
NetflixAccessibilityService
   └── Monitors com.netflix.mediaclient
   └── Detects title pages via heuristics (Play + My List buttons present)
   └── Extracts title + year from accessibility node tree
   └── Triggers BubbleOverlayService

BubbleOverlayService  - WindowManager overlay (Foreground Service)
   ├── BubbleButton   - Draggable ★ floating button
   └── RatingPanel    - Bottom-sheet rating card (Compose)

RatingFetcher          - Coroutine-based scraper
   ├── IMDB search → title page → rating + reviews
   └── Rotten Tomatoes search/direct URL → scores + consensus
```

## Files

| File | Purpose |
|------|---------|
| `AndroidManifest.xml` | Permissions + service declarations |
| `accessibility_service_config.xml` | Watches `com.netflix.mediaclient` |
| `NetflixAccessibilityService.kt` | Screen reader, title detection |
| `BubbleOverlayService.kt` | Window manager overlay, Compose lifecycle bridge |
| `BubbleUI.kt` | Compose UI for bubble + panel |
| `RatingFetcher.kt` | IMDB & RT scraping with OkHttp + Jsoup |
| `RatingModels.kt` | Data classes |
| `MainActivity.kt` | Onboarding / permission setup |

## Notes on Detection

Netflix's accessibility tree is structured, but the exact node IDs change with app versions. The service uses **heuristics**:
- Presence of a "Play" or "Resume" button
- Presence of "My List", "Episodes", or "More Info" button
- First non-label, non-year text node = title candidate

If your Netflix version has a different layout, you may need to adjust node selectors in `NetflixAccessibilityService.kt`.

## Limitations

- Netflix may update their app and break accessibility node detection
- IMDB/RT scraping may break if those sites change their HTML structure
- Games on Netflix are excluded (they don't have "Episodes" / "My List" in the same way)
- Some titles may not be found if the title text differs from IMDB/RT naming

## Privacy

All rating lookups are web searches against public pages (imdb.com, rottentomatoes.com). No data is stored or sent anywhere else.
