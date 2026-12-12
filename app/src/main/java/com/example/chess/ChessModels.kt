package com.example.chess

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val symbol: Char, val valueCp: Int, val nameAr: String) {
    PAWN('P', 100, "بيدق"),
    KNIGHT('N', 320, "حصان"),
    BISHOP('B', 330, "فيل"),
    ROOK('R', 500, "رخ"),
    QUEEN('Q', 900, "وزير"),
    KING('K', 20000, "ملك");

    companion object {
        fun fromChar(c: Char): PieceType? = when (c.uppercaseChar()) {
            'P' -> PAWN
            'N' -> KNIGHT
            'B' -> BISHOP
            'R' -> ROOK
            'Q' -> QUEEN
            'K' -> KING
            else -> null
        }
    }
}

data class Piece(val type: PieceType, val color: PieceColor) {
    fun fenChar(): Char = if (color == PieceColor.WHITE) type.symbol else type.symbol.lowercaseChar()
}

data class Square(val rank: Int, val file: Int) {
    fun isValid(): Boolean = rank in 0..7 && file in 0..7

    fun toAlgebraic(): String {
        val fileChar = ('a'.code + file).toChar()
        val rankChar = ('8'.code - rank).toChar()
        return "$fileChar$rankChar"
    }

    companion object {
        fun fromAlgebraic(alg: String): Square? {
            if (alg.length < 2) return null
            val f = alg[0].lowercaseChar() - 'a'
            val r = '8' - alg[1]
            return if (r in 0..7 && f in 0..7) Square(r, f) else null
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastling: Boolean = false,
    val isEnPassant: Boolean = false,
    val capturedPiece: Piece? = null
) {
    fun toUci(): String {
        val promo = promotion?.symbol?.lowercaseChar()?.toString().orEmpty()
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

enum class GameStatus(val labelAr: String, val isTerminal: Boolean) {
    IN_PROGRESS("قيد اللعب", false),
    CHECK("كش ملك!", false),
    CHECKMATE("كش مات!", true),
    STALEMATE("تعادل (بات)", true),
    DRAW_FIFTY_MOVE("تعادل (قاعدة 50 نقلة)", true),
    DRAW_INSUFFICIENT_MATERIAL("تعادل (قطع غير كافية)", true),
    DRAW_REPETITION("تعادل (تكرار ثلاثي)", true)
}

enum class DifficultyLevel(
    val levelNumber: Int,
    val titleAr: String,
    val eloLabel: String,
    val descriptionAr: String,
    val localDepth: Int,
    val blunderChance: Float,
    val useStockfishApi: Boolean,
    val stockfishDepth: Int
) {
    BEGINNER(1, "مبتدئ", "800", "للتدريب الأساسي واكتشاف التكتيكات", 1, 0.42f, false, 2),
    CASUAL(2, "هاوٍ", "1100", "لعب متوازن مع فرص للهجوم", 2, 0.22f, false, 4),
    CLUB(3, "لاعب نادٍ", "1600", "يدافع جيداً ويعاقب الأخطاء الواضحة", 2, 0.06f, false, 6),
    ADVANCED(4, "متقدم", "1800", "حساب تكتيكي دقيق بمحرك Stockfish", 3, 0.0f, true, 6),
    EXPERT(5, "خبير", "2150", "تخطيط استراتيجي عميق ومضغوط", 3, 0.0f, true, 10),
    GRANDMASTER(6, "أستاذ كبير", "2650", "أقصى قوة تحليل عبر Stockfish", 4, 0.0f, true, 14);

    companion object {
        fun fromLevelNumber(num: Int): DifficultyLevel =
            entries.firstOrNull { it.levelNumber == num } ?: CLUB
    }
}

enum class TimeControl(
    val titleAr: String,
    val initialSeconds: Int,
    val incrementSeconds: Int
) {
    UNLIMITED("بلا وقت", 0, 0),
    BLITZ_5("5+0 بليتز", 300, 0),
    RAPID_10("10+0 رابيد", 600, 0),
    CLASSICAL_15_10("15+10 كلاسيك", 900, 10)
}

enum class EngineSource(val labelAr: String) {
    STOCKFISH_CLOUD("Stockfish 16"),
    LICHESS_CLOUD("Stockfish سحابي"),
    LOCAL_ENGINE("المحرك المحلي")
}

data class EngineEvaluation(
    val centipawns: Int = 0, // Positive = White advantage, Negative = Black advantage
    val mateIn: Int? = null, // Positive = White mates in N, Negative = Black mates in N
    val bestMoveUci: String? = null,
    val bestMoveSan: String? = null,
    val pvSan: List<String> = emptyList(),
    val depth: Int = 0,
    val source: EngineSource = EngineSource.LOCAL_ENGINE,
    val isLoading: Boolean = false
) {
    fun formattedScore(): String {
        mateIn?.let { mate ->
            return if (mate > 0) "+M$mate" else "-M${kotlin.math.abs(mate)}"
        }
        val pawns = centipawns / 100.0
        return if (pawns >= 0) String.format(java.util.Locale.US, "+%.1f", pawns)
        else String.format(java.util.Locale.US, "%.1f", pawns)
    }

    /** Normalized White winning share in [0.04f, 0.96f] for Eval Bar animation. */
    fun whiteBarFraction(): Float {
        mateIn?.let { mate ->
            return if (mate > 0) 0.97f else 0.03f
        }
        val clamped = centipawns.coerceIn(-1000, 1000)
        // Smooth sigmoid-like curve
        val scaled = clamped / 450.0
        val winProb = 1.0 / (1.0 + kotlin.math.exp(-scaled))
        return winProb.toFloat().coerceIn(0.05f, 0.95f)
    }
}

enum class MoveQuality(val labelAr: String, val symbol: String) {
    BRILLIANT("نقلة رائعة", "!!"),
    BEST("الأفضل", "★"),
    GOOD("جيدة", "✓"),
    INACCURACY("عدم دقة", "?!"),
    MISTAKE("خطأ", "?"),
    BLUNDER("خطأ فادح", "??")
}

data class AnalyzedMove(
    val moveNumber: Int,
    val color: PieceColor,
    val san: String,
    val uci: String,
    val fenAfter: String,
    val evalAfterCp: Int,
    val quality: MoveQuality? = null
)
