package com.ratingbubble

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class NetflixAccessibilityService : AccessibilityService() {

    private val TAG = "NetflixA11yService"

    // Track last detected title to avoid duplicate triggers
    private var lastDetectedTitle: String? = null
    private var lastDetectedYear: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return

        if (event.packageName != "com.netflix.mediaclient") return

        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return

        // Throttle parsing — only on window state changes and significant content changes
        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.contentChangeTypes != AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE) return

        val rootNode = rootInActiveWindow ?: return

        try {
            val detected = detectContentPage(rootNode)
            if (detected != null) {
                val (title, year) = detected
                if (title != lastDetectedTitle || year != lastDetectedYear) {
                    Log.d(TAG, "Detected Netflix content: $title ($year)")
                    lastDetectedTitle = title
                    lastDetectedYear = year
                    triggerBubble(title, year)
                }
            } else {
                // If we navigated away from a content page, dismiss bubble
                if (lastDetectedTitle != null) {
                    lastDetectedTitle = null
                    lastDetectedYear = null
                    dismissBubble()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing accessibility tree", e)
        } finally {
            rootNode.recycle()
        }
    }

    /**
     * Heuristically detect if we're on a Netflix title details page.
     * Returns Pair(title, year?) or null if not on a details page.
     *
     * Netflix's accessibility tree typically has:
     * - A large heading with the title
     * - Year / maturity rating / duration info nearby
     * - Play / My List buttons
     */
    private fun detectContentPage(root: AccessibilityNodeInfo): Pair<String, String?>? {
        // Look for "Play" or "Resume" button which signals a title details page
        val playNodes = root.findNodesByText("Play") +
                root.findNodesByText("Resume") +
                root.findNodesByText("Watch Now")

        if (playNodes.isEmpty()) return null

        // Also check for "My List" or "Episodes" to confirm it's a title page (not home)
        val hasMyList = root.findNodesByText("My List").isNotEmpty() ||
                root.findNodesByText("+ My List").isNotEmpty() ||
                root.findNodesByText("Episodes").isNotEmpty() ||
                root.findNodesByText("More Info").isNotEmpty()

        if (!hasMyList) return null

        // Try to extract the title
        val title = extractTitle(root) ?: return null

        // Try to extract year
        val year = extractYear(root)

        return Pair(title, year)
    }

    // Player chrome / generic UI labels that must never be treated as a title.
    private val controlLabels = setOf(
        "play", "resume", "my list", "+ my list", "episodes", "more info",
        "watch now", "download", "share", "trailers & more", "new & hot",
        "home", "search", "coming soon", "back", "mute", "muted", "unmute",
        "unmuted", "volume", "audio", "subtitles", "rate", "thumbs up",
        "thumbs down", "not for me", "love this", "remind me", "trailer",
        "overview", "details", "more like this", "about", "cast", "next",
        "previous", "skip intro", "skip recap", "fullscreen", "settings",
        "notifications", "downloads", "games"
    )

    private data class TitleCandidate(
        val text: String,
        val isHeading: Boolean,
        val area: Int,
        val top: Int
    )

    private fun extractTitle(root: AccessibilityNodeInfo): String? {
        val candidates = mutableListOf<TitleCandidate>()
        val bounds = Rect()

        fun traverse(node: AccessibilityNodeInfo) {
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrBlank() && isPlausibleTitle(text)) {
                node.getBoundsInScreen(bounds)
                candidates.add(
                    TitleCandidate(
                        text = text,
                        isHeading = node.isHeading,
                        area = bounds.width() * bounds.height(),
                        top = bounds.top
                    )
                )
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { child ->
                    traverse(child)
                    child.recycle()
                }
            }
        }

        traverse(root)
        if (candidates.isEmpty()) return null

        // Prefer explicit headings; among them (or all, as fallback) pick the most
        // visually prominent text: largest on-screen area, breaking ties by topmost.
        val headings = candidates.filter { it.isHeading }
        val pool = headings.ifEmpty { candidates }

        return pool
            .sortedWith(compareByDescending<TitleCandidate> { it.area }.thenBy { it.top })
            .firstOrNull()
            ?.text
    }

    private fun isPlausibleTitle(text: String): Boolean {
        if (text.length < 2 || text.length > 100) return false
        if (controlLabels.contains(text.lowercase())) return false
        if (text.matches(Regex("\\d{4}"))) return false              // bare year
        if (text.matches(Regex("\\d+\\s*m(in)?"))) return false        // duration
        if (text.matches(Regex("\\d+h\\s*\\d*m?"))) return false        // 1h 30m
        if (text.matches(Regex("[A-Z]+-?\\d+"))) return false           // TV-MA, R-13
        if (text.matches(Regex("\\d+(\\.\\d+)?"))) return false         // numeric rating
        if (text.contains("©")) return false
        if (text.matches(Regex("(?i)season\\s*\\d+"))) return false     // "Season 1"
        if (text.matches(Regex("(?i)\\d+\\s*episodes?"))) return false  // "8 Episodes"
        return true
    }

    private fun extractYear(root: AccessibilityNodeInfo): String? {
        val yearRegex = Regex("\\b(19|20)\\d{2}\\b")
        // A metadata line usually pairs the year with a separator, a maturity
        // rating, a season count, or a duration — e.g. "2008 • TV-MA • 5 Seasons".
        val metadataHint = Regex("(?i)(•|\\|·|TV-|\\bR\\b|PG|NC-|\\d+\\s*(seasons?|episodes?|h|m|min))")

        val allYears = mutableListOf<String>()
        var metadataYear: String? = null

        fun traverse(node: AccessibilityNodeInfo) {
            val text = node.text?.toString() ?: ""
            val match = yearRegex.find(text)
            if (match != null) {
                allYears.add(match.value)
                if (metadataYear == null && metadataHint.containsMatchIn(text)) {
                    metadataYear = match.value
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { child ->
                    traverse(child)
                    child.recycle()
                }
            }
        }

        traverse(root)
        return metadataYear ?: allYears.firstOrNull()
    }

    private fun AccessibilityNodeInfo.findNodesByText(text: String): List<AccessibilityNodeInfo> {
        return findAccessibilityNodeInfosByText(text) ?: emptyList()
    }

    private fun triggerBubble(title: String, year: String?) {
        val intent = Intent(this, BubbleOverlayService::class.java).apply {
            action = BubbleOverlayService.ACTION_SHOW_BUBBLE
            putExtra(BubbleOverlayService.EXTRA_TITLE, title)
            putExtra(BubbleOverlayService.EXTRA_YEAR, year)
        }
        startService(intent)
    }

    private fun dismissBubble() {
        val intent = Intent(this, BubbleOverlayService::class.java).apply {
            action = BubbleOverlayService.ACTION_DISMISS_BUBBLE
        }
        startService(intent)
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onServiceConnected() {
        Log.d(TAG, "Accessibility service connected")
        super.onServiceConnected()
    }
}
