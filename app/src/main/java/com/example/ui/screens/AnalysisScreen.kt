package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.MoveQuality
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.components.AdvantageChart
import com.example.ui.components.ChessBoardView
import com.example.ui.components.PromotionPickerDialog
import com.example.ui.components.StockfishEvalBar
import com.example.ui.theme.BoardColors
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TournamentJade
import com.example.viewmodel.AnalysisUiState

@Composable
fun AnalysisScreen(
    state: AnalysisUiState,
    boardColors: BoardColors,
    onSquareTap: (Square) -> Unit,
    onPromotionSelected: (PieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onFlip: () -> Unit,
    onToggleArrow: () -> Unit,
    onReset: () -> Unit,
    onLoadFen: (String) -> Unit,
    onSaveToCloud: () -> Unit,
    embedded: Boolean = false
) {
    val clipboard = LocalClipboardManager.current
    var showFenDialog by remember { mutableStateOf(false) }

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
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "استوديو تحليل Stockfish",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = state.loadedTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { showFenDialog = true },
                        modifier = Modifier.size(48.dp).testTag("load_fen_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "إدخال FEN", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = onSaveToCloud,
                        modifier = Modifier.size(48.dp).testTag("save_analysis_cloud_button")
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = "حفظ التحليل", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.size(48.dp).testTag("reset_analysis_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "إعادة تعيين اللوحة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Stockfish Live Eval Bar + PV Line
            StockfishEvalBar(evaluation = state.evaluation)

            if (state.evaluation.pvSan.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "التفريع الأمثل:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = state.evaluation.pvSan.joinToString(" "),
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            // Interactive Analysis Board
            ChessBoardView(
                position = state.currentPosition,
                boardColors = boardColors,
                flipped = state.flipped,
                selectedSquare = state.selectedSquare,
                legalTargets = state.legalTargets,
                lastMove = state.lastMove,
                bestMoveUci = if (state.showBestArrow) state.evaluation.bestMoveUci else null,
                onSquareTap = onSquareTap,
                modifier = Modifier.fillMaxWidth()
            )

            // Playback Navigation Controls (LTR for chronological arrows)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onJumpToIndex(0) },
                        enabled = state.currentIndex > 0,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.FastRewind, contentDescription = "البداية")
                    }
                    IconButton(
                        onClick = { onJumpToIndex(state.currentIndex - 1) },
                        enabled = state.currentIndex > 0,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "النقلة السابقة")
                    }
                    IconButton(
                        onClick = { onJumpToIndex(state.currentIndex + 1) },
                        enabled = state.currentIndex < state.positions.lastIndex,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "النقلة التالية")
                    }
                    IconButton(
                        onClick = { onJumpToIndex(state.positions.lastIndex) },
                        enabled = state.currentIndex < state.positions.lastIndex,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.FastForward, contentDescription = "النهاية")
                    }
                    IconButton(
                        onClick = onToggleArrow,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Filled.NorthEast,
                            contentDescription = "سهم أفضل نقلة",
                            tint = if (state.showBestArrow) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onFlip,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.SwapVert, contentDescription = "قلب الرقعة")
                    }
                }
            }

            // Advantage Trend Chart
            if (state.evalHistoryCp.size >= 2) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "مخطط الأفضلية عبر المباراة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdvantageChart(
                        evalHistoryCp = state.evalHistoryCp,
                        currentIndex = state.currentIndex
                    )
                }
            }

            // Clickable Move List with Quality Badges
            if (state.moves.isNotEmpty()) {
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
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.moves.forEachIndexed { idx, move ->
                                val posIdx = idx + 1
                                val isCurrent = state.currentIndex == posIdx
                                val qualityColor = when (move.quality) {
                                    MoveQuality.BRILLIANT -> TournamentJade
                                    MoveQuality.BEST -> ChampagneGold
                                    MoveQuality.GOOD -> Color(0xFF9AB2A7)
                                    MoveQuality.INACCURACY -> Color(0xFFE5A446)
                                    MoveQuality.MISTAKE -> Color(0xFFE67E45)
                                    MoveQuality.BLUNDER -> CrimsonCheck
                                    null -> Color.Transparent
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable { onJumpToIndex(posIdx) }
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (idx % 2 == 0) "${move.moveNumber}. ${move.san}" else move.san,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    move.quality?.let { q ->
                                        Text(
                                            text = q.symbol,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = qualityColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // FEN Bar with copy
            val currentFen = state.currentPosition.toFen()
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = currentFen,
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(currentFen)) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = "نسخ FEN",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    state.pendingPromotion?.let {
        PromotionPickerDialog(
            color = state.currentPosition.sideToMove,
            onSelect = onPromotionSelected,
            onDismiss = onDismissPromotion
        )
    }

    if (showFenDialog) {
        var fenInput by remember { mutableStateOf(state.currentPosition.toFen()) }
        AlertDialog(
            onDismissRequest = { showFenDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("تحميل وضعية FEN") },
            text = {
                OutlinedTextField(
                    value = fenInput,
                    onValueChange = { fenInput = it },
                    label = { Text("نص FEN") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onLoadFen(fenInput)
                    showFenDialog = false
                }) {
                    Text("تحميل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFenDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
