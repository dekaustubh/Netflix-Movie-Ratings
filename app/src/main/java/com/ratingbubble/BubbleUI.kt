package com.ratingbubble

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

// ──────────────────────────────────────────────────────────────────────────
//  Floating bubble button (draggable, dismissible)
// ──────────────────────────────────────────────────────────────────────────

@Composable
fun BubbleButton(
    state: BubbleUiState,
    onBubbleClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulse by pulseAnim.animateFloat(
        initialValue = 1f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    AppTheme {
        Box(contentAlignment = Alignment.TopEnd) {
            // Dismiss X button
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .offset(x = 4.dp, y = (-4).dp)
                    .background(Color(0xFFE50914), CircleShape)
                    .clickable { onDismiss() }
                    .zIndex(2f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close, contentDescription = "Dismiss",
                    tint = Color.White, modifier = Modifier.size(10.dp)
                )
            }

            // Main bubble
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, end = 8.dp)
                    .size(56.dp)
                    .scale(if (state.isLoading) pulse else 1f)
                    .shadow(8.dp, CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFF5C518), Color(0xFFE8A800))
                        ),
                        CircleShape
                    )
                    .clickable { onBubbleClick() },
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color(0xFF1A1A1A),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "★", fontSize = 18.sp,
                            color = Color(0xFF1A1A1A), fontWeight = FontWeight.Black
                        )
                        Text(
                            state.ratingData?.imdbRating ?: "?",
                            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1A1A1A)
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────
//  Rating panel (bottom sheet style overlay)
// ──────────────────────────────────────────────────────────────────────────

@Composable
fun RatingPanel(
    state: BubbleUiState,
    onDismiss: () -> Unit
) {
    AppTheme {
        AnimatedVisibility(
            visible = true,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = Color(0xFF111111),
                shadowElevation = 24.dp,
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {

                    // Handle bar
                    Box(
                        modifier = Modifier
                            .width(40.dp).height(4.dp)
                            .background(Color(0xFF444444), RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally)
                    )

                    Spacer(Modifier.height(16.dp))

                    // Title row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                state.title,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            state.year?.let {
                                Text(it, color = Color(0xFF888888), fontSize = 13.sp)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, "Close", tint = Color(0xFF888888))
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (state.isLoading) {
                        LoadingState()
                    } else {
                        val data = state.ratingData
                        if (data?.error != null) {
                            ErrorState(data.error)
                        } else if (data != null) {
                            ScrollableContent(data)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollableContent(data: RatingData) {
    var showAwards by remember(data) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .heightIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Scores row — each card is tappable only when its rating is available,
        // and tapping reveals the Awards field.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ImdbScoreCard(
                rating = data.imdbRating,
                votes = data.imdbVotes,
                onClick = if (data.imdbRating != null) {
                    { showAwards = !showAwards }
                } else null,
                modifier = Modifier.weight(1f)
            )
            RottenTomatoesCard(
                criticsScore = data.rottenTomatoesScore,
                audienceScore = data.rottenTomatoesAudienceScore,
                onClick = if (data.rottenTomatoesScore != null) {
                    { showAwards = !showAwards }
                } else null,
                modifier = Modifier.weight(1f)
            )
        }

        // Awards (toggled by tapping an available score card)
        if (showAwards) {
            Spacer(Modifier.height(16.dp))
            SectionLabel("🏆 Awards")
            Spacer(Modifier.height(6.dp))
            Text(
                data.awards ?: "No awards information available.",
                color = Color(0xFFBBBBBB),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        // RT Critics Consensus
        data.rottenTomatoesCriticsConsensus?.let { consensus ->
            if (consensus.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel("🍅 Critics Consensus")
                Spacer(Modifier.height(6.dp))
                Text(
                    consensus,
                    color = Color(0xFFBBBBBB),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontStyle = FontStyle.Italic
                )
            }
        }

        // IMDB Reviews
        if (data.imdbTopReviews.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionLabel("⭐ Top IMDB Reviews")
            Spacer(Modifier.height(8.dp))
            data.imdbTopReviews.forEachIndexed { i, review ->
                ReviewCard(review)
                if (i < data.imdbTopReviews.size - 1) {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ImdbScoreCard(
    rating: String?,
    votes: String?,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.let { if (onClick != null) it.clickable { onClick() } else it },
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1F1A00)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "IMDb",
                color = Color(0xFFF5C518),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(6.dp))
            if (rating != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        rating, color = Color(0xFFF5C518),
                        fontSize = 30.sp, fontWeight = FontWeight.Black
                    )
                    Text(
                        "/10", color = Color(0xFF888888),
                        fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                votes?.let {
                    Text(it, color = Color(0xFF666666), fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            } else {
                Text("N/A", color = Color(0xFF555555), fontSize = 24.sp)
            }
        }
    }
}

@Composable
private fun RottenTomatoesCard(
    criticsScore: String?,
    audienceScore: String?,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.let { if (onClick != null) it.clickable { onClick() } else it },
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1A0000)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Rotten Tomatoes",
                color = Color(0xFFFA320A),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))

            if (criticsScore != null || audienceScore != null) {
                if (criticsScore != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🍅 ", fontSize = 14.sp)
                        Text(
                            criticsScore, color = Color(0xFFFA320A),
                            fontSize = 22.sp, fontWeight = FontWeight.Black
                        )
                    }
                }
                audienceScore?.let { score ->
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🍿 ", fontSize = 12.sp)
                        Text(
                            score, color = Color(0xFFFFB700),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text("N/A", color = Color(0xFF555555), fontSize = 24.sp)
            }
        }
    }
}

@Composable
private fun ReviewCard(review: ImdbReview) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1C1C1C)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    review.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                review.rating?.let { r ->
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFF5C518)
                    ) {
                        Text(
                            r, color = Color(0xFF1A1A1A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (review.content.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    review.content,
                    color = Color(0xFFAAAAAA),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "— ${review.author}",
                    color = Color(0xFF666666),
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic
                )
                review.helpfulCount?.let {
                    Text(it, color = Color(0xFF555555), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = Color(0xFF888888),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(bottom = 2.dp)
    )
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = Color(0xFFF5C518),
            modifier = Modifier.size(32.dp),
            strokeWidth = 3.dp
        )
        Spacer(Modifier.height(12.dp))
        Text("Fetching ratings…", color = Color(0xFF888888), fontSize = 13.sp)
    }
}

@Composable
private fun ErrorState(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("⚠️", fontSize = 32.sp)
        Spacer(Modifier.height(8.dp))
        Text("Could not load ratings", color = Color(0xFFAAAAAA), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(message, color = Color(0xFF666666), fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

// ──────────────────────────────────────────────────────────────────────────
//  App theme wrapper (needed for overlay windows)
// ──────────────────────────────────────────────────────────────────────────

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFF5C518),
            surface = Color(0xFF111111),
            background = Color(0xFF111111)
        ),
        content = content
    )
}
