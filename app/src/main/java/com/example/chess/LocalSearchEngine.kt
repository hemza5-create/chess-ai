package com.example.chess

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Fast pure-Kotlin Alpha-Beta + Quiescence search chess engine with Piece-Square Tables.
 * Powers progressive beginner/club difficulty levels and serves as a zero-latency offline
 * fallback when Stockfish Cloud API is unreachable.
 */
object LocalSearchEngine {

    private const val INF = 1_000_000
    private const val MATE_SCORE = 900_000

    private val PAWN_PST = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5,  5, 10, 27, 27, 10,  5,  5,
        0,  0,  0, 24, 24,  0,  0,  0,
        5, -5,-10,  0,  0,-10, -5,  5,
        5, 10, 10,-22,-22, 10, 10,  5,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val KNIGHT_PST = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 10, 15, 15, 10,  0,-30,
        -30,  5, 15, 20, 20, 15,  5,-30,
        -30,  0, 15, 20, 20, 15,  0,-30,
        -30,  5, 10, 15, 15, 10,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    )

    private val BISHOP_PST = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5, 10, 10,  5,  0,-10,
        -10,  5,  5, 10, 10,  5,  5,-10,
        -10,  0, 10, 10, 10, 10,  0,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  5,  0,  0,  0,  0,  5,-10,
        -20,-10,-10,-10,-10,-10,-10,-20
    )

    private val ROOK_PST = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        5, 10, 10, 10, 10, 10, 10,  5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        0,  0,  0,  5,  5,  0,  0,  0
    )

    private val QUEEN_PST = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -5,  0,  5,  5,  5,  5,  0, -5,
        0,  0,  5,  5,  5,  5,  0, -5,
        -10,  5,  5,  5,  5,  5,  0,-10,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20
    )

    private val KING_PST = intArrayOf(
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        20, 20,  0,  0,  0,  0, 20, 20,
        20, 30, 10,  0,  0, 10, 30, 20
    )

    fun evaluateStaticWhite(pos: ChessPosition): Int {
        var score = 0
        for (r in 0..7) {
            for (f in 0..7) {
                val piece = pos.board[r][f] ?: continue
                val idx = if (piece.color == PieceColor.WHITE) r * 8 + f else (7 - r) * 8 + f
                val pst = when (piece.type) {
                    PieceType.PAWN -> PAWN_PST[idx]
                    PieceType.KNIGHT -> KNIGHT_PST[idx]
                    PieceType.BISHOP -> BISHOP_PST[idx]
                    PieceType.ROOK -> ROOK_PST[idx]
                    PieceType.QUEEN -> QUEEN_PST[idx]
                    PieceType.KING -> KING_PST[idx]
                }
                val total = piece.type.valueCp + pst
                score += if (piece.color == PieceColor.WHITE) total else -total
            }
        }
        return score
    }

    private fun orderMoves(pos: ChessPosition, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { move ->
            var s = 0
            if (move.capturedPiece != null) {
                val attacker = pos.pieceAt(move.from)?.type?.valueCp ?: 100
                s += 10_000 + move.capturedPiece.type.valueCp * 10 - attacker
            }
            if (move.promotion != null) s += 8_000 + move.promotion.valueCp
            if (move.isCastling) s += 500
            s
        }
    }

    private fun negamax(pos: ChessPosition, depth: Int, alphaInit: Int, beta: Int, ply: Int): Int {
        val moves = pos.legalMoves()
        if (moves.isEmpty()) {
            return if (pos.isInCheck(pos.sideToMove)) -(MATE_SCORE - ply) else 0
        }
        if (depth <= 0) {
            val whiteEval = evaluateStaticWhite(pos)
            return if (pos.sideToMove == PieceColor.WHITE) whiteEval else -whiteEval
        }

        var alpha = alphaInit
        var best = -INF
        val ordered = orderMoves(pos, moves)

        for (move in ordered) {
            val next = pos.applyMove(move)
            val score = -negamax(next, depth - 1, -beta, -alpha, ply + 1)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    fun analyzePosition(pos: ChessPosition, depth: Int = 3): EngineEvaluation {
        val moves = orderMoves(pos, pos.legalMoves())
        if (moves.isEmpty()) {
            val inCheck = pos.isInCheck(pos.sideToMove)
            val mate = if (inCheck) {
                if (pos.sideToMove == PieceColor.WHITE) -1 else 1
            } else null
            return EngineEvaluation(
                centipawns = 0,
                mateIn = mate,
                depth = depth,
                source = EngineSource.LOCAL_ENGINE
            )
        }

        var bestMove = moves.first()
        var bestScore = -INF
        var alpha = -INF
        val beta = INF

        for (move in moves) {
            val next = pos.applyMove(move)
            val score = -negamax(next, (depth - 1).coerceAtLeast(0), -beta, -alpha, 1)
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            if (score > alpha) alpha = score
        }

        val whiteScore = if (pos.sideToMove == PieceColor.WHITE) bestScore else -bestScore
        val mateIn = if (kotlin.math.abs(whiteScore) > MATE_SCORE - 100) {
            val plies = MATE_SCORE - kotlin.math.abs(whiteScore)
            val fullMoves = ((plies + 1) / 2).coerceAtLeast(1)
            if (whiteScore > 0) fullMoves else -fullMoves
        } else null

        val bestSan = pos.moveToSan(bestMove)
        return EngineEvaluation(
            centipawns = if (mateIn != null) (if (mateIn > 0) 9999 else -9999) else whiteScore.coerceIn(-2500, 2500),
            mateIn = mateIn,
            bestMoveUci = bestMove.toUci(),
            bestMoveSan = bestSan,
            pvSan = listOf(bestSan),
            depth = depth,
            source = EngineSource.LOCAL_ENGINE
        )
    }

    fun chooseMoveForLevel(pos: ChessPosition, level: DifficultyLevel): ChessMove? {
        val moves = pos.legalMoves()
        if (moves.isEmpty()) return null
        if (moves.size == 1) return moves.first()

        // Evaluate all legal moves at configured depth
        val scored = orderMoves(pos, moves).map { move ->
            val next = pos.applyMove(move)
            val score = -negamax(next, (level.localDepth - 1).coerceAtLeast(0), -INF, INF, 1)
            move to score
        }.sortedByDescending { it.second }

        // For beginner/casual levels, introduce realistic human-like inaccuracies
        if (level.blunderChance > 0f && Random.nextFloat() < level.blunderChance) {
            val poolSize = min(scored.size, max(2, (scored.size * 0.45f).toInt()))
            val pickIdx = Random.nextInt(1, poolSize)
            return scored[pickIdx].first
        }

        // Tie-break among top moves within 18 centipawns for varied openings
        val bestScore = scored.first().second
        val nearBest = scored.takeWhile { bestScore - it.second <= 18 }
        return nearBest[Random.nextInt(nearBest.size)].first
    }
}
