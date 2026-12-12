package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.AnalyzedMove
import com.example.chess.ChessMove
import com.example.chess.ChessOpening
import com.example.chess.ChessPosition
import com.example.chess.ChessPuzzle
import com.example.chess.ChessTrap
import com.example.chess.DifficultyLevel
import com.example.chess.EngineEvaluation
import com.example.chess.GameStatus
import com.example.chess.LocalSearchEngine
import com.example.chess.OpeningCatalog
import com.example.chess.OpeningCategory
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.PuzzleCatalog
import com.example.chess.Square
import com.example.chess.StockfishAnalyzer
import com.example.chess.TimeControl
import com.example.data.BookmarkedOpening
import com.example.data.ChessCloudRepository
import com.example.data.CloudUiState
import com.example.data.MatchRoom
import com.example.data.PuzzleProgress
import com.example.data.SavedGame
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayUiState(
    val position: ChessPosition = ChessPosition.initial(),
    val positionHistory: List<ChessPosition> = listOf(ChessPosition.initial()),
    val sanMoves: List<String> = emptyList(),
    val uciMoves: List<String> = emptyList(),
    val selectedSquare: Square? = null,
    val legalTargets: List<Square> = emptyList(),
    val lastMove: ChessMove? = null,
    val playerColor: PieceColor = PieceColor.WHITE,
    val flipped: Boolean = false,
    val difficulty: DifficultyLevel = DifficultyLevel.CLUB,
    val timeControl: TimeControl = TimeControl.RAPID_10,
    val whiteClockSeconds: Int = 600,
    val blackClockSeconds: Int = 600,
    val engineThinking: Boolean = false,
    val showLiveEval: Boolean = true,
    val showHintArrow: Boolean = false,
    val evaluation: EngineEvaluation = EngineEvaluation(),
    val status: GameStatus = GameStatus.IN_PROGRESS,
    val outcomeMessage: String? = null,
    val pendingPromotion: Pair<Square, Square>? = null,
    val savingToCloud: Boolean = false
)

data class AnalysisUiState(
    val positions: List<ChessPosition> = listOf(ChessPosition.initial()),
    val moves: List<AnalyzedMove> = emptyList(),
    val evalHistoryCp: List<Int> = listOf(20),
    val currentIndex: Int = 0,
    val selectedSquare: Square? = null,
    val legalTargets: List<Square> = emptyList(),
    val lastMove: ChessMove? = null,
    val flipped: Boolean = false,
    val showBestArrow: Boolean = true,
    val evaluation: EngineEvaluation = EngineEvaluation(),
    val pendingPromotion: Pair<Square, Square>? = null,
    val loadedTitle: String = "لوحة التحليل الحر"
) {
    val currentPosition: ChessPosition get() = positions[currentIndex.coerceIn(0, positions.lastIndex)]
}

enum class PuzzleFeedback { IDLE, CORRECT_STEP, WRONG_MOVE, SOLVED }

data class PuzzleUiState(
    val puzzleIndex: Int = 0,
    val puzzle: ChessPuzzle = PuzzleCatalog.allPuzzles.first(),
    val position: ChessPosition = ChessPosition.fromFen(PuzzleCatalog.allPuzzles.first().fen) ?: ChessPosition.initial(),
    val stepIndex: Int = 0,
    val selectedSquare: Square? = null,
    val legalTargets: List<Square> = emptyList(),
    val lastMove: ChessMove? = null,
    val feedback: PuzzleFeedback = PuzzleFeedback.IDLE,
    val showHint: Boolean = false,
    val hintArrowUci: String? = null,
    val elapsedSeconds: Long = 0L,
    val lastRatingDelta: Int? = null,
    val hasFailedCurrent: Boolean = false
)

data class OpeningsUiState(
    val searchQuery: String = "",
    val selectedCategory: OpeningCategory = OpeningCategory.ALL,
    val activeOpening: ChessOpening? = null,
    val previewPositions: List<ChessPosition> = listOf(ChessPosition.initial()),
    val previewStep: Int = 0,
    val previewLastMove: ChessMove? = null
)

data class FriendRoomUiState(
    val activeRoom: MatchRoom? = null,
    val position: ChessPosition = ChessPosition.initial(),
    val selectedSquare: Square? = null,
    val legalTargets: List<Square> = emptyList(),
    val lastMove: ChessMove? = null,
    val pendingPromotion: Pair<Square, Square>? = null,
    val myColor: PieceColor = PieceColor.WHITE,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

class ChessPlatformViewModel(
    private val repository: ChessCloudRepository?,
    private val analyzer: StockfishAnalyzer,
    private val currentUserId: String?,
    initialDisplayName: String
) : ViewModel() {

    private val isCloudSignedIn: Boolean get() = !currentUserId.isNullOrBlank() && repository != null

    // --- Cloud Sync Flows (Zero Firestore reads/listeners when unauthenticated) ---
    val profileState: StateFlow<CloudUiState<UserProfile>> =
        if (isCloudSignedIn) {
            repository!!.observeProfile(currentUserId!!)
                .map<UserProfile?, CloudUiState<UserProfile>> { profile ->
                    CloudUiState.Success(profile ?: UserProfile(displayName = initialDisplayName))
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing profile", root)
                    emit(CloudUiState.Error(root.message ?: "تعذّر مزامنة الملف الشخصي"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudUiState.Loading)
        } else {
            flowOf<CloudUiState<UserProfile>>(CloudUiState.Success(UserProfile(displayName = initialDisplayName)))
                .stateIn(
                    viewModelScope,
                    SharingStarted.Eagerly,
                    CloudUiState.Success(UserProfile(displayName = initialDisplayName))
                )
        }

    val savedGamesState: StateFlow<CloudUiState<List<SavedGame>>> =
        if (isCloudSignedIn) {
            repository!!.observeSavedGames(currentUserId!!)
                .map<List<SavedGame>, CloudUiState<List<SavedGame>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing saved games", root)
                    emit(CloudUiState.Error(root.message ?: "تعذّر تحميل المباريات المحفوظة"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudUiState.Loading)
        } else {
            flowOf<CloudUiState<List<SavedGame>>>(CloudUiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.Eagerly, CloudUiState.Success(emptyList()))
        }

    val puzzleProgressState: StateFlow<CloudUiState<List<PuzzleProgress>>> =
        if (isCloudSignedIn) {
            repository!!.observePuzzleProgress(currentUserId!!)
                .map<List<PuzzleProgress>, CloudUiState<List<PuzzleProgress>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing puzzle progress", root)
                    emit(CloudUiState.Error(root.message ?: "تعذّر تحميل سجل الألغاز"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudUiState.Loading)
        } else {
            flowOf<CloudUiState<List<PuzzleProgress>>>(CloudUiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.Eagerly, CloudUiState.Success(emptyList()))
        }

    val bookmarkedOpeningsState: StateFlow<CloudUiState<List<BookmarkedOpening>>> =
        if (isCloudSignedIn) {
            repository!!.observeBookmarkedOpenings(currentUserId!!)
                .map<List<BookmarkedOpening>, CloudUiState<List<BookmarkedOpening>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing bookmarks", root)
                    emit(CloudUiState.Error(root.message ?: "تعذّر تحميل الافتتاحيات المحفوظة"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudUiState.Loading)
        } else {
            flowOf<CloudUiState<List<BookmarkedOpening>>>(CloudUiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.Eagerly, CloudUiState.Success(emptyList()))
        }

    // --- Engine & Hub Controls ---
    private val _engineDepth = MutableStateFlow(10)
    val engineDepth: StateFlow<Int> = _engineDepth.asStateFlow()

    private val _isSmartRefreshing = MutableStateFlow(false)
    val isSmartRefreshing: StateFlow<Boolean> = _isSmartRefreshing.asStateFlow()

    private val _localBoardThemeId = MutableStateFlow("emerald_classic")
    val localBoardThemeId: StateFlow<String> = _localBoardThemeId.asStateFlow()

    // --- Feature UI States ---
    private val _playState = MutableStateFlow(PlayUiState())
    val playState: StateFlow<PlayUiState> = _playState.asStateFlow()

    private val _analysisState = MutableStateFlow(AnalysisUiState())
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _puzzleState = MutableStateFlow(PuzzleUiState())
    val puzzleState: StateFlow<PuzzleUiState> = _puzzleState.asStateFlow()

    private val _openingsState = MutableStateFlow(OpeningsUiState())
    val openingsState: StateFlow<OpeningsUiState> = _openingsState.asStateFlow()

    private val _friendRoomState = MutableStateFlow(FriendRoomUiState())
    val friendRoomState: StateFlow<FriendRoomUiState> = _friendRoomState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var playEvalJob: Job? = null
    private var analysisEvalJob: Job? = null
    private var engineMoveJob: Job? = null
    private var clockJob: Job? = null
    private var puzzleTimerJob: Job? = null
    private var roomObserverJob: Job? = null

    init {
        if (isCloudSignedIn) {
            viewModelScope.launch {
                repository?.ensureUserProfile(initialDisplayName)
            }
        }
        startClockTicker()
        startPuzzleTimer()
        triggerPlayEval(_playState.value.position)
        triggerAnalysisEval(_analysisState.value.currentPosition)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setEngineDepth(depth: Int) {
        val safeDepth = depth.coerceIn(6, 15)
        _engineDepth.value = safeDepth
        triggerAnalysisEval(_analysisState.value.currentPosition)
        triggerPlayEval(_playState.value.position)
    }

    fun setDifficulty(difficulty: DifficultyLevel) {
        _playState.update { it.copy(difficulty = difficulty) }
        showMessage("تم ضبط قوة المحرك: ${difficulty.titleAr} (Elo ${difficulty.eloLabel})")
    }

    fun clearEngineCache() {
        val clearedCount = analyzer.cacheSize()
        analyzer.clearCache()
        showMessage("تم مسح الذاكرة المؤقتة للمحرك ($clearedCount تقييم محفوظ)")
    }

    fun smartRefresh() {
        if (_isSmartRefreshing.value) return
        viewModelScope.launch {
            _isSmartRefreshing.value = true
            val depth = _engineDepth.value
            val freshAnalysis = analyzer.evaluate(
                position = _analysisState.value.currentPosition,
                depth = depth,
                bypassCache = true
            )
            _analysisState.update { st ->
                val updatedHistory = st.evalHistoryCp.toMutableList()
                if (st.currentIndex in updatedHistory.indices) {
                    updatedHistory[st.currentIndex] = freshAnalysis.centipawns.coerceIn(-1200, 1200)
                }
                st.copy(evaluation = freshAnalysis.copy(isLoading = false), evalHistoryCp = updatedHistory)
            }
            val freshPlay = analyzer.evaluate(
                position = _playState.value.position,
                depth = depth,
                bypassCache = true
            )
            _playState.update { it.copy(evaluation = freshPlay.copy(isLoading = false)) }
            _isSmartRefreshing.value = false
            showMessage("تم التحديث الذكي عبر Stockfish (عمق $depth)")
        }
    }

    // ==================== PLAY MODE ====================

    fun startNewGame(
        difficulty: DifficultyLevel = _playState.value.difficulty,
        playerColor: PieceColor = _playState.value.playerColor,
        timeControl: TimeControl = _playState.value.timeControl,
        startFen: String? = null,
        initialSanMoves: List<String> = emptyList()
    ) {
        engineMoveJob?.cancel()
        playEvalJob?.cancel()

        var pos = if (startFen != null) ChessPosition.fromFen(startFen) ?: ChessPosition.initial()
        else ChessPosition.initial()
        val posHistory = mutableListOf(pos)
        val uciList = mutableListOf<String>()
        val validSans = mutableListOf<String>()
        var lastMove: ChessMove? = null

        if (startFen == null && initialSanMoves.isNotEmpty()) {
            for (san in initialSanMoves) {
                val applied = pos.applySan(san) ?: break
                validSans.add(pos.moveToSan(applied.first))
                uciList.add(applied.first.toUci())
                lastMove = applied.first
                pos = applied.second
                posHistory.add(pos)
            }
        }

        _playState.value = PlayUiState(
            position = pos,
            positionHistory = posHistory,
            sanMoves = validSans,
            uciMoves = uciList,
            lastMove = lastMove,
            playerColor = playerColor,
            flipped = playerColor == PieceColor.BLACK,
            difficulty = difficulty,
            timeControl = timeControl,
            whiteClockSeconds = timeControl.initialSeconds,
            blackClockSeconds = timeControl.initialSeconds,
            showLiveEval = _playState.value.showLiveEval
        )

        triggerPlayEval(pos)
        if (pos.sideToMove != playerColor) {
            requestEngineMove()
        }
    }

    fun onPlaySquareTap(square: Square) {
        val state = _playState.value
        if (state.status.isTerminal || state.outcomeMessage != null || state.engineThinking) return
        if (state.position.sideToMove != state.playerColor) return

        val currentSelected = state.selectedSquare
        if (currentSelected != null && square in state.legalTargets) {
            val matchingMoves = state.position.legalMovesFrom(currentSelected).filter { it.to == square }
            if (matchingMoves.any { it.promotion != null }) {
                _playState.update { it.copy(pendingPromotion = currentSelected to square) }
                return
            }
            matchingMoves.firstOrNull()?.let { executePlayMove(it, isHuman = true) }
            return
        }

        val tappedPiece = state.position.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == state.playerColor) {
            val targets = state.position.legalMovesFrom(square).map { it.to }.distinct()
            _playState.update { it.copy(selectedSquare = square, legalTargets = targets) }
        } else {
            _playState.update { it.copy(selectedSquare = null, legalTargets = emptyList()) }
        }
    }

    fun onPlayPromotionSelected(pieceType: PieceType) {
        val state = _playState.value
        val (from, to) = state.pendingPromotion ?: return
        val move = state.position.legalMovesFrom(from).firstOrNull { it.to == to && it.promotion == pieceType }
        _playState.update { it.copy(pendingPromotion = null) }
        if (move != null) executePlayMove(move, isHuman = true)
    }

    fun dismissPlayPromotion() {
        _playState.update { it.copy(pendingPromotion = null) }
    }

    private fun executePlayMove(move: ChessMove, isHuman: Boolean) {
        val state = _playState.value
        val mover = state.position.sideToMove
        val san = state.position.moveToSan(move)
        val nextPos = state.position.applyMove(move)
        val nextHistory = state.positionHistory + nextPos
        val keys = nextHistory.map { it.positionKey() }
        val status = nextPos.gameStatus(keys)

        val increment = state.timeControl.incrementSeconds
        val newWhiteClock = if (state.timeControl != TimeControl.UNLIMITED && mover == PieceColor.WHITE) {
            state.whiteClockSeconds + increment
        } else state.whiteClockSeconds
        val newBlackClock = if (state.timeControl != TimeControl.UNLIMITED && mover == PieceColor.BLACK) {
            state.blackClockSeconds + increment
        } else state.blackClockSeconds

        val outcomeMsg = when {
            status == GameStatus.CHECKMATE -> {
                val winner = mover
                if (winner == state.playerColor) "تهانينا! فزت بكش مات رائعة!"
                else "انتهت المباراة بكش مات لصالح المحرك."
            }
            status.isTerminal -> status.labelAr
            else -> null
        }

        _playState.update {
            it.copy(
                position = nextPos,
                positionHistory = nextHistory,
                sanMoves = it.sanMoves + san,
                uciMoves = it.uciMoves + move.toUci(),
                selectedSquare = null,
                legalTargets = emptyList(),
                lastMove = move,
                showHintArrow = false,
                whiteClockSeconds = newWhiteClock,
                blackClockSeconds = newBlackClock,
                status = status,
                outcomeMessage = outcomeMsg
            )
        }

        if (status.isTerminal && isCloudSignedIn) {
            val won = status == GameStatus.CHECKMATE && mover == state.playerColor
            viewModelScope.launch { repository?.recordGameOutcome(won) }
        }

        triggerPlayEval(nextPos)

        if (!status.isTerminal && isHuman && nextPos.sideToMove != state.playerColor) {
            requestEngineMove()
        }
    }

    private fun requestEngineMove() {
        engineMoveJob?.cancel()
        engineMoveJob = viewModelScope.launch {
            _playState.update { it.copy(engineThinking = true) }
            delay(280L)
            val snapshot = _playState.value
            if (snapshot.status.isTerminal || snapshot.outcomeMessage != null) {
                _playState.update { it.copy(engineThinking = false) }
                return@launch
            }
            val bestMove = analyzer.chooseBestMove(snapshot.position, snapshot.difficulty)
            _playState.update { it.copy(engineThinking = false) }
            if (bestMove != null) {
                executePlayMove(bestMove, isHuman = false)
            }
        }
    }

    fun undoPlayMove() {
        engineMoveJob?.cancel()
        val state = _playState.value
        if (state.positionHistory.size <= 1) return

        // Undo two plies if it's player's turn so player can replay their move, otherwise one ply
        val stepsBack = if (state.position.sideToMove == state.playerColor && state.positionHistory.size >= 3) 2 else 1
        val newHistory = state.positionHistory.dropLast(stepsBack)
        val newSans = state.sanMoves.dropLast(stepsBack)
        val newUcis = state.uciMoves.dropLast(stepsBack)
        val newPos = newHistory.last()

        _playState.update {
            it.copy(
                position = newPos,
                positionHistory = newHistory,
                sanMoves = newSans,
                uciMoves = newUcis,
                selectedSquare = null,
                legalTargets = emptyList(),
                lastMove = null,
                engineThinking = false,
                status = newPos.gameStatus(newHistory.map { p -> p.positionKey() }),
                outcomeMessage = null,
                showHintArrow = false
            )
        }
        triggerPlayEval(newPos)
    }

    fun togglePlayBoardFlip() {
        _playState.update { it.copy(flipped = !it.flipped) }
    }

    fun togglePlayLiveEval() {
        _playState.update { it.copy(showLiveEval = !it.showLiveEval) }
        if (_playState.value.showLiveEval) {
            triggerPlayEval(_playState.value.position)
        }
    }

    fun requestPlayHint() {
        _playState.update { it.copy(showHintArrow = true) }
        triggerPlayEval(_playState.value.position)
    }

    fun resignCurrentGame() {
        engineMoveJob?.cancel()
        val state = _playState.value
        if (state.status.isTerminal || state.outcomeMessage != null) return
        _playState.update {
            it.copy(
                engineThinking = false,
                outcomeMessage = "استسلمت — فاز المحرك بالمباراة."
            )
        }
        if (isCloudSignedIn) {
            viewModelScope.launch { repository?.recordGameOutcome(won = false) }
        }
    }

    fun saveCurrentPlayGameToCloud(customTitle: String? = null) {
        if (!isCloudSignedIn) {
            showMessage("سجّل دخولك بحساب Google لحفظ المباريات في السحابة")
            return
        }
        val state = _playState.value
        if (state.savingToCloud) return
        viewModelScope.launch {
            _playState.update { it.copy(savingToCloud = true) }
            val profileName = (profileState.value as? CloudUiState.Success)?.data?.displayName ?: "أنت"
            val engineName = "Stockfish (${state.difficulty.titleAr})"
            val whiteName = if (state.playerColor == PieceColor.WHITE) profileName else engineName
            val blackName = if (state.playerColor == PieceColor.BLACK) profileName else engineName
            val resultCode = when {
                state.status == GameStatus.CHECKMATE ->
                    if (state.position.sideToMove == PieceColor.BLACK) "WHITE_WIN" else "BLACK_WIN"
                state.status.isTerminal -> "DRAW"
                state.outcomeMessage != null ->
                    if (state.playerColor == PieceColor.WHITE) "BLACK_WIN" else "WHITE_WIN"
                else -> "IN_PROGRESS"
            }
            val title = customTitle?.takeIf { it.isNotBlank() }
                ?: "مباراة ضد ${state.difficulty.titleAr} (${state.sanMoves.size} نقلة)"

            val res = repository!!.saveGameToCloud(
                title = title,
                whitePlayer = whiteName,
                blackPlayer = blackName,
                result = resultCode,
                difficultyLevel = state.difficulty.levelNumber,
                pgnMoves = state.sanMoves,
                finalFen = state.position.toFen()
            )
            _playState.update { it.copy(savingToCloud = false) }
            if (res.isSuccess) showMessage("تم حفظ المباراة في السحابة بنجاح")
            else showMessage("تعذّر حفظ المباراة: ${res.exceptionOrNull()?.localizedMessage ?: "خطأ غير معروف"}")
        }
    }

    private fun triggerPlayEval(pos: ChessPosition) {
        playEvalJob?.cancel()
        playEvalJob = viewModelScope.launch {
            _playState.update { it.copy(evaluation = it.evaluation.copy(isLoading = true)) }
            val quickLocal = LocalSearchEngine.analyzePosition(pos, depth = 2)
            _playState.update { it.copy(evaluation = quickLocal.copy(isLoading = true)) }
            val deep = analyzer.evaluate(pos, depth = _engineDepth.value)
            _playState.update { it.copy(evaluation = deep.copy(isLoading = false)) }
        }
    }

    private fun startClockTicker() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val state = _playState.value
                if (state.timeControl == TimeControl.UNLIMITED ||
                    state.status.isTerminal ||
                    state.outcomeMessage != null ||
                    state.sanMoves.isEmpty()
                ) continue

                if (state.position.sideToMove == PieceColor.WHITE) {
                    val next = (state.whiteClockSeconds - 1).coerceAtLeast(0)
                    val timeoutMsg = if (next == 0) "انتهى وقت الأبيض — فاز الأسود بالوقت!" else null
                    _playState.update {
                        it.copy(whiteClockSeconds = next, outcomeMessage = timeoutMsg ?: it.outcomeMessage)
                    }
                } else {
                    val next = (state.blackClockSeconds - 1).coerceAtLeast(0)
                    val timeoutMsg = if (next == 0) "انتهى وقت الأسود — فاز الأبيض بالوقت!" else null
                    _playState.update {
                        it.copy(blackClockSeconds = next, outcomeMessage = timeoutMsg ?: it.outcomeMessage)
                    }
                }
            }
        }
    }

    // ==================== ANALYSIS BOARD ====================

    fun openCurrentPlayGameInAnalyzer() {
        val play = _playState.value
        loadSanMovesIntoAnalyzer(
            title = "تحليل المباراة الجارية",
            sanMoves = play.sanMoves
        )
    }

    fun loadSavedGameIntoAnalyzer(game: SavedGame) {
        if (game.pgnMoves.isNotEmpty()) {
            loadSanMovesIntoAnalyzer(title = game.title, sanMoves = game.pgnMoves)
        } else {
            loadFenIntoAnalyzer(game.finalFen, title = game.title)
        }
    }

    fun loadOpeningIntoAnalyzer(opening: ChessOpening) {
        loadSanMovesIntoAnalyzer(title = "${opening.eco} — ${opening.nameAr}", sanMoves = opening.movesSan)
    }

    fun loadTrapIntoAnalyzer(trap: ChessTrap) {
        loadSanMovesIntoAnalyzer(title = "فخ: ${trap.nameAr}", sanMoves = trap.movesSan)
    }

    fun practiceTrap(trap: ChessTrap) {
        startNewGame(playerColor = trap.forSide, initialSanMoves = trap.movesSan)
    }

    fun applyBestMoveInAnalysis() {
        val state = _analysisState.value
        val uci = state.evaluation.bestMoveUci ?: return
        val applied = state.currentPosition.applyUci(uci) ?: return
        executeAnalysisMove(applied.first)
    }

    fun loadFenIntoAnalyzer(fen: String, title: String = "وضعية مخصصة") {
        val parsed = ChessPosition.fromFen(fen)
        if (parsed == null) {
            showMessage("صيغة FEN غير صالحة")
            return
        }
        val evalCp = LocalSearchEngine.evaluateStaticWhite(parsed)
        _analysisState.value = AnalysisUiState(
            positions = listOf(parsed),
            moves = emptyList(),
            evalHistoryCp = listOf(evalCp),
            currentIndex = 0,
            loadedTitle = title
        )
        triggerAnalysisEval(parsed)
    }

    fun loadSanMovesIntoAnalyzer(title: String, sanMoves: List<String>) {
        var pos = ChessPosition.initial()
        val positions = mutableListOf(pos)
        val moves = mutableListOf<AnalyzedMove>()
        val evalHistory = mutableListOf(LocalSearchEngine.evaluateStaticWhite(pos))

        for (san in sanMoves) {
            val prevEval = evalHistory.last()
            val mover = pos.sideToMove
            val moveNum = pos.fullMoveNumber
            val applied = pos.applySan(san) ?: break
            val canonicalSan = pos.moveToSan(applied.first)
            pos = applied.second
            val afterEval = LocalSearchEngine.evaluateStaticWhite(pos)
            val quality = StockfishAnalyzer.classifyMove(prevEval, afterEval, mover)
            positions.add(pos)
            evalHistory.add(afterEval)
            moves.add(
                AnalyzedMove(
                    moveNumber = moveNum,
                    color = mover,
                    san = canonicalSan,
                    uci = applied.first.toUci(),
                    fenAfter = pos.toFen(),
                    evalAfterCp = afterEval,
                    quality = quality
                )
            )
        }

        _analysisState.value = AnalysisUiState(
            positions = positions,
            moves = moves,
            evalHistoryCp = evalHistory,
            currentIndex = positions.lastIndex,
            loadedTitle = title
        )
        triggerAnalysisEval(positions.last())
    }

    fun onAnalysisSquareTap(square: Square) {
        val state = _analysisState.value
        val pos = state.currentPosition
        val selected = state.selectedSquare

        if (selected != null && square in state.legalTargets) {
            val matching = pos.legalMovesFrom(selected).filter { it.to == square }
            if (matching.any { it.promotion != null }) {
                _analysisState.update { it.copy(pendingPromotion = selected to square) }
                return
            }
            matching.firstOrNull()?.let { executeAnalysisMove(it) }
            return
        }

        val piece = pos.pieceAt(square)
        if (piece != null && piece.color == pos.sideToMove) {
            val targets = pos.legalMovesFrom(square).map { it.to }.distinct()
            _analysisState.update { it.copy(selectedSquare = square, legalTargets = targets) }
        } else {
            _analysisState.update { it.copy(selectedSquare = null, legalTargets = emptyList()) }
        }
    }

    fun onAnalysisPromotionSelected(type: PieceType) {
        val state = _analysisState.value
        val (from, to) = state.pendingPromotion ?: return
        val move = state.currentPosition.legalMovesFrom(from).firstOrNull { it.to == to && it.promotion == type }
        _analysisState.update { it.copy(pendingPromotion = null) }
        if (move != null) executeAnalysisMove(move)
    }

    fun dismissAnalysisPromotion() {
        _analysisState.update { it.copy(pendingPromotion = null) }
    }

    private fun executeAnalysisMove(move: ChessMove) {
        val state = _analysisState.value
        val pos = state.currentPosition
        val mover = pos.sideToMove
        val san = pos.moveToSan(move)
        val nextPos = pos.applyMove(move)

        val basePositions = state.positions.take(state.currentIndex + 1)
        val baseMoves = state.moves.take(state.currentIndex)
        val baseEvals = state.evalHistoryCp.take(state.currentIndex + 1)

        val prevCp = baseEvals.lastOrNull() ?: 0
        val nextCp = LocalSearchEngine.evaluateStaticWhite(nextPos)
        val quality = StockfishAnalyzer.classifyMove(prevCp, nextCp, mover)

        val analyzed = AnalyzedMove(
            moveNumber = pos.fullMoveNumber,
            color = mover,
            san = san,
            uci = move.toUci(),
            fenAfter = nextPos.toFen(),
            evalAfterCp = nextCp,
            quality = quality
        )

        _analysisState.update {
            it.copy(
                positions = basePositions + nextPos,
                moves = baseMoves + analyzed,
                evalHistoryCp = baseEvals + nextCp,
                currentIndex = basePositions.size,
                selectedSquare = null,
                legalTargets = emptyList(),
                lastMove = move
            )
        }
        triggerAnalysisEval(nextPos)
    }

    fun jumpAnalysisToIndex(index: Int) {
        val state = _analysisState.value
        val clamped = index.coerceIn(0, state.positions.lastIndex)
        _analysisState.update {
            it.copy(
                currentIndex = clamped,
                selectedSquare = null,
                legalTargets = emptyList(),
                lastMove = null
            )
        }
        triggerAnalysisEval(state.positions[clamped])
    }

    fun toggleAnalysisFlip() {
        _analysisState.update { it.copy(flipped = !it.flipped) }
    }

    fun toggleAnalysisBestArrow() {
        _analysisState.update { it.copy(showBestArrow = !it.showBestArrow) }
    }

    fun resetAnalysisBoard() {
        _analysisState.value = AnalysisUiState()
        triggerAnalysisEval(ChessPosition.initial())
    }

    fun saveAnalysisToCloud() {
        if (!isCloudSignedIn) {
            showMessage("سجّل دخولك بحساب Google لحفظ التحليل في السحابة")
            return
        }
        val state = _analysisState.value
        viewModelScope.launch {
            val res = repository!!.saveGameToCloud(
                title = state.loadedTitle,
                whitePlayer = "تحليل الأبيض",
                blackPlayer = "تحليل الأسود",
                result = "IN_PROGRESS",
                difficultyLevel = 6,
                pgnMoves = state.moves.map { it.san },
                finalFen = state.currentPosition.toFen(),
                notes = "تقييم Stockfish: ${state.evaluation.formattedScore()}"
            )
            if (res.isSuccess) showMessage("تم حفظ التحليل في السحابة")
            else showMessage("تعذّر حفظ التحليل")
        }
    }

    fun recalculateAnalysisNow() {
        triggerAnalysisEval(_analysisState.value.currentPosition, bypassCache = true)
    }

    private fun triggerAnalysisEval(pos: ChessPosition, bypassCache: Boolean = false) {
        analysisEvalJob?.cancel()
        analysisEvalJob = viewModelScope.launch {
            _analysisState.update { it.copy(evaluation = it.evaluation.copy(isLoading = true)) }
            val local = LocalSearchEngine.analyzePosition(pos, depth = 3)
            _analysisState.update { it.copy(evaluation = local.copy(isLoading = true)) }
            val sf = analyzer.evaluate(pos, depth = _engineDepth.value, bypassCache = bypassCache)
            _analysisState.update { st ->
                val updatedHistory = st.evalHistoryCp.toMutableList()
                if (st.currentIndex in updatedHistory.indices) {
                    updatedHistory[st.currentIndex] = sf.centipawns.coerceIn(-1200, 1200)
                }
                st.copy(evaluation = sf.copy(isLoading = false), evalHistoryCp = updatedHistory)
            }
        }
    }

    // ==================== TACTICAL PUZZLES ====================

    fun selectPuzzle(index: Int) {
        val puzzles = PuzzleCatalog.allPuzzles
        val safeIdx = index.coerceIn(0, puzzles.lastIndex)
        val puz = puzzles[safeIdx]
        val pos = ChessPosition.fromFen(puz.fen) ?: ChessPosition.initial()
        _puzzleState.value = PuzzleUiState(
            puzzleIndex = safeIdx,
            puzzle = puz,
            position = pos
        )
    }

    fun nextPuzzle() {
        val nextIdx = (_puzzleState.value.puzzleIndex + 1) % PuzzleCatalog.allPuzzles.size
        selectPuzzle(nextIdx)
    }

    fun retryCurrentPuzzle() {
        selectPuzzle(_puzzleState.value.puzzleIndex)
    }

    fun showPuzzleHint() {
        val state = _puzzleState.value
        val expectedUci = state.puzzle.solutionUci.getOrNull(state.stepIndex)
        _puzzleState.update { it.copy(showHint = true, hintArrowUci = expectedUci) }
    }

    fun onPuzzleSquareTap(square: Square) {
        val state = _puzzleState.value
        if (state.feedback == PuzzleFeedback.SOLVED) return
        val selected = state.selectedSquare

        if (selected != null && square in state.legalTargets) {
            val expectedUci = state.puzzle.solutionUci.getOrNull(state.stepIndex) ?: return
            val candidates = state.position.legalMovesFrom(selected).filter { it.to == square }
            val chosen = candidates.firstOrNull { it.toUci() == expectedUci } ?: candidates.firstOrNull() ?: return

            if (chosen.toUci() == expectedUci) {
                val afterPlayer = state.position.applyMove(chosen)
                val nextStep = state.stepIndex + 1

                if (nextStep >= state.puzzle.solutionUci.size) {
                    // Solved!
                    val currentProfile = (profileState.value as? CloudUiState.Success)?.data
                    val prevRating = currentProfile?.puzzleRating ?: 1200L
                    val prevStreak = currentProfile?.puzzleStreak ?: 0L
                    val alreadySolved = (puzzleProgressState.value as? CloudUiState.Success)
                        ?.data?.any { it.puzzleId == state.puzzle.id && it.solved } == true
                    val ratingGain = if (state.hasFailedCurrent || state.showHint) 8 else 18
                    val newRating = (prevRating + ratingGain).coerceAtMost(3500L)
                    val newStreak = prevStreak + 1L

                    _puzzleState.update {
                        it.copy(
                            position = afterPlayer,
                            stepIndex = nextStep,
                            selectedSquare = null,
                            legalTargets = emptyList(),
                            lastMove = chosen,
                            feedback = PuzzleFeedback.SOLVED,
                            hintArrowUci = null,
                            lastRatingDelta = ratingGain
                        )
                    }

                    if (isCloudSignedIn) {
                        viewModelScope.launch {
                            repository?.recordPuzzleAttempt(
                                puzzleId = state.puzzle.id,
                                solved = true,
                                elapsedSeconds = state.elapsedSeconds,
                                newRating = newRating,
                                newStreak = newStreak,
                                incrementSolvedCount = !alreadySolved
                            )
                        }
                    }
                } else {
                    // Play opponent's forced reply automatically
                    _puzzleState.update {
                        it.copy(
                            position = afterPlayer,
                            stepIndex = nextStep,
                            selectedSquare = null,
                            legalTargets = emptyList(),
                            lastMove = chosen,
                            feedback = PuzzleFeedback.CORRECT_STEP,
                            hintArrowUci = null
                        )
                    }
                    viewModelScope.launch {
                        delay(420L)
                        val replyUci = state.puzzle.solutionUci.getOrNull(nextStep) ?: return@launch
                        val appliedReply = afterPlayer.applyUci(replyUci) ?: return@launch
                        _puzzleState.update {
                            it.copy(
                                position = appliedReply.second,
                                stepIndex = nextStep + 1,
                                lastMove = appliedReply.first
                            )
                        }
                    }
                }
            } else {
                // Wrong move!
                val currentProfile = (profileState.value as? CloudUiState.Success)?.data
                val prevRating = currentProfile?.puzzleRating ?: 1200L
                val newRating = (prevRating - 10L).coerceAtLeast(400L)

                _puzzleState.update {
                    it.copy(
                        selectedSquare = null,
                        legalTargets = emptyList(),
                        feedback = PuzzleFeedback.WRONG_MOVE,
                        hasFailedCurrent = true,
                        lastRatingDelta = -10
                    )
                }
                if (isCloudSignedIn) {
                    viewModelScope.launch {
                        repository?.recordPuzzleAttempt(
                            puzzleId = state.puzzle.id,
                            solved = false,
                            elapsedSeconds = state.elapsedSeconds,
                            newRating = newRating,
                            newStreak = 0L,
                            incrementSolvedCount = false
                        )
                    }
                }
            }
            return
        }

        val tappedPiece = state.position.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == state.position.sideToMove) {
            val targets = state.position.legalMovesFrom(square).map { it.to }.distinct()
            _puzzleState.update { it.copy(selectedSquare = square, legalTargets = targets) }
        } else {
            _puzzleState.update { it.copy(selectedSquare = null, legalTargets = emptyList()) }
        }
    }

    private fun startPuzzleTimer() {
        puzzleTimerJob?.cancel()
        puzzleTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (_puzzleState.value.feedback != PuzzleFeedback.SOLVED) {
                    _puzzleState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                }
            }
        }
    }

    // ==================== OPENINGS ENCYCLOPEDIA ====================

    fun updateOpeningSearch(query: String) {
        _openingsState.update { it.copy(searchQuery = query) }
    }

    fun selectOpeningCategory(category: OpeningCategory) {
        _openingsState.update { it.copy(selectedCategory = category) }
    }

    fun openOpeningExplorer(opening: ChessOpening) {
        var pos = ChessPosition.initial()
        val positions = mutableListOf(pos)
        var lastMove: ChessMove? = null
        for (san in opening.movesSan) {
            val applied = pos.applySan(san) ?: break
            lastMove = applied.first
            pos = applied.second
            positions.add(pos)
        }
        _openingsState.update {
            it.copy(
                activeOpening = opening,
                previewPositions = positions,
                previewStep = positions.lastIndex,
                previewLastMove = lastMove
            )
        }
    }

    fun closeOpeningExplorer() {
        _openingsState.update { it.copy(activeOpening = null) }
    }

    fun setOpeningPreviewStep(step: Int) {
        val state = _openingsState.value
        val clamped = step.coerceIn(0, state.previewPositions.lastIndex)
        _openingsState.update { it.copy(previewStep = clamped, previewLastMove = null) }
    }

    fun toggleBookmarkOpening(opening: ChessOpening) {
        if (!isCloudSignedIn) {
            showMessage("سجّل دخولك بحساب Google لحفظ الافتتاحيات في السحابة")
            return
        }
        val bookmarks = (bookmarkedOpeningsState.value as? CloudUiState.Success)?.data.orEmpty()
        val isBookmarked = bookmarks.any { it.id == opening.id }
        viewModelScope.launch {
            val res = repository!!.toggleBookmarkOpening(
                openingId = opening.id,
                ecoCode = opening.eco,
                openingName = opening.nameAr,
                currentlyBookmarked = isBookmarked
            )
            if (res.isSuccess) {
                showMessage(if (isBookmarked) "تمت إزالة الافتتاح من المفضلة" else "تمت إضافة الافتتاح إلى السحابة")
            }
        }
    }

    fun saveOpeningNote(openingId: String, note: String) {
        if (!isCloudSignedIn) {
            showMessage("سجّل دخولك بحساب Google لحفظ ملاحظاتك في السحابة")
            return
        }
        viewModelScope.launch {
            val res = repository!!.updateOpeningNote(openingId, note)
            if (res.isSuccess) showMessage("تم حفظ ملاحظتك في السحابة")
        }
    }

    // ==================== CLOUD PROFILE & GAMES ====================

    fun selectBoardTheme(themeId: String) {
        _localBoardThemeId.value = themeId
        if (!isCloudSignedIn) {
            showMessage("تم تحديث سمة الرقعة محلياً")
            return
        }
        viewModelScope.launch {
            val res = repository!!.updateBoardTheme(themeId)
            if (res.isSuccess) showMessage("تم تحديث سمة الرقعة ومزامنتها")
        }
    }

    fun deleteSavedGame(gameId: String) {
        if (!isCloudSignedIn) return
        viewModelScope.launch {
            val res = repository!!.deleteSavedGame(gameId)
            if (res.isSuccess) showMessage("تم حذف المباراة من السحابة")
        }
    }

    // ==================== REAL-TIME MULTIPLAYER FRIEND ROOMS ====================

    fun createFriendRoom(onRoomCreated: (String) -> Unit = {}) {
        if (!isCloudSignedIn) {
            showMessage("سجّل دخولك بحساب Google أولاً لإنشاء غرفة واللعب مع صديق")
            return
        }
        viewModelScope.launch {
            _friendRoomState.update { it.copy(isBusy = true, errorMessage = null) }
            val displayName = (profileState.value as? CloudUiState.Success)?.data?.displayName ?: "لاعب الشطرنج"
            val res = repository!!.createMatchRoom(displayName)
            res.onSuccess { code ->
                _friendRoomState.update { it.copy(isBusy = false, myColor = PieceColor.WHITE, errorMessage = null) }
                startObservingRoom(code)
                showMessage("تم إنشاء الغرفة بنجاح! الكود: $code")
                onRoomCreated(code)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "تعذّر إنشاء الغرفة"
                _friendRoomState.update { it.copy(isBusy = false, errorMessage = msg) }
                showMessage(msg)
            }
        }
    }

    fun joinFriendRoom(rawCode: String) {
        if (!isCloudSignedIn) {
            showMessage("سجّل دخولك بحساب Google أولاً للانضمام إلى غرفة صديقك")
            return
        }
        viewModelScope.launch {
            _friendRoomState.update { it.copy(isBusy = true, errorMessage = null) }
            val displayName = (profileState.value as? CloudUiState.Success)?.data?.displayName ?: "صديق الشطرنج"
            val res = repository!!.joinMatchRoom(rawCode, displayName)
            res.onSuccess { code ->
                _friendRoomState.update { it.copy(isBusy = false, errorMessage = null) }
                startObservingRoom(code)
                showMessage("تم الانضمام للغرفة $code بنجاح!")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "تعذّر الانضمام للغرفة"
                _friendRoomState.update { it.copy(isBusy = false, errorMessage = msg) }
                showMessage(msg)
            }
        }
    }

    private fun startObservingRoom(roomCode: String) {
        if (!isCloudSignedIn) return
        roomObserverJob?.cancel()
        roomObserverJob = viewModelScope.launch {
            repository!!.observeMatchRoom(roomCode)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing match room $roomCode", root)
                    _friendRoomState.update {
                        it.copy(errorMessage = root.message ?: "انقطع الاتصال بالغرفة")
                    }
                }
                .collect { room ->
                    if (room == null) {
                        _friendRoomState.update {
                            it.copy(
                                activeRoom = null,
                                errorMessage = "تم إغلاق الغرفة من قِبل المضيف."
                            )
                        }
                        return@collect
                    }
                    val parsedPos = ChessPosition.fromFen(room.currentFen) ?: ChessPosition.initial()
                    val myColor = if (room.hostUid == currentUserId) PieceColor.WHITE else PieceColor.BLACK
                    val lastUci = room.lastMoveUci
                    val lastMoveHighlight = if (!lastUci.isNullOrBlank() && lastUci.length >= 4) {
                        val fromSq = Square.fromAlgebraic(lastUci.substring(0, 2))
                        val toSq = Square.fromAlgebraic(lastUci.substring(2, 4))
                        if (fromSq != null && toSq != null) ChessMove(fromSq, toSq) else null
                    } else null

                    _friendRoomState.update { st ->
                        st.copy(
                            activeRoom = room,
                            position = parsedPos,
                            myColor = myColor,
                            lastMove = lastMoveHighlight,
                            selectedSquare = null,
                            legalTargets = emptyList(),
                            pendingPromotion = null,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun onFriendBoardSquareTap(square: Square) {
        val state = _friendRoomState.value
        val room = state.activeRoom ?: return
        if (room.status != "PLAYING" || state.isBusy) return

        val turnColor = if (room.turnColor == "WHITE") PieceColor.WHITE else PieceColor.BLACK
        if (turnColor != state.myColor || state.position.sideToMove != state.myColor) return

        val selected = state.selectedSquare
        if (selected != null && square in state.legalTargets) {
            val matching = state.position.legalMovesFrom(selected).filter { it.to == square }
            if (matching.any { it.promotion != null }) {
                _friendRoomState.update { it.copy(pendingPromotion = selected to square) }
                return
            }
            matching.firstOrNull()?.let { submitFriendMove(it) }
            return
        }

        val tappedPiece = state.position.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == state.myColor) {
            val targets = state.position.legalMovesFrom(square).map { it.to }.distinct()
            _friendRoomState.update { it.copy(selectedSquare = square, legalTargets = targets) }
        } else {
            _friendRoomState.update { it.copy(selectedSquare = null, legalTargets = emptyList()) }
        }
    }

    fun onFriendPromotionSelected(type: PieceType) {
        val state = _friendRoomState.value
        val (from, to) = state.pendingPromotion ?: return
        val move = state.position.legalMovesFrom(from).firstOrNull { it.to == to && it.promotion == type }
        _friendRoomState.update { it.copy(pendingPromotion = null) }
        if (move != null) submitFriendMove(move)
    }

    fun dismissFriendPromotion() {
        _friendRoomState.update { it.copy(pendingPromotion = null) }
    }

    private fun submitFriendMove(move: ChessMove) {
        if (!isCloudSignedIn) return
        val state = _friendRoomState.value
        val room = state.activeRoom ?: return
        val moverColor = state.position.sideToMove
        val san = state.position.moveToSan(move)
        val uci = move.toUci()
        val nextPos = state.position.applyMove(move)
        val gameStatus = nextPos.gameStatus()

        val nextStatus = when {
            gameStatus == GameStatus.CHECKMATE ->
                if (moverColor == PieceColor.WHITE) "WHITE_WIN" else "BLACK_WIN"
            gameStatus.isTerminal -> "DRAW"
            else -> "PLAYING"
        }
        val winnerUid = when (nextStatus) {
            "WHITE_WIN" -> room.hostUid
            "BLACK_WIN" -> room.guestUid
            else -> null
        }
        val nextTurn = if (nextPos.sideToMove == PieceColor.WHITE) "WHITE" else "BLACK"

        viewModelScope.launch {
            _friendRoomState.update { it.copy(isBusy = true, selectedSquare = null, legalTargets = emptyList()) }
            val res = repository!!.submitMatchRoomMove(
                roomCode = room.roomCode,
                nextFen = nextPos.toFen(),
                nextPgnMoves = room.pgnMoves + san,
                nextUciMoves = room.uciMoves + uci,
                lastMoveUci = uci,
                nextTurnColor = nextTurn,
                nextStatus = nextStatus,
                winnerUid = winnerUid
            )
            _friendRoomState.update { it.copy(isBusy = false) }
            if (res.isFailure) {
                showMessage("تعذّر إرسال النقلة: ${res.exceptionOrNull()?.localizedMessage ?: "خطأ"}")
            }
        }
    }

    fun resignFriendMatch() {
        if (!isCloudSignedIn) return
        val room = _friendRoomState.value.activeRoom ?: return
        viewModelScope.launch {
            _friendRoomState.update { it.copy(isBusy = true) }
            val res = repository!!.resignOrCloseMatchRoom(room)
            _friendRoomState.update { it.copy(isBusy = false) }
            if (res.isSuccess) {
                if (room.status == "WAITING") {
                    leaveFriendRoom()
                    showMessage("تم إلغاء الغرفة")
                } else {
                    showMessage("تم إنهاء المباراة بالاستسلام")
                }
            }
        }
    }

    fun leaveFriendRoom() {
        roomObserverJob?.cancel()
        roomObserverJob = null
        _friendRoomState.value = FriendRoomUiState()
    }

    companion object {
        private const val TAG = "ChessPlatformVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
