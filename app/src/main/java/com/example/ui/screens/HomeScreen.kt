package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.ChessContentCatalog
import com.example.chess.ChessLesson
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.data.UserProfile
import com.example.ui.components.BoardTheme
import com.example.ui.components.ChessMateLogo
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTileCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal700
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal850
import com.example.ui.theme.Charcoal900
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MistGrey
import com.example.ui.theme.SkyAccent

@Composable
fun HomeScreen(
    profile: UserProfile,
    previewPosition: ChessPosition,
    previewLastMove: ChessMove?,
    previewFlipped: Boolean,
    boardTheme: BoardTheme,
    todayDate: String,
    onPreviewMove: (ChessMove) -> Unit,
    onFlipPreview: () -> Unit,
    onResetPreview: () -> Unit,
    onNavigatePlay: () -> Unit,
    onNavigateLearn: (ChessLesson?) -> Unit,
    onNavigateDailyChallenge: () -> Unit,
    onNavigatePuzzles: () -> Unit,
    onNavigateCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val dailyPuzzle = ChessContentCatalog.dailyChallenge
    val isDailySolved = profile.dailyChallengeSolvedDate == todayDate ||
        dailyPuzzle.id in profile.solvedPuzzleIds

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Charcoal950)
    ) {
        val isWide = maxWidth >= 820.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Top Brand Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChessMateLogo(badgeSize = 42.dp, showTagline = true)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Charcoal850
                ) {
                    Row(
                        modifier = Modifier
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Rapid Rating",
                            tint = AmberGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${profile.rating}",
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryWhite
                        )
                    }
                }
            }

            // Hero Welcome + Interactive Chessboard Preview
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        WelcomeHeroCard(
                            displayName = profile.displayName,
                            onPlayClick = onNavigatePlay,
                            onLearnClick = { onNavigateLearn(null) },
                            onPuzzlesClick = onNavigatePuzzles
                        )
                        DailyChallengeCard(
                            title = dailyPuzzle.title,
                            theme = dailyPuzzle.theme,
                            rating = dailyPuzzle.rating,
                            isSolved = isDailySolved,
                            onClick = onNavigateDailyChallenge
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        InteractivePreviewCard(
                            position = previewPosition,
                            lastMove = previewLastMove,
                            flipped = previewFlipped,
                            boardTheme = boardTheme,
                            onMoveAttempt = onPreviewMove,
                            onFlip = onFlipPreview,
                            onReset = onResetPreview,
                            onOpenFullPlay = onNavigatePlay
                        )
                    }
                }
            } else {
                WelcomeHeroCard(
                    displayName = profile.displayName,
                    onPlayClick = onNavigatePlay,
                    onLearnClick = { onNavigateLearn(null) },
                    onPuzzlesClick = onNavigatePuzzles
                )
                InteractivePreviewCard(
                    position = previewPosition,
                    lastMove = previewLastMove,
                    flipped = previewFlipped,
                    boardTheme = boardTheme,
                    onMoveAttempt = onPreviewMove,
                    onFlip = onFlipPreview,
                    onReset = onResetPreview,
                    onOpenFullPlay = onNavigatePlay
                )
                DailyChallengeCard(
                    title = dailyPuzzle.title,
                    theme = dailyPuzzle.theme,
                    rating = dailyPuzzle.rating,
                    isSolved = isDailySolved,
                    onClick = onNavigateDailyChallenge
                )
            }

            // Learning Progress & Statistics
            LearningProgressSection(profile = profile)

            // Featured Lessons
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Featured Lessons",
                    subtitle = "Bite-sized interactive modules to sharpen every phase",
                    trailingAction = {
                        OutlinedButton(
                            onClick = { onNavigateLearn(null) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("View all")
                        }
                    }
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(ChessContentCatalog.featuredLessons, key = { it.id }) { lesson ->
                        val completed = lesson.id in profile.completedLessonIds
                        FeaturedLessonCard(
                            lesson = lesson,
                            completed = completed,
                            onClick = { onNavigateLearn(lesson) }
                        )
                    }
                }
            }

            // AI Coach Introduction
            AiCoachIntroCard(
                onChatWithCoach = onNavigateCoach
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeHeroCard(
    displayName: String,
    onPlayClick: () -> Unit,
    onLearnClick: () -> Unit,
    onPuzzlesClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Charcoal900
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(EmeraldDark.copy(alpha = 0.72f), Charcoal850)
                    )
                )
                .border(1.dp, EmeraldPrimary.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Welcome back, ${displayName.substringBefore(" ")}",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldVibrant
            )
            Text(
                text = "Ready to improve your chess?",
                style = MaterialTheme.typography.headlineLarge,
                color = IvoryWhite
            )
            Text(
                text = "Play smart matches, practise tactics, and train with your personal British AI coach.",
                style = MaterialTheme.typography.bodyMedium,
                color = MistGrey
            )

            // Primary Actions Row
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Charcoal950
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_play_chess_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Play Chess",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryActionChip(
                        title = "Start Learning",
                        icon = Icons.Default.School,
                        onClick = onLearnClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_start_learning_button")
                    )
                    SecondaryActionChip(
                        title = "Solve Puzzles",
                        icon = Icons.Default.Extension,
                        onClick = onPuzzlesClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_solve_puzzles_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryActionChip(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Charcoal800
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, Charcoal700, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = IvoryWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InteractivePreviewCard(
    position: ChessPosition,
    lastMove: ChessMove?,
    flipped: Boolean,
    boardTheme: BoardTheme,
    onMoveAttempt: (ChessMove) -> Unit,
    onFlip: () -> Unit,
    onReset: () -> Unit,
    onOpenFullPlay: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Charcoal850
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Charcoal700.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Interactive Board Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryWhite
                    )
                    Text(
                        text = if (position.activeColor == PieceColor.WHITE) {
                            "White to move • Drag or tap a piece"
                        } else {
                            "Black to move • Drag or tap a piece"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGrey
                    )
                }
                Row {
                    IconButton(
                        onClick = onFlip,
                        modifier = Modifier.testTag("home_flip_board_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Flip preview board",
                            tint = MistGrey
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("home_reset_board_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset preview board",
                            tint = MistGrey
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                InteractiveChessBoard(
                    position = position,
                    onMoveAttempt = onMoveAttempt,
                    boardTheme = boardTheme,
                    flipped = flipped,
                    lastMove = lastMove,
                    modifier = Modifier.widthIn(max = 420.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onOpenFullPlay,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open Full Arena")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyChallengeCard(
    title: String,
    theme: String,
    rating: Int,
    isSolved: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("home_daily_challenge_card"),
        shape = RoundedCornerShape(20.dp),
        color = Charcoal850
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    if (isSolved) EmeraldPrimary.copy(alpha = 0.5f) else AmberGold.copy(alpha = 0.45f),
                    RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSolved) EmeraldPrimary.copy(alpha = 0.18f) else AmberGold.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSolved) Icons.Default.CheckCircle else Icons.Default.Today,
                    contentDescription = "Daily Challenge",
                    tint = if (isSolved) EmeraldPrimary else AmberGold,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSolved) "DAILY CHALLENGE COMPLETED" else "DAILY CHESS CHALLENGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSolved) EmeraldVibrant else AmberGold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryWhite
                )
                Text(
                    text = "$theme • Rated $rating",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistGrey
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open daily challenge",
                tint = IvoryWhite
            )
        }
    }
}

@Composable
private fun LearningProgressSection(profile: UserProfile) {
    val totalLessons = ChessContentCatalog.featuredLessons.size.coerceAtLeast(1)
    val completedCount = profile.completedLessonIds.size
    val progress = (completedCount.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Learning Progress & Stats",
            subtitle = "Synced live to your ChessMate profile"
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = RoundedCornerShape(18.dp),
            color = Charcoal850
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, Charcoal700.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Curriculum Mastery",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryWhite
                    )
                    Text(
                        text = "$completedCount / $totalLessons lessons",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = EmeraldPrimary,
                    trackColor = Charcoal700,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTileCard(
                label = "Rapid",
                value = "${profile.rating}",
                icon = Icons.Default.EmojiEvents,
                accentColor = AmberGold,
                modifier = Modifier.weight(1f)
            )
            StatTileCard(
                label = "Puzzles",
                value = "${profile.puzzlesSolved}",
                icon = Icons.Default.Extension,
                accentColor = EmeraldPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTileCard(
                label = "Games Won",
                value = "${profile.gamesWon}/${profile.gamesPlayed}",
                icon = Icons.Default.PlayArrow,
                accentColor = SkyAccent,
                modifier = Modifier.weight(1f)
            )
            StatTileCard(
                label = "Streak",
                value = "${profile.streakDays}d",
                icon = Icons.Default.LocalFireDepartment,
                accentColor = AmberGold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FeaturedLessonCard(
    lesson: ChessLesson,
    completed: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(248.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("featured_lesson_${lesson.id}"),
        shape = RoundedCornerShape(20.dp),
        color = Charcoal850
    ) {
        Column(
            modifier = Modifier
                .border(
                    1.dp,
                    if (completed) EmeraldPrimary.copy(alpha = 0.55f) else Charcoal700.copy(alpha = 0.6f),
                    RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldDeep.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = lesson.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldVibrant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (completed) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Lesson completed",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleMedium,
                color = IvoryWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = lesson.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MistGrey,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${lesson.difficulty} • ${lesson.durationMinutes} min",
                style = MaterialTheme.typography.labelMedium,
                color = AmberGold
            )
        }
    }
}

@Composable
private fun AiCoachIntroCard(
    onChatWithCoach: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Charcoal900
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Charcoal850, EmeraldDark.copy(alpha = 0.55f))
                    )
                )
                .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ai_coach_avatar),
                contentDescription = "Coach Alistair portrait",
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, EmeraldPrimary, CircleShape),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Meet Coach Alistair",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryWhite
                    )
                }
                Text(
                    text = "\"Splendid to have you here! Ask me for a conceptual nudge or to unpack any tricky position.\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistGrey
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onChatWithCoach,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Charcoal950
                    ),
                    modifier = Modifier.testTag("home_open_coach_button")
                ) {
                    Text(
                        text = "Ask Coach Alistair",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
