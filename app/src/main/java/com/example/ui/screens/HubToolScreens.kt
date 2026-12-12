package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.chess.ChessCoachEngine
import com.example.chess.ChessPosition
import com.example.chess.ChessTrap
import com.example.chess.ChessTrapsCatalog
import com.example.chess.PieceColor
import com.example.chess.PuzzleCatalog
import com.example.chess.Square
import com.example.data.PuzzleProgress
import com.example.ui.components.ChessBoardView
import com.example.ui.components.StockfishEvalBar
import com.example.ui.theme.BoardColors
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CloudMint
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassPillDark
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AnalysisUiState
import com.example.viewmodel.PuzzleFeedback
import com.example.viewmodel.PuzzleUiState
import kotlin.math.roundToInt

/**
 * 1. SMART COACH SECTION ("المدرب")
 * Live Stockfish strategic coach with real-time positional breakdown + Opening Encyclopedia trigger.
 */
@Composable
fun CoachSectionView(
    analysisState: AnalysisUiState,
    boardColors: BoardColors,
    onSquareTap: (Square) -> Unit,
    onApplyBestMove: () -> Unit,
    onReset: () -> Unit,
    onOpenOpeningsEncyclopedia: () -> Unit
) {
    val report = remember(analysisState.currentPosition, analysisState.evaluation) {
        ChessCoachEngine.generateReport(analysisState.currentPosition, analysisState.evaluation)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Coach Header + Openings Encyclopedia Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "المدرب الذكي (Stockfish)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "حرّك أي قطعة ليحلّل المدرب خطتك ويقترح البديل الأدق",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onOpenOpeningsEncyclopedia,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(44.dp).testTag("coach_openings_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("الافتتاحيات")
            }
        }

        StockfishEvalBar(evaluation = analysisState.evaluation)

        ChessBoardView(
            position = analysisState.currentPosition,
            boardColors = boardColors,
            flipped = analysisState.flipped,
            selectedSquare = analysisState.selectedSquare,
            legalTargets = analysisState.legalTargets,
            lastMove = analysisState.lastMove,
            bestMoveUci = analysisState.evaluation.bestMoveUci,
            onSquareTap = onSquareTap,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onApplyBestMove,
                enabled = analysisState.evaluation.bestMoveUci != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp).testTag("coach_apply_best_move")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("نفّذ توصية المدرب")
            }
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(46.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("إعادة")
            }
        }

        // Coach Diagnostic Cards
        CoachDiagnosticCard(Icons.Filled.Psychology, "قراءة الموقف", report.headlineAr, ElectricCyan)
        CoachDiagnosticCard(Icons.Filled.TipsAndUpdates, "توصية المدرب الفورية", report.recommendationAr, CloudMint)
        CoachDiagnosticCard(Icons.Filled.Shield, "أمان الملك والتطوير", "${report.kingSafetyAr}\n${report.developmentAr}", BurnishedGold)
        CoachDiagnosticCard(Icons.Filled.Bolt, "تنبيه تكتيكي", report.tacticalAlertAr, ElectricCyan)
    }
}

@Composable
private fun CoachDiagnosticCard(
    icon: ImageVector,
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCardBg)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = accent)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * 2. CHESS TRAPS SECTION ("أفخاخ الشطرنج")
 * Interactive step-through explorer of 8 famous lethal chess opening traps.
 */
@Composable
fun TrapsSectionView(
    boardColors: BoardColors,
    onAnalyzeTrap: (ChessTrap) -> Unit,
    onPracticeTrap: (ChessTrap) -> Unit
) {
    var selectedTrap by remember { mutableStateOf(ChessTrapsCatalog.allTraps.first()) }
    var stepIndex by remember(selectedTrap.id) { mutableIntStateOf(0) }

    val trapPositions = remember(selectedTrap.id) {
        var pos = ChessPosition.initial()
        val list = mutableListOf(pos)
        for (san in selectedTrap.movesSan) {
            val applied = pos.applySan(san) ?: break
            pos = applied.second
            list.add(pos)
        }
        list
    }
    val safeStep = stepIndex.coerceIn(0, trapPositions.lastIndex)
    val activePos = trapPositions[safeStep]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "أفخاخ الشطرنج القاتلة",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Horizontal trap selector pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChessTrapsCatalog.allTraps.forEach { trap ->
                FilterChip(
                    selected = trap.id == selectedTrap.id,
                    onClick = { selectedTrap = trap },
                    label = { Text(trap.nameAr) }
                )
            }
        }

        // Selected Trap Details Header
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassCardBg,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedTrap.nameAr, style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                    Text(
                        text = "${selectedTrap.openingAr} • ${selectedTrap.nameEn}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (selectedTrap.forSide == PieceColor.WHITE) "فخ للأبيض" else "فخ للأسود",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        ChessBoardView(
            position = activePos,
            boardColors = boardColors,
            flipped = selectedTrap.forSide == PieceColor.BLACK,
            interactive = false,
            modifier = Modifier.fillMaxWidth()
        )

        // Step-through bar (LTR)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (safeStep > 0) stepIndex = safeStep - 1 },
                    enabled = safeStep > 0,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "السابق")
                }

                Text(
                    text = if (safeStep == 0) "بداية الفخ"
                    else "النقلة $safeStep / ${selectedTrap.movesSan.size}: ${selectedTrap.movesSan[safeStep - 1]}",
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )

                IconButton(
                    onClick = { if (safeStep < trapPositions.lastIndex) stepIndex = safeStep + 1 },
                    enabled = safeStep < trapPositions.lastIndex,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "التالي")
                }
            }
        }

        CoachDiagnosticCard(Icons.Filled.TipsAndUpdates, "كيف تنصب الفخ؟", selectedTrap.setupExplanationAr, BurnishedGold)
        CoachDiagnosticCard(Icons.Filled.Warning, "كيف تتفاداه وتبطله؟", selectedTrap.refutationAr, CloudMint)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onAnalyzeTrap(selectedTrap) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("analyze_trap_button")
            ) {
                Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تحليل بـ Stockfish")
            }
            FilledTonalButton(
                onClick = { onPracticeTrap(selectedTrap) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("جرّبه باللعب")
            }
        }
    }
}

/**
 * 3. TACTICS TRAINER SECTION ("تكتيك")
 * Filters & drills tactical motifs (Fork, Pin/Skewer, Queen Sacrifice, Back Rank, Mate in 2).
 */
@Composable
fun TacticsSectionView(
    puzzleState: PuzzleUiState,
    solvedProgress: List<PuzzleProgress>,
    boardColors: BoardColors,
    onSquareTap: (Square) -> Unit,
    onSelectPuzzleIndex: (Int) -> Unit,
    onShowHint: () -> Unit,
    onRetry: () -> Unit
) {
    val themes = remember {
        listOf("الكل") + PuzzleCatalog.allPuzzles.map { it.themeAr }.distinct()
    }
    var selectedTheme by remember { mutableStateOf("الكل") }
    val solvedIds = solvedProgress.filter { it.solved }.map { it.puzzleId }.toSet()

    val matchingIndices = remember(selectedTheme) {
        PuzzleCatalog.allPuzzles.indices.filter { idx ->
            selectedTheme == "الكل" || PuzzleCatalog.allPuzzles[idx].themeAr == selectedTheme
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "تدريب التكتيكات حسب النمط",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Motif filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            themes.forEach { theme ->
                FilterChip(
                    selected = selectedTheme == theme,
                    onClick = {
                        selectedTheme = theme
                        val firstMatch = PuzzleCatalog.allPuzzles.indexOfFirst {
                            theme == "الكل" || it.themeAr == theme
                        }
                        if (firstMatch >= 0) onSelectPuzzleIndex(firstMatch)
                    },
                    label = { Text(theme) }
                )
            }
        }

        // Exercises in this motif
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            matchingIndices.forEach { idx ->
                val puz = PuzzleCatalog.allPuzzles[idx]
                val isCurrent = puzzleState.puzzleIndex == idx
                val isSolved = puz.id in solvedIds
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else GlassCardBg,
                    modifier = Modifier
                        .border(1.dp, if (isCurrent) ElectricCyan else GlassBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectPuzzleIndex(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isSolved) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CloudMint, modifier = Modifier.size(14.dp))
                        }
                        Text(puz.titleAr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        ChessBoardView(
            position = puzzleState.position,
            boardColors = boardColors,
            selectedSquare = puzzleState.selectedSquare,
            legalTargets = puzzleState.legalTargets,
            lastMove = puzzleState.lastMove,
            bestMoveUci = puzzleState.hintArrowUci,
            interactive = puzzleState.feedback != PuzzleFeedback.SOLVED,
            onSquareTap = onSquareTap,
            modifier = Modifier.fillMaxWidth()
        )

        if (puzzleState.feedback == PuzzleFeedback.SOLVED) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ممتاز! أتقنت التكتيك بنجاح — اختر التمرين التالي من القائمة.",
                    style = MaterialTheme.typography.titleSmall,
                    color = CloudMint,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else if (puzzleState.feedback == PuzzleFeedback.WRONG_MOVE) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "حاول مجدداً! فكّر في التهديدات الإجبارية (كش، أخذ، تهديد).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (puzzleState.showHint) {
            CoachDiagnosticCard(Icons.Filled.Lightbulb, "إرشاد التكتيك", puzzleState.puzzle.hintAr, BurnishedGold)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onShowHint,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تلميح")
            }
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إعادة")
            }
        }
    }
}

/**
 * 4. BEST MOVE FINDER SECTION ("أفضل نقلة")
 * Dedicated Stockfish instant best-move calculator with custom depth slider & FEN loader.
 */
@Composable
fun BestMoveSectionView(
    analysisState: AnalysisUiState,
    engineDepth: Int,
    boardColors: BoardColors,
    onDepthChange: (Int) -> Unit,
    onSquareTap: (Square) -> Unit,
    onCalculateNow: () -> Unit,
    onApplyBestMove: () -> Unit,
    onLoadFen: (String) -> Unit,
    onReset: () -> Unit
) {
    var showFenDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "حاسبة أفضل نقلة (Stockfish)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "اضبط الوضعية أو أدخل FEN لحساب النقلة الأقوى فوراً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showFenDialog = true },
                modifier = Modifier.size(48.dp).testTag("best_move_fen_button")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "إدخال FEN", tint = ElectricCyan)
            }
        }

        // Depth Slider Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassCardBg,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("عمق حساب Stockfish", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Depth $engineDepth",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan
                    )
                }
                Slider(
                    value = engineDepth.toFloat(),
                    onValueChange = { onDepthChange(it.roundToInt().coerceIn(6, 15)) },
                    valueRange = 6f..15f,
                    steps = 8
                )
            }
        }

        // Prominent Result Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassPillDark,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, ElectricCyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أفضل نقلة مقترحة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = analysisState.evaluation.bestMoveSan ?: "جاري الحساب...",
                        fontFamily = MonoFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan
                    )
                    if (analysisState.evaluation.pvSan.size > 1) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "PV: ${analysisState.evaluation.pvSan.joinToString(" ")}",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = CloudMint,
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = analysisState.evaluation.formattedScore(),
                        fontFamily = MonoFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BurnishedGold
                    )
                    Text(
                        text = analysisState.evaluation.source.labelAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        ChessBoardView(
            position = analysisState.currentPosition,
            boardColors = boardColors,
            flipped = analysisState.flipped,
            selectedSquare = analysisState.selectedSquare,
            legalTargets = analysisState.legalTargets,
            lastMove = analysisState.lastMove,
            bestMoveUci = analysisState.evaluation.bestMoveUci,
            onSquareTap = onSquareTap,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCalculateNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("calculate_best_move_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("احسب الآن")
            }
            FilledTonalButton(
                onClick = onApplyBestMove,
                enabled = analysisState.evaluation.bestMoveUci != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("طبّق النقلة")
            }
            IconButton(onClick = onReset, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Refresh, contentDescription = "إعادة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showFenDialog) {
        var fenText by remember { mutableStateOf(analysisState.currentPosition.toFen()) }
        AlertDialog(
            onDismissRequest = { showFenDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("لصق وضعية FEN") },
            text = {
                OutlinedTextField(
                    value = fenText,
                    onValueChange = { fenText = it },
                    label = { Text("FEN") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onLoadFen(fenText)
                    showFenDialog = false
                }) { Text("تحليل") }
            },
            dismissButton = {
                TextButton(onClick = { showFenDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
