package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.EngineEvaluation
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.BoardColors
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WalnutBoardTheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChessBoardView(
    position: ChessPosition,
    modifier: Modifier = Modifier,
    boardColors: BoardColors = WalnutBoardTheme,
    flipped: Boolean = false,
    selectedSquare: Square? = null,
    legalTargets: List<Square> = emptyList(),
    lastMove: ChessMove? = null,
    bestMoveUci: String? = null,
    interactive: Boolean = true,
    onSquareTap: (Square) -> Unit = {}
) {
    val kingInCheckSquare: Square? = if (position.isInCheck(position.sideToMove)) {
        position.findKing(position.sideToMove)
    } else null

    val arrowFromTo: Pair<Square, Square>? = bestMoveUci
        ?.takeIf { it.length >= 4 }
        ?.let {
            val from = Square.fromAlgebraic(it.substring(0, 2))
            val to = Square.fromAlgebraic(it.substring(2, 4))
            if (from != null && to != null) from to to else null
        }

    // Force LTR inside the board so algebraic coordinates (a-h) always align left-to-right for White
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .testTag("chess_board_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(flipped, interactive) {
                        if (!interactive) return@pointerInput
                        detectTapGestures { offset ->
                            val sqSize = size.width / 8f
                            val col = (offset.x / sqSize).toInt().coerceIn(0, 7)
                            val row = (offset.y / sqSize).toInt().coerceIn(0, 7)
                            val rank = if (flipped) 7 - row else row
                            val file = if (flipped) 7 - col else col
                            onSquareTap(Square(rank, file))
                        }
                    }
            ) {
                val sqSize = size.width / 8f

                // 1. Squares & Highlights
                for (row in 0..7) {
                    for (col in 0..7) {
                        val rank = if (flipped) 7 - row else row
                        val file = if (flipped) 7 - col else col
                        val sq = Square(rank, file)
                        val isLight = (rank + file) % 2 == 0

                        val isLastMove = lastMove != null && (lastMove.from == sq || lastMove.to == sq)
                        val isSelected = selectedSquare == sq

                        val baseColor = when {
                            isSelected -> boardColors.selectedSquare
                            isLastMove -> if (isLight) boardColors.lastMoveLight else boardColors.lastMoveDark
                            else -> if (isLight) boardColors.lightSquare else boardColors.darkSquare
                        }

                        val topLeft = Offset(col * sqSize, row * sqSize)
                        drawRect(color = baseColor, topLeft = topLeft, size = Size(sqSize, sqSize))

                        // King in check crimson aura
                        if (kingInCheckSquare == sq) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(CrimsonCheck.copy(alpha = 0.85f), Color.Transparent),
                                    center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f),
                                    radius = sqSize * 0.65f
                                ),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                        }

                        // Legal move indicator
                        if (sq in legalTargets) {
                            val hasPiece = position.pieceAt(sq) != null
                            if (hasPiece) {
                                drawCircle(
                                    color = Color(0x66111111),
                                    radius = sqSize * 0.44f,
                                    center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f),
                                    style = Stroke(width = sqSize * 0.09f)
                                )
                            } else {
                                drawCircle(
                                    color = Color(0x52111111),
                                    radius = sqSize * 0.16f,
                                    center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                                )
                            }
                        }

                        // 2. Pieces
                        val piece = position.pieceAt(sq)
                        if (piece != null) {
                            drawChessPiece(piece, topLeft, sqSize)
                        }
                    }
                }

                // 3. Stockfish Best Move Arrow
                if (arrowFromTo != null) {
                    val (fromSq, toSq) = arrowFromTo
                    val startCol = if (flipped) 7 - fromSq.file else fromSq.file
                    val startRow = if (flipped) 7 - fromSq.rank else fromSq.rank
                    val endCol = if (flipped) 7 - toSq.file else toSq.file
                    val endRow = if (flipped) 7 - toSq.rank else toSq.rank

                    val start = Offset((startCol + 0.5f) * sqSize, (startRow + 0.5f) * sqSize)
                    val end = Offset((endCol + 0.5f) * sqSize, (endRow + 0.5f) * sqSize)
                    drawBestMoveArrow(start, end, sqSize, boardColors.arrowColor)
                }
            }

            // Rank & file edge coordinate labels
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 3.dp, top = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                for (row in 0..7) {
                    val rankLabel = if (flipped) (row + 1).toString() else (8 - row).toString()
                    val isLight = ((if (flipped) 7 - row else row) + (if (flipped) 7 else 0)) % 2 == 0
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopStart) {
                        Text(
                            text = rankLabel,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) boardColors.coordLight else boardColors.coordDark
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(bottom = 1.dp, end = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (col in 0..7) {
                    val fileIdx = if (flipped) 7 - col else col
                    val fileLabel = ('a'.code + fileIdx).toChar().toString()
                    val isLight = ((if (flipped) 0 else 7) + fileIdx) % 2 == 0
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomEnd) {
                        Text(
                            text = fileLabel,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) boardColors.coordLight else boardColors.coordDark
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBestMoveArrow(
    start: Offset,
    end: Offset,
    sqSize: Float,
    color: Color
) {
    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val headLen = sqSize * 0.34f
    val shaftEnd = Offset(
        end.x - (headLen * 0.72f * cos(angle)).toFloat(),
        end.y - (headLen * 0.72f * sin(angle)).toFloat()
    )

    drawLine(
        color = color,
        start = start,
        end = shaftEnd,
        strokeWidth = sqSize * 0.16f,
        cap = StrokeCap.Round
    )

    val wingAngle = Math.PI / 6.0
    val p1 = Offset(
        end.x - (headLen * cos(angle - wingAngle)).toFloat(),
        end.y - (headLen * sin(angle - wingAngle)).toFloat()
    )
    val p2 = Offset(
        end.x - (headLen * cos(angle + wingAngle)).toFloat(),
        end.y - (headLen * sin(angle + wingAngle)).toFloat()
    )
    val head = Path().apply {
        moveTo(end.x, end.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(head, color)
}

@Composable
fun StockfishEvalBar(
    evaluation: EngineEvaluation,
    modifier: Modifier = Modifier
) {
    val whiteFraction by animateFloatAsState(
        targetValue = evaluation.whiteBarFraction(),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "eval_bar_fraction"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (evaluation.isLoading) "جاري التحليل..." else evaluation.source.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (evaluation.depth > 0) {
                    Text(
                        text = "العمق ${evaluation.depth}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                evaluation.bestMoveSan?.let { best ->
                    Text(
                        text = "الأفضل: $best",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (evaluation.centipawns >= 0) Color(0xFFFAF5E8) else Color(0xFF1A1E1C)
                ) {
                    Text(
                        text = evaluation.formattedScore(),
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (evaluation.centipawns >= 0) Color(0xFF141816) else Color(0xFFFAF5E8),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Smooth advantage bar (LTR: White left, Black right)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF232825))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(whiteFraction)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFF6EFE0), Color(0xFFE5B95C))
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun AdvantageChart(
    evalHistoryCp: List<Int>,
    currentIndex: Int,
    modifier: Modifier = Modifier
) {
    if (evalHistoryCp.size < 2) return
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val lineColor = MaterialTheme.colorScheme.outline

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = lineColor.copy(alpha = 0.6f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )

            val stepX = size.width / (evalHistoryCp.size - 1).coerceAtLeast(1)
            val path = Path()
            evalHistoryCp.forEachIndexed { idx, cp ->
                val clamped = cp.coerceIn(-800, 800) / 800f
                val x = idx * stepX
                val y = midY - clamped * (midY * 0.88f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = primaryColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Current cursor dot
            val safeIdx = currentIndex.coerceIn(0, evalHistoryCp.lastIndex)
            val cx = safeIdx * stepX
            val cy = midY - (evalHistoryCp[safeIdx].coerceIn(-800, 800) / 800f) * (midY * 0.88f)
            drawCircle(color = secondaryColor, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

@Composable
fun PromotionPickerDialog(
    color: PieceColor,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = "اختر قطعة الترقية",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onSelect(type) }
                            .padding(10.dp)
                    ) {
                        Canvas(modifier = Modifier.size(48.dp)) {
                            drawChessPiece(Piece(type, color), Offset.Zero, size.width)
                        }
                        Text(
                            text = type.nameAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {}
    )
}
