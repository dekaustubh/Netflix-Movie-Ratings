package com.ratingbubble.core.config

object NetflixDetectionConfig {
    val playButtonLabels = listOf("Play", "Resume", "Watch Now")
    val titlePageIndicators = listOf("My List", "+ My List", "Episodes", "More Info")

    val controlLabels = setOf(
        "play", "resume", "my list", "+ my list", "episodes", "more info",
        "watch now", "download", "share", "trailers & more", "new & hot",
        "home", "search", "coming soon", "back", "mute", "muted", "unmute",
        "unmuted", "volume", "audio", "subtitles", "rate", "thumbs up",
        "thumbs down", "not for me", "love this", "remind me", "trailer",
        "overview", "details", "more like this", "about", "cast", "next",
        "previous", "skip intro", "skip recap", "fullscreen", "settings",
        "notifications", "downloads", "games"
    )

    const val MIN_TITLE_LENGTH = 2
    const val MAX_TITLE_LENGTH = 100
}
