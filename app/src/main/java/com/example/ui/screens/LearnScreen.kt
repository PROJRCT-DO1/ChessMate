package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.ChessContentCatalog
import com.example.chess.ChessLesson
import com.example.chess.ChessPosition
import com.example.ui.components.BoardTheme
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal700
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal850
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MistGrey
import com.example.ui.viewmodel.LearnSessionState

@Composable
fun LearnScreen(
    learnState: LearnSessionState,
    completedLessonIds: List<String>,
    boardTheme: BoardTheme,
    onSelectLesson: (ChessLesson) -> Unit,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onCompleteLesson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLesson = learnState.activeLesson
    val currentStep = activeLesson.steps[learnState.stepIndex]
    val position = ChessPosition.fromFen(currentStep.fen)
    val isLessonCompleted = activeLesson.id in completedLessonIds
    val isLastStep = learnState.stepIndex == activeLesson.steps.lastIndex

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Charcoal950)
    ) {
        val isWide = maxWidth >= 820.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Interactive Lessons",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryWhite
                )
                Text(
                    text = "Step through guided positions to master openings, tactics, and endgames.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistGrey
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InteractiveChessBoard(
                            position = position,
                            onMoveAttempt = {},
                            boardTheme = boardTheme,
                            interactive = false,
                            hintSquare = currentStep.highlightSquare,
                            modifier = Modifier.widthIn(max = 460.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LessonPlayerCard(
                            lesson = activeLesson,
                            stepIndex = learnState.stepIndex,
                            isCompleted = isLessonCompleted,
                            isLastStep = isLastStep,
                            onPrevious = onPreviousStep,
                            onNext = onNextStep,
                            onComplete = onCompleteLesson
                        )
                    }
                }
            } else {
                LessonPlayerCard(
                    lesson = activeLesson,
                    stepIndex = learnState.stepIndex,
                    isCompleted = isLessonCompleted,
                    isLastStep = isLastStep,
                    onPrevious = onPreviousStep,
                    onNext = onNextStep,
                    onComplete = onCompleteLesson
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    InteractiveChessBoard(
                        position = position,
                        onMoveAttempt = {},
                        boardTheme = boardTheme,
                        interactive = false,
                        hintSquare = currentStep.highlightSquare,
                        modifier = Modifier.widthIn(max = 440.dp)
                    )
                }
            }

            Text(
                text = "Curriculum",
                style = MaterialTheme.typography.titleLarge,
                color = IvoryWhite
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ChessContentCatalog.featuredLessons.forEach { lesson ->
                    val selected = lesson.id == activeLesson.id
                    val completed = lesson.id in completedLessonIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectLesson(lesson) }
                            .testTag("learn_item_${lesson.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) Charcoal800 else Charcoal850
                    ) {
                        Row(
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) EmeraldPrimary else Charcoal700.copy(alpha = 0.5f),
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (completed) EmeraldPrimary.copy(alpha = 0.2f)
                                        else EmeraldDeep.copy(alpha = 0.35f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.School,
                                    contentDescription = null,
                                    tint = EmeraldPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryWhite
                                )
                                Text(
                                    text = "${lesson.category} • ${lesson.difficulty} • ${lesson.durationMinutes} min",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MistGrey
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonPlayerCard(
    lesson: ChessLesson,
    stepIndex: Int,
    isCompleted: Boolean,
    isLastStep: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onComplete: () -> Unit
) {
    val step = lesson.steps[stepIndex]
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Charcoal850
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Charcoal700.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lesson.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldVibrant
                )
                Text(
                    text = "Step ${stepIndex + 1} of ${lesson.steps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberGold
                )
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryWhite
            )

            Text(
                text = step.explanation,
                style = MaterialTheme.typography.bodyLarge,
                color = MistGrey
            )

            if (!step.suggestedMoveSan.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Charcoal800
                ) {
                    Text(
                        text = "Key Move: ${step.suggestedMoveSan}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = stepIndex > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lesson_prev_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Previous")
                }

                if (!isLastStep) {
                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Charcoal950
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lesson_next_button")
                    ) {
                        Text("Next", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = onComplete,
                        enabled = !isCompleted,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Charcoal950
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("lesson_complete_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCompleted) "Completed" else "Mark Complete",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
