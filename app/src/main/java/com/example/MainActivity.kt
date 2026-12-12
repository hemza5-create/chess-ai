package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chess.DifficultyLevel
import com.example.chess.StockfishAnalyzer
import com.example.data.ChessCloudRepository
import com.example.data.CloudUiState
import com.example.data.UserProfile
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutFromGoogle
import com.example.ui.components.CloudSyncStatusBar
import com.example.ui.components.GlassCommandHeaderCard
import com.example.ui.components.HubSection
import com.example.ui.components.LegendsPlayBannerCard
import com.example.ui.components.PlayWithFriendBannerCard
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.BestMoveSectionView
import com.example.ui.screens.CloudProfileScreen
import com.example.ui.screens.CoachSectionView
import com.example.ui.screens.FriendMatchScreen
import com.example.ui.screens.OpeningsScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.PuzzlesScreen
import com.example.ui.screens.TacticsSectionView
import com.example.ui.screens.TrapsSectionView
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanGlassBg
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassPillDark
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.RuqaaChessTheme
import com.example.ui.theme.boardThemeById
import com.example.viewmodel.ChessPlatformViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            var isArabic by rememberSaveable { mutableStateOf(true) }
            RuqaaChessTheme(
                layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SmartChessRoot(
                    isArabic = isArabic,
                    onToggleLanguage = { isArabic = !isArabic }
                )
            }
        }
    }
}

private enum class BoardWorkspaceMode { PLAY, ANALYZE }
private enum class OverlayDestination { NONE, OPENINGS, CLOUD_ARCHIVE, FRIEND_MATCH }

@Composable
private fun SmartChessRoot(
    isArabic: Boolean,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorBanner by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = { /* Guest mode until user taps Sign In */ },
            scope = scope
        )
    }

    val userKey = currentUser?.uid ?: "guest"
    key(userKey) {
        SmartChessHubScreen(
            currentUserId = currentUser?.uid,
            userEmail = currentUser?.email,
            userDisplayName = currentUser?.displayName,
            isArabic = isArabic,
            isSigningIn = isSigningIn,
            authError = authErrorBanner,
            onConsumeAuthError = { authErrorBanner = null },
            onToggleLanguage = onToggleLanguage,
            onTriggerGoogleSignIn = {
                if (!isSigningIn) {
                    isSigningIn = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isSigningIn = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onAuthError = { msg ->
                            isSigningIn = false
                            authErrorBanner = msg
                        },
                        onAuthCancelled = {
                            isSigningIn = false
                        },
                        scope = scope
                    )
                }
            },
            onSignOut = {
                signOutFromGoogle(
                    credentialManager = credentialManager,
                    scope = scope
                )
            }
        )
    }
}

@Composable
private fun SmartChessHubScreen(
    currentUserId: String?,
    userEmail: String?,
    userDisplayName: String?,
    isArabic: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    onConsumeAuthError: () -> Unit,
    onToggleLanguage: () -> Unit,
    onTriggerGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val isSignedIn = !currentUserId.isNullOrBlank()
    val vmKey = currentUserId ?: "guest"

    val viewModel: ChessPlatformViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (!currentUserId.isNullOrBlank()) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    ChessCloudRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    null
                }
                ChessPlatformViewModel(
                    repository = repo,
                    analyzer = StockfishAnalyzer(),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName ?: "لاعب الشطرنج"
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val savedGamesState by viewModel.savedGamesState.collectAsStateWithLifecycle()
    val puzzleProgressState by viewModel.puzzleProgressState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarkedOpeningsState.collectAsStateWithLifecycle()

    val engineDepth by viewModel.engineDepth.collectAsStateWithLifecycle()
    val isSmartRefreshing by viewModel.isSmartRefreshing.collectAsStateWithLifecycle()
    val localBoardThemeId by viewModel.localBoardThemeId.collectAsStateWithLifecycle()

    val playState by viewModel.playState.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val puzzleState by viewModel.puzzleState.collectAsStateWithLifecycle()
    val openingsState by viewModel.openingsState.collectAsStateWithLifecycle()
    val friendRoomState by viewModel.friendRoomState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val shareRoomCode: (String) -> Unit = { code ->
        val shareText = if (isArabic) {
            "تحدّاني في مباراة شطرنج مباشرة على تطبيق رُقعة الشطرنج! كود الغرفة: $code"
        } else {
            "Challenge me to a live chess match! Join with room code: $code"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, if (isArabic) "دعوة لمباراة شطرنج مباشرة" else "Live Chess Match Invite")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(
            Intent.createChooser(intent, if (isArabic) "مشاركة كود الغرفة" else "Share Room Code")
        )
    }

    val profile = (profileState as? CloudUiState.Success)?.data
        ?: UserProfile(displayName = userDisplayName ?: "لاعب الشطرنج")
    val activeThemeId = if (isSignedIn) profile.preferredBoardTheme else localBoardThemeId
    val boardColors = boardThemeById(activeThemeId)
    val savedGamesCount = (savedGamesState as? CloudUiState.Success)?.data?.size ?: 0

    var activeSection by rememberSaveable { mutableStateOf(HubSection.BOARD_ANALYSIS) }
    var boardWorkspaceMode by rememberSaveable { mutableStateOf(BoardWorkspaceMode.ANALYZE) }
    var activeOverlay by rememberSaveable { mutableStateOf(OverlayDestination.NONE) }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    var showEngineDialog by remember { mutableStateOf(false) }

    val hubScrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(authError) {
        authError?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onConsumeAuthError()
        }
    }

    if (activeOverlay != OverlayDestination.NONE) {
        BackHandler { activeOverlay = OverlayDestination.NONE }
    } else if (focusMode) {
        BackHandler { focusMode = false }
    } else if (activeSection != HubSection.BOARD_ANALYSIS) {
        BackHandler { activeSection = HubSection.BOARD_ANALYSIS }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // User's chess emblem artwork as crisp full-bleed background visible through transparent glass cards
        Image(
            painter = painterResource(id = R.drawable.img_chess_emblem_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x4D02050B),
                            Color(0x2B04080F),
                            Color(0x6602050B)
                        )
                    )
                )
        )

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            when (activeOverlay) {
                OverlayDestination.OPENINGS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        OverlayTopBar(
                            title = if (isArabic) "موسوعة الافتتاحيات" else "Openings Encyclopedia",
                            onBack = { activeOverlay = OverlayDestination.NONE }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            OpeningsScreen(
                                state = openingsState,
                                bookmarks = (bookmarksState as? CloudUiState.Success)?.data.orEmpty(),
                                boardColors = boardColors,
                                onSearchChange = viewModel::updateOpeningSearch,
                                onSelectCategory = viewModel::selectOpeningCategory,
                                onOpenExplorer = viewModel::openOpeningExplorer,
                                onCloseExplorer = viewModel::closeOpeningExplorer,
                                onStepChange = viewModel::setOpeningPreviewStep,
                                onToggleBookmark = viewModel::toggleBookmarkOpening,
                                onSaveNote = viewModel::saveOpeningNote,
                                onAnalyzeOpening = { opening ->
                                    viewModel.loadOpeningIntoAnalyzer(opening)
                                    activeOverlay = OverlayDestination.NONE
                                    activeSection = HubSection.BOARD_ANALYSIS
                                    boardWorkspaceMode = BoardWorkspaceMode.ANALYZE
                                },
                                onPracticeOpening = { opening ->
                                    viewModel.startNewGame(initialSanMoves = opening.movesSan)
                                    activeOverlay = OverlayDestination.NONE
                                    activeSection = HubSection.BOARD_ANALYSIS
                                    boardWorkspaceMode = BoardWorkspaceMode.PLAY
                                }
                            )
                        }
                    }
                }

                OverlayDestination.CLOUD_ARCHIVE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        OverlayTopBar(
                            title = if (isArabic) "الحساب والأرشيف السحابي" else "Cloud Account & Archive",
                            onBack = { activeOverlay = OverlayDestination.NONE }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            CloudProfileScreen(
                                userEmail = userEmail,
                                profileState = profileState,
                                savedGamesState = savedGamesState,
                                bookmarksState = bookmarksState,
                                onSelectBoardTheme = viewModel::selectBoardTheme,
                                onAnalyzeSavedGame = { game ->
                                    viewModel.loadSavedGameIntoAnalyzer(game)
                                    activeOverlay = OverlayDestination.NONE
                                    activeSection = HubSection.BOARD_ANALYSIS
                                    boardWorkspaceMode = BoardWorkspaceMode.ANALYZE
                                },
                                onDeleteSavedGame = viewModel::deleteSavedGame,
                                onOpenBookmarkedOpening = { opening ->
                                    viewModel.openOpeningExplorer(opening)
                                    activeOverlay = OverlayDestination.OPENINGS
                                },
                                onSignOut = {
                                    activeOverlay = OverlayDestination.NONE
                                    onSignOut()
                                }
                            )
                        }
                    }
                }

                OverlayDestination.FRIEND_MATCH -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        OverlayTopBar(
                            title = if (isArabic) "العب مع صديق (مزامنة Firebase)" else "Play with a Friend (Firebase Live)",
                            onBack = { activeOverlay = OverlayDestination.NONE }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            FriendMatchScreen(
                                state = friendRoomState,
                                isSignedIn = isSignedIn,
                                isArabic = isArabic,
                                boardColors = boardColors,
                                onSignInClick = onTriggerGoogleSignIn,
                                onCreateRoom = { viewModel.createFriendRoom() },
                                onJoinRoom = viewModel::joinFriendRoom,
                                onShareRoomCode = shareRoomCode,
                                onSquareTap = viewModel::onFriendBoardSquareTap,
                                onPromotionSelected = viewModel::onFriendPromotionSelected,
                                onDismissPromotion = viewModel::dismissFriendPromotion,
                                onResignOrCancel = viewModel::resignFriendMatch,
                                onLeaveRoom = viewModel::leaveFriendRoom
                            )
                        }
                    }
                }

                OverlayDestination.NONE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .verticalScroll(hubScrollState)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 600.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!focusMode) {
                                // CARD 1: Frosted Glass Command Header Card
                                GlassCommandHeaderCard(
                                    activeSection = activeSection,
                                    engineDepth = engineDepth,
                                    engineElo = playState.difficulty.eloLabel,
                                    isArabic = isArabic,
                                    isSignedIn = isSignedIn,
                                    userDisplayName = userDisplayName,
                                    isSigningIn = isSigningIn,
                                    onSelectSection = { section ->
                                        activeSection = section
                                    },
                                    onEngineBadgeClick = { showEngineDialog = true },
                                    onToggleLanguage = onToggleLanguage,
                                    onClearCache = viewModel::clearEngineCache,
                                    onAuthActionClick = {
                                        if (isSignedIn) {
                                            activeOverlay = OverlayDestination.CLOUD_ARCHIVE
                                        } else {
                                            onTriggerGoogleSignIn()
                                        }
                                    }
                                )

                                // CARD 2: Cloud Status & Smart Refresh Bar
                                CloudSyncStatusBar(
                                    isSignedIn = isSignedIn,
                                    isRefreshing = isSmartRefreshing,
                                    isArabic = isArabic,
                                    savedGamesCount = savedGamesCount,
                                    onOpenCloudArchive = {
                                        if (isSignedIn) {
                                            activeOverlay = OverlayDestination.CLOUD_ARCHIVE
                                        } else {
                                            onTriggerGoogleSignIn()
                                        }
                                    },
                                    onSmartRefresh = viewModel::smartRefresh
                                )

                                // CARD 3: Grandmaster Legends Hall Banner with "العب مباشرة" CTA
                                LegendsPlayBannerCard(
                                    isArabic = isArabic,
                                    onPlayDirectly = {
                                        activeSection = HubSection.BOARD_ANALYSIS
                                        boardWorkspaceMode = BoardWorkspaceMode.PLAY
                                        coroutineScope.launch {
                                            hubScrollState.animateScrollTo(940)
                                        }
                                    },
                                    onToggleFocusMode = { focusMode = true }
                                )

                                // CARD 4: Large Waving-Flag "العب مع صديق" Banner with Share Icon & Firebase Room Sync
                                PlayWithFriendBannerCard(
                                    isArabic = isArabic,
                                    activeRoomCode = friendRoomState.activeRoom?.roomCode,
                                    onOpenFriendMatch = {
                                        activeOverlay = OverlayDestination.FRIEND_MATCH
                                    },
                                    onQuickShareRoom = {
                                        val existingCode = friendRoomState.activeRoom?.roomCode
                                        if (existingCode != null) {
                                            shareRoomCode(existingCode)
                                        } else if (isSignedIn) {
                                            activeOverlay = OverlayDestination.FRIEND_MATCH
                                            viewModel.createFriendRoom { newCode ->
                                                shareRoomCode(newCode)
                                            }
                                        } else {
                                            activeOverlay = OverlayDestination.FRIEND_MATCH
                                        }
                                    }
                                )
                            } else {
                                // Compact Focus Mode Restore Bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GlassCardBg)
                                        .border(1.dp, CyanBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "وضع التركيز على الرقعة" else "Board Focus Mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ElectricCyan
                                    )
                                    Row(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(CyanGlassBg)
                                            .border(1.dp, CyanBorder, RoundedCornerShape(10.dp))
                                            .clickable { focusMode = false }
                                            .padding(horizontal = 12.dp)
                                            .testTag("exit_focus_mode_button"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.FullscreenExit,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isArabic) "إظهار لوحة التحكم" else "Show Hub",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = IvoryText
                                        )
                                    }
                                }
                            }

                            // WORKSPACE CARD: Interactive Board / Coach / Puzzles / Traps / Tactics / Best Move
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(GlassCardBg)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                when (activeSection) {
                                    HubSection.BOARD_ANALYSIS -> {
                                        // Segmented mode selector between Free Analysis and Direct Stockfish Play
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(GlassPillDark)
                                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            WorkspaceTogglePill(
                                                label = if (isArabic) "التحليل الحر" else "Analysis",
                                                icon = Icons.Filled.Analytics,
                                                selected = boardWorkspaceMode == BoardWorkspaceMode.ANALYZE,
                                                onClick = { boardWorkspaceMode = BoardWorkspaceMode.ANALYZE },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("mode_analyze_toggle")
                                            )
                                            WorkspaceTogglePill(
                                                label = if (isArabic) "لعب ضد Stockfish" else "Play Stockfish",
                                                icon = Icons.Filled.SportsEsports,
                                                selected = boardWorkspaceMode == BoardWorkspaceMode.PLAY,
                                                onClick = { boardWorkspaceMode = BoardWorkspaceMode.PLAY },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("mode_play_toggle")
                                            )
                                        }

                                        if (boardWorkspaceMode == BoardWorkspaceMode.PLAY) {
                                            PlayScreen(
                                                state = playState,
                                                playerName = profile.displayName,
                                                boardColors = boardColors,
                                                onSquareTap = viewModel::onPlaySquareTap,
                                                onPromotionSelected = viewModel::onPlayPromotionSelected,
                                                onDismissPromotion = viewModel::dismissPlayPromotion,
                                                onStartNewGame = { level, color, tc ->
                                                    viewModel.startNewGame(level, color, tc)
                                                },
                                                onUndo = viewModel::undoPlayMove,
                                                onHint = viewModel::requestPlayHint,
                                                onFlip = viewModel::togglePlayBoardFlip,
                                                onToggleLiveEval = viewModel::togglePlayLiveEval,
                                                onResign = viewModel::resignCurrentGame,
                                                onSaveToCloud = { viewModel.saveCurrentPlayGameToCloud() },
                                                onOpenInAnalyzer = {
                                                    viewModel.openCurrentPlayGameInAnalyzer()
                                                    boardWorkspaceMode = BoardWorkspaceMode.ANALYZE
                                                },
                                                embedded = true
                                            )
                                        } else {
                                            AnalysisScreen(
                                                state = analysisState,
                                                boardColors = boardColors,
                                                onSquareTap = viewModel::onAnalysisSquareTap,
                                                onPromotionSelected = viewModel::onAnalysisPromotionSelected,
                                                onDismissPromotion = viewModel::dismissAnalysisPromotion,
                                                onJumpToIndex = viewModel::jumpAnalysisToIndex,
                                                onFlip = viewModel::toggleAnalysisFlip,
                                                onToggleArrow = viewModel::toggleAnalysisBestArrow,
                                                onReset = viewModel::resetAnalysisBoard,
                                                onLoadFen = { viewModel.loadFenIntoAnalyzer(it) },
                                                onSaveToCloud = viewModel::saveAnalysisToCloud,
                                                embedded = true
                                            )
                                        }
                                    }

                                    HubSection.COACH -> {
                                        CoachSectionView(
                                            analysisState = analysisState,
                                            boardColors = boardColors,
                                            onSquareTap = viewModel::onAnalysisSquareTap,
                                            onApplyBestMove = viewModel::applyBestMoveInAnalysis,
                                            onReset = viewModel::resetAnalysisBoard,
                                            onOpenOpeningsEncyclopedia = {
                                                activeOverlay = OverlayDestination.OPENINGS
                                            }
                                        )
                                    }

                                    HubSection.PUZZLES -> {
                                        PuzzlesScreen(
                                            state = puzzleState,
                                            profile = profile,
                                            solvedProgress = (puzzleProgressState as? CloudUiState.Success)?.data.orEmpty(),
                                            boardColors = boardColors,
                                            onSquareTap = viewModel::onPuzzleSquareTap,
                                            onSelectPuzzle = viewModel::selectPuzzle,
                                            onNextPuzzle = viewModel::nextPuzzle,
                                            onRetry = viewModel::retryCurrentPuzzle,
                                            onShowHint = viewModel::showPuzzleHint,
                                            embedded = true
                                        )
                                    }

                                    HubSection.TRAPS -> {
                                        TrapsSectionView(
                                            boardColors = boardColors,
                                            onAnalyzeTrap = { trap ->
                                                viewModel.loadTrapIntoAnalyzer(trap)
                                                activeSection = HubSection.BOARD_ANALYSIS
                                                boardWorkspaceMode = BoardWorkspaceMode.ANALYZE
                                            },
                                            onPracticeTrap = { trap ->
                                                viewModel.practiceTrap(trap)
                                                activeSection = HubSection.BOARD_ANALYSIS
                                                boardWorkspaceMode = BoardWorkspaceMode.PLAY
                                            }
                                        )
                                    }

                                    HubSection.TACTICS -> {
                                        TacticsSectionView(
                                            puzzleState = puzzleState,
                                            solvedProgress = (puzzleProgressState as? CloudUiState.Success)?.data.orEmpty(),
                                            boardColors = boardColors,
                                            onSquareTap = viewModel::onPuzzleSquareTap,
                                            onSelectPuzzleIndex = viewModel::selectPuzzle,
                                            onShowHint = viewModel::showPuzzleHint,
                                            onRetry = viewModel::retryCurrentPuzzle
                                        )
                                    }

                                    HubSection.BEST_MOVE -> {
                                        BestMoveSectionView(
                                            analysisState = analysisState,
                                            engineDepth = engineDepth,
                                            boardColors = boardColors,
                                            onDepthChange = viewModel::setEngineDepth,
                                            onSquareTap = viewModel::onAnalysisSquareTap,
                                            onCalculateNow = viewModel::recalculateAnalysisNow,
                                            onApplyBestMove = viewModel::applyBestMoveInAnalysis,
                                            onLoadFen = { viewModel.loadFenIntoAnalyzer(it) },
                                            onReset = viewModel::resetAnalysisBoard
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEngineDialog) {
        EngineSettingsDialog(
            currentDepth = engineDepth,
            currentDifficulty = playState.difficulty,
            isArabic = isArabic,
            onDepthChange = viewModel::setEngineDepth,
            onSelectDifficulty = viewModel::setDifficulty,
            onDismiss = { showEngineDialog = false }
        )
    }
}

@Composable
private fun WorkspaceTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ElectricCyan else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) OnElectricCyan else IvoryText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) OnElectricCyan else IvoryText
        )
    }
}

@Composable
private fun OverlayTopBar(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GlassCardBg)
            .border(1.dp, GlassBorder)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("overlay_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "رجوع",
                tint = ElectricCyan
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText
        )
    }
}

@Composable
private fun EngineSettingsDialog(
    currentDepth: Int,
    currentDifficulty: DifficultyLevel,
    isArabic: Boolean,
    onDepthChange: (Int) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = { Icon(Icons.Filled.Tune, contentDescription = null, tint = ElectricCyan) },
        title = {
            Text(
                text = if (isArabic) "إعدادات محرك Stockfish UCI" else "Stockfish UCI Settings",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Depth control
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isArabic) "عمق التحليل (Depth)" else "Analysis Depth",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Depth $currentDepth",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = currentDepth.toFloat(),
                        onValueChange = { onDepthChange(it.roundToInt().coerceIn(6, 15)) },
                        valueRange = 6f..15f,
                        steps = 8
                    )
                }

                // Elo / Difficulty tiers
                Text(
                    text = if (isArabic) "مستوى قوة المحرك (Elo)" else "Engine Strength (Elo)",
                    style = MaterialTheme.typography.titleSmall,
                    color = BurnishedGold
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DifficultyLevel.entries.forEach { level ->
                        val selected = level == currentDifficulty
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) CyanGlassBg else GlassPillDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (selected) ElectricCyan else GlassBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectDifficulty(level) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${level.levelNumber}. ${level.titleAr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = IvoryText
                                )
                                Text(
                                    text = "Elo ${level.eloLabel}",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ElectricCyan else BurnishedGold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan
                )
            ) {
                Text(if (isArabic) "حفظ وتطبيق" else "Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}
