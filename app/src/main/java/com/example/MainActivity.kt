package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.chess.ChessContentCatalog
import com.example.data.ChessMateRepository
import com.example.data.UserProfile
import com.example.data.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.BoardTheme
import com.example.ui.components.ChessMateLogo
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PuzzlesScreen
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal900
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ChessMateTheme
import com.example.ui.viewmodel.BoardThemePreference
import com.example.ui.viewmodel.ChessMateViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class ChessMateRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    PLAY("play", "Play", Icons.Filled.PlayArrow, Icons.Outlined.PlayArrow, "nav_play"),
    LEARN("learn", "Learn", Icons.Filled.School, Icons.Outlined.School, "nav_learn"),
    PUZZLES("puzzles", "Puzzles", Icons.Filled.Extension, Icons.Outlined.Extension, "nav_puzzles"),
    AI_COACH("ai_coach", "AI Coach", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach"),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ChessMateTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Charcoal950
                ) {
                    ChessMateAppRoot()
                }
            }
        }
    }
}

@Composable
fun ChessMateAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            onAuthSuccess = { }
        )
    } else {
        key(user.uid) {
            AuthenticatedChessMateShell(
                currentUserId = user.uid,
                displayNameHint = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedChessMateShell(
    currentUserId: String,
    displayNameHint: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ChessMateViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ChessMateViewModel(
                    repository = ChessMateRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayNameHint
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val recentGamesState by viewModel.recentGamesState.collectAsStateWithLifecycle()
    val coachMessagesState by viewModel.coachMessagesState.collectAsStateWithLifecycle()
    val previewPosition by viewModel.homePreviewPosition.collectAsStateWithLifecycle()
    val previewLastMove by viewModel.homePreviewLastMove.collectAsStateWithLifecycle()
    val previewFlipped by viewModel.homePreviewFlipped.collectAsStateWithLifecycle()
    val playState by viewModel.playState.collectAsStateWithLifecycle()
    val learnState by viewModel.learnState.collectAsStateWithLifecycle()
    val puzzleState by viewModel.puzzleState.collectAsStateWithLifecycle()
    val coachStreamState by viewModel.coachStreamState.collectAsStateWithLifecycle()
    val competitiveFairPlay by viewModel.competitiveFairPlay.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ChessMateRoute.HOME.route

    fun navigateTo(route: ChessMateRoute) {
        navController.navigate(route.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (currentRoute != ChessMateRoute.HOME.route) {
        BackHandler {
            navigateTo(ChessMateRoute.HOME)
        }
    }

    val profile = when (val state = profileState) {
        is UiState.Success -> state.data
        is UiState.Loading -> UserProfile(
            userId = currentUserId,
            displayName = displayNameHint ?: "ChessMate Player"
        )
        is UiState.Error -> UserProfile(
            userId = currentUserId,
            displayName = displayNameHint ?: "ChessMate Player"
        )
    }

    val activeBoardTheme = BoardTheme.fromId(profile.preferredBoardTheme)
    var coachContextBoard by remember { mutableStateOf(previewPosition) }
    var coachContextMoves by remember { mutableStateOf(emptyList<String>()) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Charcoal950)
    ) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Charcoal950,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = Charcoal900,
                        tonalElevation = 4.dp,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        ChessMateRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 10.sp
                                    )
                                },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldTint,
                                    unselectedIconColor = MistGrey,
                                    unselectedTextColor = MistGrey
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = Charcoal900,
                        modifier = Modifier.fillMaxHeight(),
                        header = {
                            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                ChessMateLogo(badgeSize = 36.dp, showTagline = false)
                            }
                        }
                    ) {
                        ChessMateRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldTint,
                                    unselectedIconColor = MistGrey,
                                    unselectedTextColor = MistGrey
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (profileState is UiState.Error) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profileState as UiState.Error).message,
                                color = CrimsonCheck,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else if (profileState is UiState.Loading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = ChessMateRoute.HOME.route,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(ChessMateRoute.HOME.route) {
                                HomeScreen(
                                    profile = profile,
                                    previewPosition = previewPosition,
                                    previewLastMove = previewLastMove,
                                    previewFlipped = previewFlipped,
                                    boardTheme = activeBoardTheme,
                                    todayDate = viewModel.todayIsoDate(),
                                    onPreviewMove = viewModel::makeHomePreviewMove,
                                    onFlipPreview = viewModel::flipHomePreview,
                                    onResetPreview = viewModel::resetHomePreview,
                                    onNavigatePlay = { navigateTo(ChessMateRoute.PLAY) },
                                    onNavigateLearn = { lesson ->
                                        if (lesson != null) viewModel.selectLesson(lesson)
                                        navigateTo(ChessMateRoute.LEARN)
                                    },
                                    onNavigateDailyChallenge = {
                                        viewModel.selectPuzzle(ChessContentCatalog.dailyChallenge)
                                        navigateTo(ChessMateRoute.PUZZLES)
                                    },
                                    onNavigatePuzzles = { navigateTo(ChessMateRoute.PUZZLES) },
                                    onNavigateCoach = {
                                        coachContextBoard = previewPosition
                                        coachContextMoves = emptyList()
                                        viewModel.setCompetitiveFairPlay(false)
                                        navigateTo(ChessMateRoute.AI_COACH)
                                    }
                                )
                            }

                            composable(ChessMateRoute.PLAY.route) {
                                PlayScreen(
                                    state = playState,
                                    boardTheme = activeBoardTheme,
                                    onMoveAttempt = viewModel::makePlayMove,
                                    onStartNewGame = viewModel::startNewGame,
                                    onFlipBoard = viewModel::flipPlayBoard,
                                    onUndoMove = viewModel::undoPlayMove,
                                    onResign = viewModel::resignPlayGame,
                                    onAskCoachHint = { _, moves, competitive ->
                                        coachContextBoard = playState.position
                                        coachContextMoves = moves
                                        viewModel.setCompetitiveFairPlay(competitive)
                                        navigateTo(ChessMateRoute.AI_COACH)
                                    }
                                )
                            }

                            composable(ChessMateRoute.LEARN.route) {
                                LearnScreen(
                                    learnState = learnState,
                                    completedLessonIds = profile.completedLessonIds,
                                    boardTheme = activeBoardTheme,
                                    onSelectLesson = viewModel::selectLesson,
                                    onPreviousStep = viewModel::previousLessonStep,
                                    onNextStep = viewModel::nextLessonStep,
                                    onCompleteLesson = viewModel::completeActiveLesson
                                )
                            }

                            composable(ChessMateRoute.PUZZLES.route) {
                                PuzzlesScreen(
                                    state = puzzleState,
                                    solvedPuzzleIds = profile.solvedPuzzleIds,
                                    puzzleRating = profile.puzzleRating,
                                    boardTheme = activeBoardTheme,
                                    onSelectPuzzle = viewModel::selectPuzzle,
                                    onAttemptMove = viewModel::attemptPuzzleMove,
                                    onToggleHint = viewModel::togglePuzzleHint,
                                    onResetPuzzle = viewModel::resetActivePuzzle
                                )
                            }

                            composable(ChessMateRoute.AI_COACH.route) {
                                AiCoachScreen(
                                    messagesState = coachMessagesState,
                                    streamState = coachStreamState,
                                    activeBoardPosition = coachContextBoard,
                                    activeMoveHistory = coachContextMoves,
                                    boardTheme = activeBoardTheme,
                                    competitiveFairPlay = competitiveFairPlay,
                                    voiceEnabled = profile.coachVoiceEnabled,
                                    onToggleCompetitiveFairPlay = viewModel::setCompetitiveFairPlay,
                                    onToggleVoice = { enabled ->
                                        viewModel.updateProfilePreferences(
                                            displayName = profile.displayName,
                                            boardTheme = BoardThemePreference.entries.firstOrNull {
                                                it.id == profile.preferredBoardTheme
                                            } ?: BoardThemePreference.EMERALD,
                                            coachVoiceEnabled = enabled
                                        )
                                    },
                                    onSendQuestion = { question, speakCallback ->
                                        viewModel.sendCoachQuestion(
                                            question = question,
                                            boardFen = coachContextBoard.toFen(),
                                            moveHistorySan = coachContextMoves,
                                            onSpeakReply = speakCallback
                                        )
                                    },
                                    onClearHistory = viewModel::clearCoachConversation
                                )
                            }

                            composable(ChessMateRoute.PROFILE.route) {
                                ProfileScreen(
                                    profile = profile,
                                    recentGamesState = recentGamesState,
                                    onSavePreferences = viewModel::updateProfilePreferences,
                                    onSignOut = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
