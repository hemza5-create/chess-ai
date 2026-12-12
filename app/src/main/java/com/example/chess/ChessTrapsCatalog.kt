package com.example.chess

data class ChessTrap(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val forSide: PieceColor,
    val openingAr: String,
    val ratingLevelAr: String,
    val movesSan: List<String>,
    val setupExplanationAr: String,
    val refutationAr: String
)

object ChessTrapsCatalog {
    val allTraps: List<ChessTrap> = listOf(
        ChessTrap(
            id = "trap_fried_liver",
            nameAr = "فخ الكبد المقلي",
            nameEn = "Fried Liver Attack",
            forSide = PieceColor.WHITE,
            openingAr = "الدفاع ذو الحصانين",
            ratingLevelAr = "شائع جداً",
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Nf6", "Ng5", "d5", "exd5", "Nxd5", "Nxf7", "Kxf7", "Qf3"),
            setupExplanationAr = "يضحي الأبيض بالحصان على f7 لسحب الملك الأسود إلى الوسط ثم يضغط بالوزير Qf3 على الملك والحصان المثبت على d5.",
            refutationAr = "لتفادي الفخ بالأسود، لا تأخذ Nxd5 بل العب 5...Na5 لإبعاد الفيل الأبيض ثم كسب المبادرة."
        ),
        ChessTrap(
            id = "trap_legals_mate",
            nameAr = "فخ مات ليغال",
            nameEn = "Légal's Mate",
            forSide = PieceColor.WHITE,
            openingAr = "دفاع فيليدور",
            ratingLevelAr = "كلاسيكي قاتل",
            movesSan = listOf("e4", "e5", "Nf3", "d6", "Bc4", "Bg4", "Nc3", "g6", "Nxe5", "Bxd1", "Bxf7", "Ke7", "Nd5"),
            setupExplanationAr = "يضحي الأبيض بوزيره على d1 بشكل مذهل مقابل كش مات إجبارية بالفيـل والحصانين في النقلة السابعة!",
            refutationAr = "عند لعب Nxe5، يجب على الأسود أخذ الحصان 5...dxe5 وعدم الطمع في الوزير على d1."
        ),
        ChessTrap(
            id = "trap_blackburne",
            nameAr = "فخ بلاكبيرن شيلينغ",
            nameEn = "Blackburne Shilling Gambit",
            forSide = PieceColor.BLACK,
            openingAr = "الافتتاح الإيطالي",
            ratingLevelAr = "مباغت بالأسود",
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Nd4", "Nxe5", "Qg5", "Nxf7", "Qxg2", "Rf1", "Qxe4", "Be2", "Nf3"),
            setupExplanationAr = "يترك الأسود بيدق e5 طعماً ثم يقتحم بالوزير Qg5 و Qxg2 لينهي المباراة بمات مختنقة عبر Nf3#!",
            refutationAr = "الأبيض يبطل الفخ ببساطة بأخذ الحصان 4.Nxd4 بدلاً من الطمع ببيدق e5."
        ),
        ChessTrap(
            id = "trap_englund",
            nameAr = "فخ مناورة إنجلوند",
            nameEn = "Englund Gambit Trap",
            forSide = PieceColor.BLACK,
            openingAr = "مناورة إنجلوند ضد d4",
            ratingLevelAr = "خطير في البليتز",
            movesSan = listOf("d4", "e5", "dxe5", "Nc6", "Nf3", "Qe7", "Bf4", "Qb4", "Bd2", "Qxb2", "Bc3", "Bb4", "Qd2", "Bxc3", "Qxc3", "Qc1"),
            setupExplanationAr = "يستدرج الأسود الفيل الأبيض إلى c3 ثم يثبته عبر Bb4 ويسقط بـ Qc1# في الممر الخلفي!",
            refutationAr = "بعد 4...Qb4+، أفضل رد للأبيض هو 5.Nc3 أو 6.Nc3 لحماية b2 والاحتفاظ بأفضلية ساحقة."
        ),
        ChessTrap(
            id = "trap_noahs_ark",
            nameAr = "فخ سفينة نوح",
            nameEn = "Noah's Ark Trap",
            forSide = PieceColor.BLACK,
            openingAr = "الافتتاح الإسباني",
            ratingLevelAr = "تكتيك استراتيجي",
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6", "Ba4", "d6", "d4", "b5", "Bb3", "Nxd4", "Nxd4", "exd4", "Qxd4", "c5", "Qd5", "Be6", "Qc6", "Bd7", "Qd5", "c4"),
            setupExplanationAr = "يغلق الأسود كل مخارج الفيل الأبيض على b3 بدفعتي c5 و c4 ليكسب قطعة كاملة في الافتتاح!",
            refutationAr = "لا يأخذ الأبيض بيدق d4 بالوزير (Qxd4) بل يلعب c3 أولاً ليفتح مهرباً للفيل على c2."
        ),
        ChessTrap(
            id = "trap_fishing_pole",
            nameAr = "فخ سنارة الصيد",
            nameEn = "Fishing Pole Trap",
            forSide = PieceColor.BLACK,
            openingAr = "الافتتاح الإسباني",
            ratingLevelAr = "هجومي شرس",
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "Nf6", "O-O", "Ng4", "h3", "h5", "hxg4", "hxg4"),
            setupExplanationAr = "يترك الأسود حصانه على g4 طعماً؛ إذا أخذه الأبيض يفتح العمود h للرخ والوزير لهجوم مات ساحق عبر Qh4!",
            refutationAr = "لا تقبل تضحية الحصان بـ hxg4؛ العب d3 أو d4 وتجاهل الطعم."
        ),
        ChessTrap(
            id = "trap_stafford",
            nameAr = "فخ مناورة ستافورد",
            nameEn = "Stafford Gambit Mate",
            forSide = PieceColor.BLACK,
            openingAr = "الدفاع الروسي",
            ratingLevelAr = "سريع ومفاجئ",
            movesSan = listOf("e4", "e5", "Nf3", "Nf6", "Nxe5", "Nc6", "Nxc6", "dxc6", "d3", "Bc5", "Bg5", "Nxe4", "Bxd8", "Bxf2", "Ke2", "Bg4"),
            setupExplanationAr = "يضحي الأسود بوزيره على d8 ليعاقب جشع الأبيض بكش مات مذهلة بالفيلين على f2 و g4!",
            refutationAr = "تجنب Bg5 المبكر؛ العب Be2 أو Nc3 لتأمين الملك قبل مهاجمة الحصان."
        ),
        ChessTrap(
            id = "trap_elephant",
            nameAr = "فخ مناورة الوزير (الفيل)",
            nameEn = "Queen's Gambit Elephant Trap",
            forSide = PieceColor.BLACK,
            openingAr = "مناورة الوزير المرفوضة",
            ratingLevelAr = "كلاسيكي متقن",
            movesSan = listOf("d4", "d5", "c4", "e6", "Nc3", "Nf6", "Bg5", "Nbd7", "cxd5", "exd5", "Nxd5", "Nxd5", "Bxd8", "Bb4", "Qd2", "Bxd2", "Kxd2", "Kxd8"),
            setupExplanationAr = "يسمح الأسود بأخذ d5 وكأنه خطأ، لكن بعد Bxd8 يرد الأسود بـ Bb4+ لاستعادة الوزير وكسب قطعة صافية!",
            refutationAr = "الأبيض يتجنب Nxd5 الفوري لأن الحصان في f6 ليس مثبتاً حقاً بسبب رد Bb4+."
        )
    )
}
