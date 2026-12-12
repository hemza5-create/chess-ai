package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.DifficultyLevel
import com.example.chess.PieceColor
import com.example.chess.TimeControl
import com.example.ui.components.ChessBoardView
import com.example.ui.components.PromotionPickerDialog
import com.example.ui.components.StockfishEvalBar
import com.example.ui.theme.BoardColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.PlayUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(
    state: PlayUiState,
    playerName: String,
    boardColors: BoardColors,
    onSquareTap: (com.example.chess.Square) -> Unit,
    onPromotionSelected: (com.example.chess.PieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    onStartNewGame: (DifficultyLevel, PieceColor, TimeControl) -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onToggleLiveEval: () -> Unit,
    onResign: () -> Unit,
    onSaveToCloud: () -> Unit,
    onOpenInAnalyzer: () -> Unit,
    embedded: Boolean = false
) {
    var showSetupSheet by remember { mutableStateOf(false) }

    val containerModifier = if (embedded) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    }

    Column(
        modifier = containerModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "رُقعة الشطرنج",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "المستوى ${state.difficulty.levelNumber}: ${state.difficulty.titleAr} (${state.difficulty.eloLabel} Elo)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onToggleLiveEval,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .testTag("toggle_live_eval_button")
                    ) {
                        Icon(
                            imageVector = if (state.showLiveEval) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "إظهار أو إخفاء شريط التقييم",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = { showSetupSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("new_game_setup_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مباراة جديدة")
                    }
                }
            }

            // Live Stockfish Evaluation Bar
            if (state.showLiveEval) {
                StockfishEvalBar(evaluation = state.evaluation)
            }

            // Outcome Banner
            state.outcomeMessage?.let { outcome ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = outcome,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenInAnalyzer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("analyze_finished_game_button")
                            ) {
                                Text("تحليل Stockfish")
                            }
                            OutlinedButton(
                                onClick = { showSetupSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("مباراة أخرى")
                            }
                        }
                    }
                }
            }

            // Top player strip (opponent)
            val topIsWhite = state.flipped
            val topName = if (topIsWhite == (state.playerColor == PieceColor.WHITE)) playerName
            else "Stockfish • ${state.difficulty.titleAr}"
            val topClock = if (topIsWhite) state.whiteClockSeconds else state.blackClockSeconds
            val topIsEngine = topIsWhite != (state.playerColor == PieceColor.WHITE)

            PlayerInfoBanner(
                name = topName,
                subtitle = if (topIsEngine) "Elo ${state.difficulty.eloLabel}" else "أنت",
                isEngine = topIsEngine,
                isThinking = topIsEngine && state.engineThinking,
                isActiveTurn = state.position.sideToMove == (if (topIsWhite) PieceColor.WHITE else PieceColor.BLACK),
                clockSeconds = if (state.timeControl == TimeControl.UNLIMITED) null else topClock
            )

            // Interactive Chessboard
            ChessBoardView(
                position = state.position,
                boardColors = boardColors,
                flipped = state.flipped,
                selectedSquare = state.selectedSquare,
                legalTargets = state.legalTargets,
                lastMove = state.lastMove,
                bestMoveUci = if (state.showHintArrow) state.evaluation.bestMoveUci else null,
                interactive = !state.engineThinking && state.outcomeMessage == null,
                onSquareTap = onSquareTap,
                modifier = Modifier.fillMaxWidth()
            )

            // Bottom player strip (human by default)
            val bottomIsWhite = !state.flipped
            val bottomName = if (bottomIsWhite == (state.playerColor == PieceColor.WHITE)) playerName
            else "Stockfish • ${state.difficulty.titleAr}"
            val bottomClock = if (bottomIsWhite) state.whiteClockSeconds else state.blackClockSeconds
            val bottomIsEngine = bottomIsWhite != (state.playerColor == PieceColor.WHITE)

            PlayerInfoBanner(
                name = bottomName,
                subtitle = if (bottomIsEngine) "Elo ${state.difficulty.eloLabel}" else state.status.labelAr,
                isEngine = bottomIsEngine,
                isThinking = bottomIsEngine && state.engineThinking,
                isActiveTurn = state.position.sideToMove == (if (bottomIsWhite) PieceColor.WHITE else PieceColor.BLACK),
                clockSeconds = if (state.timeControl == TimeControl.UNLIMITED) null else bottomClock
            )

            // Algebraic move strip (LTR)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.sanMoves.isEmpty()) {
                            Text(
                                text = "1. ...",
                                fontFamily = MonoFontFamily,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.sanMoves.chunked(2).forEachIndexed { idx, pair ->
                                val moveText = if (pair.size == 2) "${idx + 1}. ${pair[0]} ${pair[1]}"
                                else "${idx + 1}. ${pair[0]}"
                                Text(
                                    text = moveText,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 13.sp,
                                    color = if (idx == (state.sanMoves.size - 1) / 2) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Quick Action Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionIconTile(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    label = "تراجع",
                    enabled = state.sanMoves.isNotEmpty() && !state.engineThinking,
                    onClick = onUndo,
                    modifier = Modifier.weight(1f).testTag("play_undo_button")
                )
                ActionIconTile(
                    icon = Icons.Filled.Lightbulb,
                    label = "تلميح",
                    enabled = state.outcomeMessage == null && !state.engineThinking,
                    onClick = onHint,
                    modifier = Modifier.weight(1f).testTag("play_hint_button")
                )
                ActionIconTile(
                    icon = Icons.Filled.SwapVert,
                    label = "قلب",
                    enabled = true,
                    onClick = onFlip,
                    modifier = Modifier.weight(1f).testTag("play_flip_button")
                )
                ActionIconTile(
                    icon = Icons.Filled.Analytics,
                    label = "تحليل",
                    enabled = true,
                    onClick = onOpenInAnalyzer,
                    modifier = Modifier.weight(1f).testTag("play_analyze_button")
                )
                ActionIconTile(
                    icon = Icons.Filled.CloudUpload,
                    label = if (state.savingToCloud) "حفظ..." else "سحابة",
                    enabled = !state.savingToCloud && state.sanMoves.isNotEmpty(),
                    onClick = onSaveToCloud,
                    modifier = Modifier.weight(1f).testTag("play_save_cloud_button")
                )
                ActionIconTile(
                    icon = Icons.Filled.Flag,
                    label = "استسلام",
                    enabled = state.outcomeMessage == null && state.sanMoves.isNotEmpty(),
                    onClick = onResign,
                    modifier = Modifier.weight(1f).testTag("play_resign_button")
                )
            }
        }
    }

    // Promotion dialog
    state.pendingPromotion?.let {
        PromotionPickerDialog(
            color = state.playerColor,
            onSelect = onPromotionSelected,
            onDismiss = onDismissPromotion
        )
    }

    // New Match Configuration Bottom Sheet
    if (showSetupSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var pickedLevel by remember { mutableStateOf(state.difficulty) }
        var pickedColor by remember { mutableStateOf(state.playerColor) }
        var pickedTime by remember { mutableStateOf(state.timeControl) }

        ModalBottomSheet(
            onDismissRequest = { showSetupSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "إعداد مباراة جديدة",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "اختر مستوى المحرك المتدرج",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DifficultyLevel.entries.forEach { level ->
                        val selected = pickedLevel == level
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { pickedLevel = level }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${level.levelNumber}. ${level.titleAr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = level.descriptionAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "${level.eloLabel} Elo",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "اختر لونك",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = pickedColor == PieceColor.WHITE,
                        onClick = { pickedColor = PieceColor.WHITE },
                        label = { Text("الأبيض (يبدأ أولاً)") }
                    )
                    FilterChip(
                        selected = pickedColor == PieceColor.BLACK,
                        onClick = { pickedColor = PieceColor.BLACK },
                        label = { Text("الأسود") }
                    )
                }

                Text(
                    text = "نظام الوقت",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeControl.entries.forEach { tc ->
                        FilterChip(
                            selected = pickedTime == tc,
                            onClick = { pickedTime = tc },
                            label = { Text(tc.titleAr) }
                        )
                    }
                }

                Button(
                    onClick = {
                        onStartNewGame(pickedLevel, pickedColor, pickedTime)
                        showSetupSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_start_game_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ابدأ المباراة الآن", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PlayerInfoBanner(
    name: String,
    subtitle: String,
    isEngine: Boolean,
    isThinking: Boolean,
    isActiveTurn: Boolean,
    clockSeconds: Int?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isActiveTurn) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(
                width = if (isActiveTurn) 1.dp else 0.5.dp,
                color = if (isActiveTurn) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isEngine) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Icon(
                        imageVector = if (isEngine) Icons.Filled.Memory else Icons.Filled.Person,
                        contentDescription = null,
                        tint = if (isEngine) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isThinking) "يفكّر المحرك..." else subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        clockSeconds?.let { sec ->
            val mins = sec / 60
            val rem = sec % 60
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isActiveTurn) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Text(
                    text = String.format(java.util.Locale.US, "%02d:%02d", mins, rem),
                    fontFamily = MonoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActiveTurn) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionIconTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (enabled) MaterialTheme.colorScheme.surfaceContainer
                else MaterialTheme.colorScheme.surfaceContainerLowest
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            maxLines = 1
        )
    }
}
