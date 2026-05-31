package com.ratingbubble.presentation.overlay.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ratingbubble.R
import com.ratingbubble.domain.model.ImdbReview
import com.ratingbubble.domain.model.RatingData
import com.ratingbubble.presentation.overlay.BubbleUiState
import com.ratingbubble.presentation.theme.AppColors
import com.ratingbubble.presentation.theme.AppTheme

@Composable
fun BubbleButton(
    state: BubbleUiState,
    onBubbleClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulse by pulseAnim.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    AppTheme {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .offset(x = 4.dp, y = (-4).dp)
                    .background(AppColors.NetflixRed, CircleShape)
                    .clickable { onDismiss() }
                    .zIndex(2f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.bubble_dismiss),
                    tint = AppColors.TextPrimary,
                    modifier = Modifier.size(10.dp)
                )
            }

            Box(
                modifier = Modifier
                    .padding(top = 8.dp, end = 8.dp)
                    .size(56.dp)
                    .scale(if (state.isLoading) pulse else 1f)
                    .shadow(8.dp, CircleShape)
                    .background(
                        Brush.radialGradient(listOf(AppColors.Gold, AppColors.GoldDark)),
                        CircleShape
                    )
                    .clickable { onBubbleClick() },
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = AppColors.DarkPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "★",
                            fontSize = 18.sp,
                            color = AppColors.DarkPrimary,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            state.ratingData?.imdbRating ?: "?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AppColors.DarkPrimary
                        )
                    }
                }
            }
        }
    }
}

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
                color = AppColors.Background,
                shadowElevation = 24.dp,
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .background(AppColors.Handle, RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally)
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                state.title,
                                color = AppColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            state.year?.let {
                                Text(it, color = AppColors.TextMuted, fontSize = 13.sp)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Default.Close,
                                stringResource(R.string.panel_close),
                                tint = AppColors.TextMuted
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (state.isLoading) {
                        LoadingState()
                    } else {
                        val data = state.ratingData
                        when {
                            data?.error != null -> ErrorState(data.error)
                            data != null -> ScrollableContent(data)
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ImdbScoreCard(
                rating = data.imdbRating,
                votes = data.imdbVotes,
                onClick = if (data.imdbRating != null) {
                    { showAwards = !showAwards }
                } else {
                    null
                },
                modifier = Modifier.weight(1f)
            )
            RottenTomatoesCard(
                criticsScore = data.rottenTomatoesScore,
                audienceScore = data.rottenTomatoesAudienceScore,
                onClick = if (data.rottenTomatoesScore != null) {
                    { showAwards = !showAwards }
                } else {
                    null
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (showAwards) {
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.awards_label))
            Spacer(Modifier.height(6.dp))
            Text(
                data.awards ?: stringResource(R.string.awards_empty),
                color = AppColors.TextBody,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        data.rottenTomatoesCriticsConsensus?.let { consensus ->
            if (consensus.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.critics_consensus_label))
                Spacer(Modifier.height(6.dp))
                Text(
                    consensus,
                    color = AppColors.TextBody,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontStyle = FontStyle.Italic
                )
            }
        }

        if (data.imdbTopReviews.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionLabel(stringResource(R.string.reviews_label))
            Spacer(Modifier.height(8.dp))
            data.imdbTopReviews.forEachIndexed { index, review ->
                ReviewCard(review)
                if (index < data.imdbTopReviews.size - 1) {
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
        color = AppColors.GoldSurface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.imdb_label),
                color = AppColors.Gold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(6.dp))
            if (rating != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        rating,
                        color = AppColors.Gold,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        stringResource(R.string.rating_out_of_ten),
                        color = AppColors.TextMuted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                votes?.let {
                    Text(it, color = AppColors.TextDim, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            } else {
                Text(
                    stringResource(R.string.rating_not_available),
                    color = AppColors.TextFaint,
                    fontSize = 24.sp
                )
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
        color = AppColors.RottenTomatoesSurface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.rt_label),
                color = AppColors.RottenTomatoes,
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
                            criticsScore,
                            color = AppColors.RottenTomatoes,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                audienceScore?.let { score ->
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🍿 ", fontSize = 12.sp)
                        Text(
                            score,
                            color = AppColors.Popcorn,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text(
                    stringResource(R.string.rating_not_available),
                    color = AppColors.TextFaint,
                    fontSize = 24.sp
                )
            }
        }
    }
}

@Composable
private fun ReviewCard(review: ImdbReview) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AppColors.SurfaceElevated
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    review.title,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                review.rating?.let { rating ->
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AppColors.Gold
                    ) {
                        Text(
                            rating,
                            color = AppColors.DarkPrimary,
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
                    color = AppColors.TextCaption,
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
                    color = AppColors.TextDim,
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic
                )
                review.helpfulCount?.let {
                    Text(it, color = AppColors.TextFaint, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = AppColors.TextMuted,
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
            color = AppColors.Gold,
            modifier = Modifier.size(32.dp),
            strokeWidth = 3.dp
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.loading_ratings), color = AppColors.TextMuted, fontSize = 13.sp)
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
        Text(
            stringResource(R.string.error_ratings_title),
            color = AppColors.TextCaption,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(message, color = AppColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
