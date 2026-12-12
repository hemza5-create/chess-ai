package com.example.chess

data class ChessPuzzle(
    val id: String,
    val titleAr: String,
    val themeAr: String,
    val rating: Int,
    val fen: String,
    /** Alternating player move, opponent forced reply, player move... (odd length >= 1) */
    val solutionUci: List<String>,
    val hintAr: String
)

object PuzzleCatalog {
    val allPuzzles: List<ChessPuzzle> = listOf(
        ChessPuzzle(
            id = "puz_001",
            titleAr = "كش مات الممر الخلفي",
            themeAr = "كش مات في نقلة",
            rating = 850,
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d1d8"),
            hintAr = "استغل انحباس الملك الأسود خلف بيادقه بالرخ على الصف الثامن."
        ),
        ChessPuzzle(
            id = "puz_002",
            titleAr = "مات نابليون السريعة",
            themeAr = "كش مات في نقلة",
            rating = 880,
            fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            hintAr = "المربع f7 هو أضعف نقطة في دفاع الأسود، والوزير مدعوم بالفيل."
        ),
        ChessPuzzle(
            id = "puz_003",
            titleAr = "مات الوزير والملك",
            themeAr = "نهايات الأدوار",
            rating = 920,
            fen = "7k/5K2/8/8/8/8/6Q1/8 w - - 0 1",
            solutionUci = listOf("g2g7"),
            hintAr = "قرّب الوزير أمام الملك الأسود بحماية ملكك."
        ),
        ChessPuzzle(
            id = "puz_004",
            titleAr = "مات السلم بالرخين",
            themeAr = "كش مات في نقلة",
            rating = 950,
            fen = "3k4/R7/8/8/8/8/1R6/6K1 w - - 0 1",
            solutionUci = listOf("b2b8"),
            hintAr = "الرخ الأول يقطع الصف السابع؛ أنزل الرخ الثاني على الصف الثامن."
        ),
        ChessPuzzle(
            id = "puz_005",
            titleAr = "مات القطر القاتل",
            themeAr = "كش مات في نقلة",
            rating = 1020,
            fen = "r4rk1/pp3p1p/2p2Q2/8/8/8/PBP2PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("f6g7"),
            hintAr = "الفيل على b2 يساند الوزير لإنهاء المباراة على g7."
        ),
        ChessPuzzle(
            id = "puz_006",
            titleAr = "الترقية الحاسمة",
            themeAr = "نهايات الأدوار",
            rating = 1080,
            fen = "2k5/4P3/2K5/8/8/8/8/8 w - - 0 1",
            solutionUci = listOf("e7e8q"),
            hintAr = "رقِّ البيدق إلى وزير مع كش مات فوري بفضل سيطرة ملكك."
        ),
        ChessPuzzle(
            id = "puz_007",
            titleAr = "المات المختنق بالحصان",
            themeAr = "كش مات في نقلة",
            rating = 1150,
            fen = "6rk/6pp/8/6N1/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("g5f7"),
            hintAr = "الملك الأسود محاصر بقطعه؛ الحصان وحده يكفي للمات!"
        ),
        ChessPuzzle(
            id = "puz_008",
            titleAr = "شوكة الحصان الملكية",
            themeAr = "شوكة الحصان",
            rating = 1220,
            fen = "5rk1/pp3ppp/2q5/3N4/8/8/PPP2PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("d5e7", "g8h8", "e7c6"),
            hintAr = "ابحث عن قفزة حصان تهدد الملك والوزير معاً في نقلة واحدة."
        ),
        ChessPuzzle(
            id = "puz_009",
            titleAr = "السيخ القاتل بالفيل",
            themeAr = "السيخ والتثبيت",
            rating = 1280,
            fen = "8/B4ppp/5k2/8/8/2q1P3/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("a7d4"),
            hintAr = "أعطِ كشاً بالفيـل على المربع d4 لمهاجمة الملك والوزير معاً بحماية البيدق."
        ),
        ChessPuzzle(
            id = "puz_010",
            titleAr = "تضحية الوزير للممر الخلفي",
            themeAr = "التضحية بالوزير",
            rating = 1350,
            fen = "2r1r1k1/5ppp/8/8/8/8/4QPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "c8e8", "e1e8"),
            hintAr = "ضحِّ بالوزير على e8 لإجبار الرخ الأسود على التخلي عن الدفاع."
        ),
        ChessPuzzle(
            id = "puz_011",
            titleAr = "مات العربية الكلاسيكية",
            themeAr = "كش مات في نقلة",
            rating = 1420,
            fen = "7k/R7/5N2/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("a7h7"),
            hintAr = "الحصان في f6 يسيطر على g8 ويحمي المربع h7 للرخ."
        ),
        ChessPuzzle(
            id = "puz_012",
            titleAr = "مات أنستازيا الخالدة",
            themeAr = "كش مات في نقلتين",
            rating = 1520,
            fen = "5r1k/pp2N1pp/8/7Q/8/4R3/PPP3PP/6K1 w - - 0 1",
            solutionUci = listOf("h5h7", "h8h7", "e3h3"),
            hintAr = "ضحِّ بالوزير على h7 لفتح العمود للرخ، بينما يمنع الحصان هروب الملك."
        ),
        ChessPuzzle(
            id = "puz_013",
            titleAr = "مات الأوبرا (بول مورفي 1858)",
            themeAr = "التضحية بالوزير",
            rating = 1600,
            fen = "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 1 16",
            solutionUci = listOf("b3b8", "d7b8", "d1d8"),
            hintAr = "ضحِّ بالوزير على b8 لإبعاد الحصان المدافع ثم أنزل الرخ للمات!"
        ),
        ChessPuzzle(
            id = "puz_014",
            titleAr = "مات بودن بالفيـلين المتقاطعين",
            themeAr = "كش مات في نقلتين",
            rating = 1720,
            fen = "2kr4/pp1n1ppp/2p5/8/5B2/2Q5/PPP2PPP/2KR1B2 w - - 0 1",
            solutionUci = listOf("c3c6", "b7c6", "f1a6"),
            hintAr = "ضحِّ بالوزير على c6 لفتح القطر a6-c8 أمام الفيل الأبيض."
        ),
        ChessPuzzle(
            id = "puz_015",
            titleAr = "إرث فيليدور (مات الخنق الشهير)",
            themeAr = "التضحية بالوزير",
            rating = 1920,
            fen = "5r1k/pp4pp/7N/8/8/1Q6/PPP3PP/6K1 w - - 0 1",
            solutionUci = listOf("b3g8", "f8g8", "h6f7"),
            hintAr = "ضحِّ بالوزير على g8 لحبس الملك الأسود بالرخ ثم وجّه الضربة بالحصان!"
        )
    )
}
