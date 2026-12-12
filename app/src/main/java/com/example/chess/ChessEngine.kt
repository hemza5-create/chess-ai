package com.example.chess

import kotlin.math.abs

/**
 * Complete, immutable chess rules engine supporting:
 * - All standard piece moves, castling, en passant, and pawn promotion
 * - Strict pin/check/attack validation
 * - FEN parsing & export
 * - UCI and Standard Algebraic Notation (SAN) parsing & generation
 * - Checkmate, stalemate, 50-move, threefold repetition, and insufficient material detection
 */
data class ChessPosition(
    val board: List<List<Piece?>>,
    val sideToMove: PieceColor = PieceColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1
) {
    fun pieceAt(square: Square): Piece? =
        if (square.isValid()) board[square.rank][square.file] else null

    fun pieceAt(rank: Int, file: Int): Piece? =
        if (rank in 0..7 && file in 0..7) board[rank][file] else null

    fun findKing(color: PieceColor): Square? {
        for (r in 0..7) {
            for (f in 0..7) {
                val p = board[r][f]
                if (p != null && p.type == PieceType.KING && p.color == color) {
                    return Square(r, f)
                }
            }
        }
        return null
    }

    fun isSquareAttacked(target: Square, byColor: PieceColor): Boolean {
        // 1. Pawn attacks
        val pawnAttackRank = if (byColor == PieceColor.WHITE) target.rank + 1 else target.rank - 1
        if (pawnAttackRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = target.file + df
                if (pf in 0..7) {
                    val p = board[pawnAttackRank][pf]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // 2. Knight attacks
        for (offset in KNIGHT_OFFSETS) {
            val r = target.rank + offset[0]
            val f = target.file + offset[1]
            if (r in 0..7 && f in 0..7) {
                val p = board[r][f]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // 3. King attacks
        for (dr in -1..1) {
            for (df in -1..1) {
                if (dr == 0 && df == 0) continue
                val r = target.rank + dr
                val f = target.file + df
                if (r in 0..7 && f in 0..7) {
                    val p = board[r][f]
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // 4. Rook / Queen orthogonal rays
        for (dir in ORTHOGONAL_DIRS) {
            var r = target.rank + dir[0]
            var f = target.file + dir[1]
            while (r in 0..7 && f in 0..7) {
                val p = board[r][f]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dir[0]
                f += dir[1]
            }
        }

        // 5. Bishop / Queen diagonal rays
        for (dir in DIAGONAL_DIRS) {
            var r = target.rank + dir[0]
            var f = target.file + dir[1]
            while (r in 0..7 && f in 0..7) {
                val p = board[r][f]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dir[0]
                f += dir[1]
            }
        }

        return false
    }

    fun isInCheck(color: PieceColor = sideToMove): Boolean {
        val kingSq = findKing(color) ?: return false
        return isSquareAttacked(kingSq, color.opposite())
    }

    fun legalMoves(): List<ChessMove> {
        val pseudo = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (f in 0..7) {
                val piece = board[r][f]
                if (piece != null && piece.color == sideToMove) {
                    generatePseudoMovesFor(Square(r, f), piece, pseudo)
                }
            }
        }
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(move)
            !next.isInCheck(sideToMove)
        }
    }

    fun legalMovesFrom(square: Square): List<ChessMove> {
        val piece = pieceAt(square) ?: return emptyList()
        if (piece.color != sideToMove) return emptyList()
        val pseudo = mutableListOf<ChessMove>()
        generatePseudoMovesFor(square, piece, pseudo)
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(move)
            !next.isInCheck(sideToMove)
        }
    }

    private fun generatePseudoMovesFor(from: Square, piece: Piece, out: MutableList<ChessMove>) {
        when (piece.type) {
            PieceType.PAWN -> generatePawnMoves(from, piece.color, out)
            PieceType.KNIGHT -> generateStepMoves(from, piece.color, KNIGHT_OFFSETS, out)
            PieceType.BISHOP -> generateRayMoves(from, piece.color, DIAGONAL_DIRS, out)
            PieceType.ROOK -> generateRayMoves(from, piece.color, ORTHOGONAL_DIRS, out)
            PieceType.QUEEN -> {
                generateRayMoves(from, piece.color, ORTHOGONAL_DIRS, out)
                generateRayMoves(from, piece.color, DIAGONAL_DIRS, out)
            }
            PieceType.KING -> generateKingMoves(from, piece.color, out)
        }
    }

    private fun generatePawnMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRank = if (color == PieceColor.WHITE) 6 else 1
        val promoRank = if (color == PieceColor.WHITE) 0 else 7

        val oneStep = Square(from.rank + dir, from.file)
        if (oneStep.isValid() && pieceAt(oneStep) == null) {
            if (oneStep.rank == promoRank) {
                addPromotionMoves(from, oneStep, null, out)
            } else {
                out.add(ChessMove(from, oneStep))
                if (from.rank == startRank) {
                    val twoStep = Square(from.rank + 2 * dir, from.file)
                    if (pieceAt(twoStep) == null) {
                        out.add(ChessMove(from, twoStep))
                    }
                }
            }
        }

        // Captures & En Passant
        for (df in intArrayOf(-1, 1)) {
            val diag = Square(from.rank + dir, from.file + df)
            if (!diag.isValid()) continue
            val targetPiece = pieceAt(diag)
            if (targetPiece != null && targetPiece.color != color) {
                if (diag.rank == promoRank) {
                    addPromotionMoves(from, diag, targetPiece, out)
                } else {
                    out.add(ChessMove(from, diag, capturedPiece = targetPiece))
                }
            } else if (enPassantTarget != null && diag == enPassantTarget) {
                val capturedSq = Square(from.rank, diag.file)
                val epPawn = pieceAt(capturedSq)
                if (epPawn != null && epPawn.color != color && epPawn.type == PieceType.PAWN) {
                    out.add(ChessMove(from, diag, isEnPassant = true, capturedPiece = epPawn))
                }
            }
        }
    }

    private fun addPromotionMoves(
        from: Square,
        to: Square,
        captured: Piece?,
        out: MutableList<ChessMove>
    ) {
        for (promo in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
            out.add(ChessMove(from, to, promotion = promo, capturedPiece = captured))
        }
    }

    private fun generateStepMoves(
        from: Square,
        color: PieceColor,
        offsets: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        for (o in offsets) {
            val to = Square(from.rank + o[0], from.file + o[1])
            if (!to.isValid()) continue
            val target = pieceAt(to)
            if (target == null || target.color != color) {
                out.add(ChessMove(from, to, capturedPiece = target))
            }
        }
    }

    private fun generateRayMoves(
        from: Square,
        color: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        for (d in dirs) {
            var r = from.rank + d[0]
            var f = from.file + d[1]
            while (r in 0..7 && f in 0..7) {
                val target = board[r][f]
                if (target == null) {
                    out.add(ChessMove(from, Square(r, f)))
                } else {
                    if (target.color != color) {
                        out.add(ChessMove(from, Square(r, f), capturedPiece = target))
                    }
                    break
                }
                r += d[0]
                f += d[1]
            }
        }
    }

    private fun generateKingMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        for (dr in -1..1) {
            for (df in -1..1) {
                if (dr == 0 && df == 0) continue
                val to = Square(from.rank + dr, from.file + df)
                if (!to.isValid()) continue
                val target = pieceAt(to)
                if (target == null || target.color != color) {
                    out.add(ChessMove(from, to, capturedPiece = target))
                }
            }
        }

        // Castling
        val enemy = color.opposite()
        val homeRank = if (color == PieceColor.WHITE) 7 else 0
        if (from.rank == homeRank && from.file == 4 && !isSquareAttacked(from, enemy)) {
            val canKS = if (color == PieceColor.WHITE) castling.whiteKingSide else castling.blackKingSide
            val canQS = if (color == PieceColor.WHITE) castling.whiteQueenSide else castling.blackQueenSide

            if (canKS &&
                board[homeRank][5] == null &&
                board[homeRank][6] == null &&
                board[homeRank][7]?.let { it.type == PieceType.ROOK && it.color == color } == true &&
                !isSquareAttacked(Square(homeRank, 5), enemy) &&
                !isSquareAttacked(Square(homeRank, 6), enemy)
            ) {
                out.add(ChessMove(from, Square(homeRank, 6), isCastling = true))
            }

            if (canQS &&
                board[homeRank][3] == null &&
                board[homeRank][2] == null &&
                board[homeRank][1] == null &&
                board[homeRank][0]?.let { it.type == PieceType.ROOK && it.color == color } == true &&
                !isSquareAttacked(Square(homeRank, 3), enemy) &&
                !isSquareAttacked(Square(homeRank, 2), enemy)
            ) {
                out.add(ChessMove(from, Square(homeRank, 2), isCastling = true))
            }
        }
    }

    fun applyMove(move: ChessMove): ChessPosition = applyMoveUnchecked(move)

    private fun applyMoveUnchecked(move: ChessMove): ChessPosition {
        val movingPiece = pieceAt(move.from) ?: return this
        val mutableBoard = board.map { it.toMutableList() }

        mutableBoard[move.from.rank][move.from.file] = null

        if (move.isEnPassant) {
            mutableBoard[move.from.rank][move.to.file] = null
        }

        val placedPiece = if (move.promotion != null) {
            Piece(move.promotion, movingPiece.color)
        } else {
            movingPiece
        }
        mutableBoard[move.to.rank][move.to.file] = placedPiece

        if (move.isCastling) {
            val rank = move.from.rank
            if (move.to.file == 6) {
                mutableBoard[rank][5] = mutableBoard[rank][7]
                mutableBoard[rank][7] = null
            } else if (move.to.file == 2) {
                mutableBoard[rank][3] = mutableBoard[rank][0]
                mutableBoard[rank][0] = null
            }
        }

        // Update castling rights
        var wks = castling.whiteKingSide
        var wqs = castling.whiteQueenSide
        var bks = castling.blackKingSide
        var bqs = castling.blackQueenSide

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == PieceColor.WHITE) {
                wks = false; wqs = false
            } else {
                bks = false; bqs = false
            }
        }
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) wks = false
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) wqs = false
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) bks = false
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) bqs = false

        // En passant target
        val nextEp = if (movingPiece.type == PieceType.PAWN && abs(move.to.rank - move.from.rank) == 2) {
            Square((move.from.rank + move.to.rank) / 2, move.from.file)
        } else null

        val isCapture = move.capturedPiece != null || move.isEnPassant
        val nextHalfMove = if (movingPiece.type == PieceType.PAWN || isCapture) 0 else halfMoveClock + 1
        val nextFullMove = if (sideToMove == PieceColor.BLACK) fullMoveNumber + 1 else fullMoveNumber

        return ChessPosition(
            board = mutableBoard,
            sideToMove = sideToMove.opposite(),
            castling = CastlingRights(wks, wqs, bks, bqs),
            enPassantTarget = nextEp,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove
        )
    }

    fun applyUci(uci: String): Pair<ChessMove, ChessPosition>? {
        val clean = uci.trim().lowercase()
        if (clean.length < 4) return null
        val from = Square.fromAlgebraic(clean.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(clean.substring(2, 4)) ?: return null
        val promo = if (clean.length >= 5) PieceType.fromChar(clean[4]) else null

        val match = legalMovesFrom(from).firstOrNull { move ->
            move.to == to && (promo == null || move.promotion == promo)
        } ?: return null
        return match to applyMove(match)
    }

    fun moveToSan(move: ChessMove): String {
        val piece = pieceAt(move.from) ?: return move.toUci()
        val next = applyMove(move)
        val suffix = when {
            next.isInCheck(next.sideToMove) && next.legalMoves().isEmpty() -> "#"
            next.isInCheck(next.sideToMove) -> "+"
            else -> ""
        }

        if (move.isCastling) {
            return (if (move.to.file == 6) "O-O" else "O-O-O") + suffix
        }

        val isCapture = move.capturedPiece != null || move.isEnPassant
        val sb = StringBuilder()

        if (piece.type == PieceType.PAWN) {
            if (isCapture) {
                sb.append(('a'.code + move.from.file).toChar())
                sb.append('x')
            }
            sb.append(move.to.toAlgebraic())
            if (move.promotion != null) {
                sb.append('=')
                sb.append(move.promotion.symbol)
            }
        } else {
            sb.append(piece.type.symbol)
            // Disambiguation among legal moves of same piece type to same target
            val ambiguous = legalMoves().filter { other ->
                other.from != move.from &&
                    other.to == move.to &&
                    pieceAt(other.from)?.type == piece.type
            }
            if (ambiguous.isNotEmpty()) {
                val sameFile = ambiguous.any { it.from.file == move.from.file }
                val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                if (!sameFile) {
                    sb.append(('a'.code + move.from.file).toChar())
                } else if (!sameRank) {
                    sb.append(('8'.code - move.from.rank).toChar())
                } else {
                    sb.append(move.from.toAlgebraic())
                }
            }
            if (isCapture) sb.append('x')
            sb.append(move.to.toAlgebraic())
        }

        sb.append(suffix)
        return sb.toString()
    }

    fun applySan(san: String): Pair<ChessMove, ChessPosition>? {
        val targetClean = san.trim().replace("+", "").replace("#", "").replace("!", "").replace("?", "")
        if (targetClean.isEmpty()) return null

        val allLegal = legalMoves()
        val match = allLegal.firstOrNull { move ->
            val generated = moveToSan(move).replace("+", "").replace("#", "")
            generated == targetClean ||
                (targetClean == "0-0" && generated == "O-O") ||
                (targetClean == "0-0-0" && generated == "O-O-O")
        } ?: return null

        return match to applyMove(match)
    }

    fun positionKey(): String {
        val fenParts = toFen().split(" ")
        return fenParts.take(4).joinToString(" ")
    }

    fun gameStatus(positionKeyHistory: List<String> = emptyList()): GameStatus {
        val moves = legalMoves()
        val inCheck = isInCheck(sideToMove)
        if (moves.isEmpty()) {
            return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (halfMoveClock >= 100) return GameStatus.DRAW_FIFTY_MOVE
        if (isInsufficientMaterial()) return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        if (positionKeyHistory.isNotEmpty()) {
            val currentKey = positionKey()
            if (positionKeyHistory.count { it == currentKey } >= 3) {
                return GameStatus.DRAW_REPETITION
            }
        }
        return if (inCheck) GameStatus.CHECK else GameStatus.IN_PROGRESS
    }

    private fun isInsufficientMaterial(): Boolean {
        val pieces = mutableListOf<Pair<Piece, Square>>()
        for (r in 0..7) {
            for (f in 0..7) {
                val p = board[r][f]
                if (p != null && p.type != PieceType.KING) {
                    pieces.add(p to Square(r, f))
                }
            }
        }
        if (pieces.isEmpty()) return true
        if (pieces.size == 1) {
            val type = pieces[0].first.type
            return type == PieceType.KNIGHT || type == PieceType.BISHOP
        }
        if (pieces.size == 2 && pieces.all { it.first.type == PieceType.BISHOP }) {
            val color1 = (pieces[0].second.rank + pieces[0].second.file) % 2
            val color2 = (pieces[1].second.rank + pieces[1].second.file) % 2
            return color1 == color2
        }
        return false
    }

    fun materialBalance(): Int {
        var score = 0
        for (r in 0..7) {
            for (f in 0..7) {
                val p = board[r][f] ?: continue
                if (p.type == PieceType.KING) continue
                val pts = when (p.type) {
                    PieceType.PAWN -> 1
                    PieceType.KNIGHT, PieceType.BISHOP -> 3
                    PieceType.ROOK -> 5
                    PieceType.QUEEN -> 9
                    PieceType.KING -> 0
                }
                score += if (p.color == PieceColor.WHITE) pts else -pts
            }
        }
        return score
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 0..7) {
            var empty = 0
            for (f in 0..7) {
                val p = board[r][f]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (sideToMove == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ')
        sb.append(castling.toFen())
        sb.append(' ')
        sb.append(enPassantTarget?.toAlgebraic() ?: "-")
        sb.append(' ')
        sb.append(halfMoveClock)
        sb.append(' ')
        sb.append(fullMoveNumber)
        return sb.toString()
    }

    companion object {
        const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        private val KNIGHT_OFFSETS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
        )
        private val ORTHOGONAL_DIRS = arrayOf(
            intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1)
        )
        private val DIAGONAL_DIRS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1)
        )

        fun initial(): ChessPosition = fromFen(INITIAL_FEN)!!

        fun fromFen(fen: String): ChessPosition? {
            val parts = fen.trim().split(Regex("\\s+"))
            if (parts.isEmpty()) return null
            val rows = parts[0].split('/')
            if (rows.size != 8) return null

            val board = MutableList(8) { MutableList<Piece?>(8) { null } }
            for (r in 0..7) {
                var f = 0
                for (ch in rows[r]) {
                    if (ch.isDigit()) {
                        f += ch.digitToInt()
                    } else {
                        if (f > 7) return null
                        val type = PieceType.fromChar(ch) ?: return null
                        val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                        board[r][f] = Piece(type, color)
                        f++
                    }
                }
                if (f != 8) return null
            }

            val side = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
            val castleStr = parts.getOrNull(2) ?: "-"
            val castling = CastlingRights(
                whiteKingSide = 'K' in castleStr,
                whiteQueenSide = 'Q' in castleStr,
                blackKingSide = 'k' in castleStr,
                blackQueenSide = 'q' in castleStr
            )
            val epStr = parts.getOrNull(3) ?: "-"
            val epSq = if (epStr == "-") null else Square.fromAlgebraic(epStr)
            val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

            return ChessPosition(board, side, castling, epSq, halfMove, fullMove)
        }
    }
}
