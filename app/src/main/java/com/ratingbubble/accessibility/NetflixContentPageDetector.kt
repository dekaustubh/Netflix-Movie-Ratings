package com.ratingbubble.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.ratingbubble.core.config.NetflixDetectionConfig
import com.ratingbubble.domain.accessibility.ContentPageDetector
import com.ratingbubble.domain.model.ContentPage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetflixContentPageDetector @Inject constructor() : ContentPageDetector {

    private data class TitleCandidate(
        val text: String,
        val isHeading: Boolean,
        val area: Int,
        val top: Int
    )

    override fun detect(root: AccessibilityNodeInfo): ContentPage? {
        val hasPlayButton = NetflixDetectionConfig.playButtonLabels.any { label ->
            root.findNodesByText(label).isNotEmpty()
        }
        if (!hasPlayButton) return null

        val hasTitlePageIndicator = NetflixDetectionConfig.titlePageIndicators.any { label ->
            root.findNodesByText(label).isNotEmpty()
        }
        if (!hasTitlePageIndicator) return null

        val title = extractTitle(root) ?: return null
        val year = extractYear(root)
        return ContentPage(title = title, year = year)
    }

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

        val headings = candidates.filter { it.isHeading }
        val pool = headings.ifEmpty { candidates }

        return pool
            .sortedWith(compareByDescending<TitleCandidate> { it.area }.thenBy { it.top })
            .firstOrNull()
            ?.text
    }

    private fun isPlausibleTitle(text: String): Boolean {
        if (text.length < NetflixDetectionConfig.MIN_TITLE_LENGTH ||
            text.length > NetflixDetectionConfig.MAX_TITLE_LENGTH
        ) {
            return false
        }
        if (NetflixDetectionConfig.controlLabels.contains(text.lowercase())) return false
        if (text.matches(Regex("\\d{4}"))) return false
        if (text.matches(Regex("\\d+\\s*m(in)?"))) return false
        if (text.matches(Regex("\\d+h\\s*\\d*m?"))) return false
        if (text.matches(Regex("[A-Z]+-?\\d+"))) return false
        if (text.matches(Regex("\\d+(\\.\\d+)?"))) return false
        if (text.contains("©")) return false
        if (text.matches(Regex("(?i)season\\s*\\d+"))) return false
        if (text.matches(Regex("(?i)\\d+\\s*episodes?"))) return false
        return true
    }

    private fun extractYear(root: AccessibilityNodeInfo): String? {
        val yearRegex = Regex("\\b(19|20)\\d{2}\\b")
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
}
