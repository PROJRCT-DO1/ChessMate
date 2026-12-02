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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SavedGame
import com.example.data.UserProfile
import com.example.ui.components.BoardTheme
import com.example.ui.components.StatTileCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal700
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal850
import com.example.ui.theme.Charcoal900
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MistGrey
import com.example.ui.viewmodel.BoardThemePreference
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileScreen(
    profile: UserProfile,
    recentGamesState: UiState<List<SavedGame>>,
    onSavePreferences: (String, BoardThemePreference, Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var selectedTheme by remember(profile.preferredBoardTheme) {
        mutableStateOf(
            BoardThemePreference.entries.firstOrNull { it.id == profile.preferredBoardTheme }
                ?: BoardThemePreference.EMERALD
        )
    }
    var coachVoice by remember(profile.coachVoiceEnabled) {
        mutableStateOf(profile.coachVoiceEnabled)
    }
    var savedBanner by remember { mutableStateOf(false) }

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
            // Identity Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Charcoal850
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(EmeraldDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Player avatar",
                            tint = IvoryWhite,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryWhite
                        )
                        Text(
                            text = "ChessMate Member • ${profile.streakDays}-day streak",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // Ratings Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTileCard(
                    label = "Rapid Rating",
                    value = "${profile.rating}",
                    icon = Icons.Default.EmojiEvents,
                    accentColor = AmberGold,
                    modifier = Modifier.weight(1f)
                )
                StatTileCard(
                    label = "Puzzle Rating",
                    value = "${profile.puzzleRating}",
                    icon = Icons.Default.Extension,
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Preferences Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Charcoal850
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, Charcoal700.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Preferences & Board Style",
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryWhite
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            displayName = it
                            savedBanner = false
                        },
                        label = { Text("Display Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Charcoal700,
                            focusedTextColor = IvoryWhite,
                            unfocusedTextColor = IvoryWhite,
                            focusedContainerColor = Charcoal900,
                            unfocusedContainerColor = Charcoal900
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Chessboard Theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = MistGrey
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BoardThemePreference.entries.forEach { pref ->
                            val boardColors = BoardTheme.fromId(pref.id)
                            val isSelected = selectedTheme == pref
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedTheme = pref
                                        savedBanner = false
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) Charcoal800 else Charcoal900
                            ) {
                                Column(
                                    modifier = Modifier
                                        .border(
                                            1.5.dp,
                                            if (isSelected) EmeraldPrimary else Charcoal700,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .background(boardColors.lightSquare)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .background(boardColors.darkSquare)
                                        )
                                    }
                                    Text(
                                        text = pref.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) EmeraldPrimary else IvoryWhite
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coach Alistair British Voice",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryWhite
                            )
                            Text(
                                text = "Automatically speak Coach Alistair's replies in UK English",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistGrey
                            )
                        }
                        Switch(
                            checked = coachVoice,
                            onCheckedChange = {
                                coachVoice = it
                                savedBanner = false
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Charcoal950,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }

                    if (savedBanner) {
                        Text(
                            text = "Preferences saved to cloud.",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary
                        )
                    }

                    Button(
                        onClick = {
                            onSavePreferences(displayName, selectedTheme, coachVoice)
                            savedBanner = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Charcoal950
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_save_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Preferences", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Recent Games
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Charcoal850
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, Charcoal700.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, tint = EmeraldPrimary)
                        Text(
                            text = "Recent Games",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryWhite
                        )
                    }

                    val games = (recentGamesState as? UiState.Success)?.data.orEmpty()
                    if (games.isEmpty()) {
                        Text(
                            text = "No completed games yet. Head to Play to challenge a ChessMate bot!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistGrey
                        )
                    } else {
                        games.take(6).forEach { game ->
                            val resultLabel = when (game.result) {
                                "white_win" -> "White Won"
                                "black_win" -> "Black Won"
                                "draw" -> "Draw"
                                else -> "In Progress"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Charcoal800)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = game.opponentName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryWhite
                                    )
                                    Text(
                                        text = "${game.moveCount} half-moves • ${game.playerColor.replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistGrey
                                    )
                                }
                                Text(
                                    text = resultLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = CrimsonCheck,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = CrimsonCheck, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
