package com.example.chess

data class CoachReport(
    val headlineAr: String,
    val recommendationAr: String,
    val kingSafetyAr: String,
    val developmentAr: String,
    val tacticalAlertAr: String
)

/**
 * Generates contextual, Arabic chess coaching insights from live board position & Stockfish eval.
 */
object ChessCoachEngine {

    fun generateReport(position: ChessPosition, evaluation: EngineEvaluation): CoachReport {
        val sideAr = if (position.sideToMove == PieceColor.WHITE) "الأبيض" else "الأسود"
        val cp = evaluation.centipawns
        val mate = evaluation.mateIn

        val headline = when {
            mate != null && mate > 0 -> "فرصة كش مات حتمية للأبيض خلال $mate نقلات!"
            mate != null && mate < 0 -> "تحذير! الأسود يملك كش مات خلال ${kotlin.math.abs(mate)} نقلات."
            cp >= 250 -> "الأبيض يتمتع بأفضلية حاسمة (${evaluation.formattedScore()})."
            cp >= 80 -> "أفضلية مريحة للأبيض (${evaluation.formattedScore()}) بفضل نشاط القطع."
            cp <= -250 -> "الأسود يسيطر على الموقف بأفضلية حاسمة (${evaluation.formattedScore()})."
            cp <= -80 -> "أفضلية واضحة للأسود (${evaluation.formattedScore()})."
            else -> "موقف متوازن ودقيق (${evaluation.formattedScore()}) — دور $sideAr."
        }

        val bestSan = evaluation.bestMoveSan
        val rec = if (bestSan != null) {
            val pvStr = if (evaluation.pvSan.size > 1) {
                " متبوعة بالتفريع: ${evaluation.pvSan.take(4).joinToString(" ")}"
            } else ""
            "يقترح Stockfish النقلة ($bestSan) كأقوى استمرار لـ $sideAr$pvStr."
        } else {
            "اضغط تحديث ذكي أو حرّك قطعة للحصول على توصية محرك Stockfish."
        }

        // King safety check
        val whiteCastled = position.findKing(PieceColor.WHITE)?.let { it.file == 6 || it.file == 2 } == true
        val blackCastled = position.findKing(PieceColor.BLACK)?.let { it.file == 6 || it.file == 2 } == true
        val inCheck = position.isInCheck(position.sideToMove)
        val kingSafety = when {
            inCheck -> "الملك في حالة كش مباشر الآن! يجب التعامل مع التهديد فوراً."
            position.fullMoveNumber <= 12 && !whiteCastled && position.sideToMove == PieceColor.WHITE ->
                "الملك الأبيض لا يزال في الوسط؛ حاول التبييت قريباً لحمايته وتفعيل الرخ."
            position.fullMoveNumber <= 12 && !blackCastled && position.sideToMove == PieceColor.BLACK ->
                "الملك الأسود لم يبيّت بعد؛ احرص على إكمال التطوير والتبييت."
            else -> "أمان الملوك مستقر نسبياً؛ راقب المربعات الضعيفة حول التبييت."
        }

        // Development & center check
        val centerSquares = listOf(Square(3, 3), Square(3, 4), Square(4, 3), Square(4, 4))
        val whiteCenter = centerSquares.count { position.pieceAt(it)?.color == PieceColor.WHITE }
        val blackCenter = centerSquares.count { position.pieceAt(it)?.color == PieceColor.BLACK }
        val development = when {
            whiteCenter > blackCenter -> "الأبيض يسيطر على مربعات الوسط ($whiteCenter مقابل $blackCenter) مما يمنح قطعه مساحة أكبر."
            blackCenter > whiteCenter -> "الأسود يفرض وجوده في الوسط ($blackCenter مقابل $whiteCenter)؛ فكّر في تحدي المركز."
            else -> "صراع متكافئ على مربعات الوسط (d4, e4, d5, e5) — طوّر الفيلة والأحصنة نحو المربعات النشطة."
        }

        // Material & tactical alert
        val mat = position.materialBalance()
        val tactical = when {
            mat > 0 -> "توازن القوى لصالح الأبيض بفارق +$mat نقاط؛ تبسيط القطع يخدم المتفوق."
            mat < 0 -> "توازن القوى لصالح الأسود بفارق $mat نقاط؛ ابحث عن تعقيدات تكتيكية وهجوم مضاد."
            else -> "توازن تام في القطع — ابحث عن الشوكة أو التثبيت أو المربعات غير المحمية."
        }

        return CoachReport(
            headlineAr = headline,
            recommendationAr = rec,
            kingSafetyAr = kingSafety,
            developmentAr = development,
            tacticalAlertAr = tactical
        )
    }
}
