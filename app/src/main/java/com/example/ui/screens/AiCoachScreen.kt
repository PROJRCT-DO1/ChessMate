package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.ChessPosition
import com.example.data.BritishVoiceSpeaker
import com.example.data.CoachMessage
import com.example.ui.components.BoardTheme
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal700
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal850
import com.example.ui.theme.Charcoal900
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MistGrey
import com.example.ui.viewmodel.CoachStreamState
import com.example.ui.viewmodel.UiState

@Composable
fun AiCoachScreen(
    messagesState: UiState<List<CoachMessage>>,
    streamState: CoachStreamState,
    activeBoardPosition: ChessPosition,
    activeMoveHistory: List<String>,
    boardTheme: BoardTheme,
    competitiveFairPlay: Boolean,
    voiceEnabled: Boolean,
    onToggleCompetitiveFairPlay: (Boolean) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onSendQuestion: (String, onSpeakReply: ((String) -> Unit)?) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val speaker = remember(context) { BritishVoiceSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }

    var inputText by remember { mutableStateOf("") }
    var showBoardContext by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size, streamState) {
        val total = messages.size + if (streamState is CoachStreamState.Streaming) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    val speakCallback: ((String) -> Unit)? = if (voiceEnabled) {
        { reply -> speaker.speak(reply) }
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Charcoal950)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Coach Alistair Header Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Charcoal850
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_coach_avatar),
                        contentDescription = "Coach Alistair",
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(2.dp, EmeraldPrimary, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Coach Alistair",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryWhite
                        )
                        Text(
                            text = "British Chess Tutor • Conceptual Coaching",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldVibrant
                        )
                    }
                    IconButton(
                        onClick = {
                            if (voiceEnabled) speaker.stop()
                            onToggleVoice(!voiceEnabled)
                        },
                        modifier = Modifier.testTag("coach_voice_toggle")
                    ) {
                        Icon(
                            imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (voiceEnabled) "Mute British voice" else "Enable British voice",
                            tint = if (voiceEnabled) EmeraldPrimary else MistGrey
                        )
                    }
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("coach_clear_history")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Clear conversation",
                            tint = MistGrey
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = competitiveFairPlay,
                        onClick = { onToggleCompetitiveFairPlay(!competitiveFairPlay) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(if (competitiveFairPlay) "Fair-Play Guard: ON" else "Fair-Play Guard: OFF")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberGold.copy(alpha = 0.22f),
                            selectedLabelColor = AmberGold,
                            selectedLeadingIconColor = AmberGold,
                            containerColor = Charcoal800,
                            labelColor = MistGrey
                        )
                    )

                    AssistChip(
                        onClick = { showBoardContext = !showBoardContext },
                        label = { Text(if (showBoardContext) "Hide Board" else "View Active Board") },
                        trailingIcon = {
                            Icon(
                                imageVector = if (showBoardContext) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = Charcoal800,
                            labelColor = IvoryWhite
                        )
                    )
                }

                AnimatedVisibility(visible = showBoardContext) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        InteractiveChessBoard(
                            position = activeBoardPosition,
                            onMoveAttempt = {},
                            boardTheme = boardTheme,
                            interactive = false,
                            modifier = Modifier.widthIn(max = 260.dp)
                        )
                    }
                }
            }
        }

        // Chat Transcript
        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CrimsonCheck.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = messagesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonCheck,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (messages.isEmpty() && streamState is CoachStreamState.Idle) {
                            item {
                                CoachBubble(
                                    text = "Good day! I'm Coach Alistair. Whether you'd like to unpack an opening idea, understand a tricky mistake, or get a conceptual nudge on your current board—ask away!",
                                    isUser = false,
                                    onSpeak = { speaker.speak("Good day! I'm Coach Alistair. Ask me anything about your chess position.") }
                                )
                            }
                        }

                        items(messages, key = { it.id }) { msg ->
                            CoachBubble(
                                text = msg.content,
                                isUser = msg.role == "user",
                                onSpeak = if (msg.role != "user") {
                                    { speaker.speak(msg.content) }
                                } else null
                            )
                        }

                        if (streamState is CoachStreamState.Thinking) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Charcoal850
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = EmeraldPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Coach Alistair is examining the board...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MistGrey
                                        )
                                    }
                                }
                            }
                        } else if (streamState is CoachStreamState.Streaming) {
                            item {
                                CoachBubble(
                                    text = streamState.partialText,
                                    isUser = false,
                                    onSpeak = null
                                )
                            }
                        } else if (streamState is CoachStreamState.Error) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CrimsonCheck.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = streamState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CrimsonCheck,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Prompts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Give me a conceptual hint for this position",
                "What opening principles should I focus on?",
                "How can I spot tactical forks?",
                "Why is castling early important?"
            ).forEach { prompt ->
                AssistChip(
                    onClick = {
                        onSendQuestion(prompt, speakCallback)
                    },
                    label = { Text(prompt) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Charcoal850,
                        labelColor = IvoryWhite
                    )
                )
            }
        }

        // Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask Coach Alistair about strategy or rules...") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = Charcoal700,
                    focusedTextColor = IvoryWhite,
                    unfocusedTextColor = IvoryWhite,
                    focusedContainerColor = Charcoal900,
                    unfocusedContainerColor = Charcoal900
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_input_field")
            )

            val isBusy = streamState is CoachStreamState.Thinking || streamState is CoachStreamState.Streaming
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (!isBusy && inputText.isNotBlank()) EmeraldPrimary else Charcoal800,
                modifier = Modifier.size(52.dp)
            ) {
                IconButton(
                    onClick = {
                        val q = inputText
                        inputText = ""
                        onSendQuestion(q, speakCallback)
                    },
                    enabled = !isBusy && inputText.isNotBlank(),
                    modifier = Modifier.testTag("coach_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to Coach Alistair",
                        tint = if (!isBusy && inputText.isNotBlank()) Charcoal950 else MistGrey
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachBubble(
    text: String,
    isUser: Boolean,
    onSpeak: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) EmeraldDark else Charcoal850
        ) {
            Column(
                modifier = Modifier
                    .border(
                        1.dp,
                        if (isUser) EmeraldPrimary.copy(alpha = 0.45f) else Charcoal700.copy(alpha = 0.55f),
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        )
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "You" else "Coach Alistair",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) EmeraldVibrant else AmberGold,
                        fontWeight = FontWeight.Bold
                    )
                    if (onSpeak != null) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Read aloud in British voice",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryWhite
                )
            }
        }
    }
}
