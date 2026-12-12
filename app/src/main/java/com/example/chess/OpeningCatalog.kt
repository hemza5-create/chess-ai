package com.example.chess

enum class OpeningCategory(val titleAr: String) {
    ALL("الكل"),
    OPEN("مفتوحة"),
    SEMI_OPEN("نصف مفتوحة"),
    CLOSED("مغلقة"),
    INDIAN("دفاعات هندية"),
    FLANK("افتتاحيات الأجنحة")
}

data class ChessOpening(
    val id: String,
    val eco: String,
    val nameAr: String,
    val nameEn: String,
    val category: OpeningCategory,
    val movesSan: List<String>,
    val summaryAr: String,
    val keyIdeaAr: String,
    val commonTrapAr: String,
    val difficultyLabelAr: String
)

object OpeningCatalog {
    val allOpenings: List<ChessOpening> = listOf(
        ChessOpening(
            id = "italian_c50",
            eco = "C50",
            nameAr = "الافتتاح الإيطالي",
            nameEn = "Italian Game",
            category = OpeningCategory.OPEN,
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "c3", "Nf6", "d3"),
            summaryAr = "أحد أقدم وأشهر افتتاحيات الشطرنج؛ يركز على التطور السريع والسيطرة على الوسط وتهديد مربع f7.",
            keyIdeaAr = "تحضير الدفعة القوية d4 مع حماية التبييت القصير وبناء هجوم مرن على جناح الملك.",
            commonTrapAr = "احذر من فخ الكبد المقلي (Fried Liver) إذا لعب الأسود Nf6 مبكراً دون حساب Ng5.",
            difficultyLabelAr = "مناسب للجميع"
        ),
        ChessOpening(
            id = "ruy_lopez_c65",
            eco = "C65",
            nameAr = "الافتتاح الإسباني (روي لوبيز)",
            nameEn = "Ruy Lopez",
            category = OpeningCategory.OPEN,
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6", "Ba4", "Nf6", "O-O", "Be7"),
            summaryAr = "العمود الفقري لشطرنج الأساتذة الكبار لقرون، يضغط بشكل مستمر على المدافع عن بيدق e5.",
            keyIdeaAr = "بناء ضغط استراتيجي طويل الأمد على الوسط عبر Re1 و c3 و d4 وتقييد حرية الأسود.",
            commonTrapAr = "فخ نوح (Noah's Ark Trap) حيث يحاصر الأسود الفيل الأبيض على b3 ببيادق c5 و c4.",
            difficultyLabelAr = "متوسط — متقدم"
        ),
        ChessOpening(
            id = "sicilian_najdorf_b90",
            eco = "B90",
            nameAr = "الدفاع الصقلي (نايدورف)",
            nameEn = "Sicilian Defense: Najdorf",
            category = OpeningCategory.SEMI_OPEN,
            movesSan = listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6"),
            summaryAr = "أكثر الردود شراسة وطموحاً ضد 1.e4؛ يمنح الأسود هجوماً مضاداً حاداً على جناح الوزير.",
            keyIdeaAr = "منع القطع البيضاء من استخدام المربع b5 والتحضير للتوسع عبر e5 أو b5 على العمود c.",
            commonTrapAr = "التسرع بالتبييت القصير قد يعرّض الأسود لهجوم بيادق الإنجليزي (f3-g4-h4).",
            difficultyLabelAr = "متقدم"
        ),
        ChessOpening(
            id = "french_c00",
            eco = "C00",
            nameAr = "الدفاع الفرنسي",
            nameEn = "French Defense",
            category = OpeningCategory.SEMI_OPEN,
            movesSan = listOf("e4", "e6", "d4", "d5", "Nc3", "Nf6", "e5", "Nfd7", "f4", "c5"),
            summaryAr = "دفاع صلب واستراتيجي يتحدى مركز الأبيض مباشرة بهجوم جانبي على سلسلة البيادق.",
            keyIdeaAr = "تحطيم قاعدة سلسلة بيادق الأبيض عبر النقلة الحاسمة c5 وضغط Nc6 و Qb6 على d4.",
            commonTrapAr = "تجنّب حبس الفيل الأبيض المربعات (Bc8)؛ خطط لتفعيله أو تبديله عبر b6 و Ba6.",
            difficultyLabelAr = "متوسط"
        ),
        ChessOpening(
            id = "caro_kann_b12",
            eco = "B12",
            nameAr = "دفاع كارو-كان",
            nameEn = "Caro-Kann Defense",
            category = OpeningCategory.SEMI_OPEN,
            movesSan = listOf("e4", "c6", "d4", "d5", "Nc3", "dxe4", "Nxe4", "Bf5", "Ng3", "Bg6"),
            summaryAr = "خيار الأساتذة للصلابة الهيكلية؛ يتفادى مشكلة الفيل المحبوس في الدفاع الفرنسي.",
            keyIdeaAr = "إخراج الفيل إلى f5 قبل لعب e6، والانتقال إلى نهايات أدوار متفوقة بهيكل بيادق نظيف.",
            commonTrapAr = "احذر فخ المات الخانق Nd6# إذا لعبت Nd7 قبل تأمين مربع e6.",
            difficultyLabelAr = "مبتدئ — متقدم"
        ),
        ChessOpening(
            id = "queens_gambit_d06",
            eco = "D06",
            nameAr = "مناورة الوزير",
            nameEn = "Queen's Gambit",
            category = OpeningCategory.CLOSED,
            movesSan = listOf("d4", "d5", "c4", "e6", "Nc3", "Nf6", "Bg5", "Be7", "e3", "O-O"),
            summaryAr = "افتتاح كلاسيكي يعرض فيه الأبيض بيدق الجناح c4 لإبعاد بيدق الوسط الأسود d5.",
            keyIdeaAr = "السيطرة الكاملة على المركز واستغلال العمود c المفتوح والضغط على جناح الوزير.",
            commonTrapAr = "فخ الفيل في مناورة الوزير المرفوضة: محاولة الاحتفاظ ببيدق c4 بالأسود تؤدي لخسارة قطعة.",
            difficultyLabelAr = "مناسب للجميع"
        ),
        ChessOpening(
            id = "london_system_d02",
            eco = "D02",
            nameAr = "نظام لندن",
            nameEn = "London System",
            category = OpeningCategory.CLOSED,
            movesSan = listOf("d4", "d5", "Bf4", "Nf6", "e3", "e6", "Nf3", "c5", "c3", "Nc6"),
            summaryAr = "نظام عملي متماسك يمكن لعبه ضد معظم ردود الأسود دون حفظ تفريعات نظرية طويلة.",
            keyIdeaAr = "بناء هرم بيادق صلب (c3-d4-e3) مع فيل نشط خارج السلسلة وهجوم تدريجي على مربع e5.",
            commonTrapAr = "لا تغفل عن رد الأسود المبكر Qb6 الذي يهاجم بيدق b2 غير المحمي.",
            difficultyLabelAr = "مبتدئ — متوسط"
        ),
        ChessOpening(
            id = "kings_indian_e60",
            eco = "E60",
            nameAr = "دفاع الملك الهندي",
            nameEn = "King's Indian Defense",
            category = OpeningCategory.INDIAN,
            movesSan = listOf("d4", "Nf6", "c4", "g6", "Nc3", "Bg7", "e4", "d6", "Nf3", "O-O", "Be2", "e5"),
            summaryAr = "دفاع ديناميكي خارق يسمح للأبيض ببناء وسط عريض ثم يشن عليه هجوماً عاصفاً على جناح الملك.",
            keyIdeaAr = "تفعيل الفيل الفيانكيتو على g7 وإطلاق عاصفة البيادق f5-f4-g5 ضد ملك الأبيض.",
            commonTrapAr = "إذا أغلق الأبيض الوسط بـ d5، يجب أن يبدأ الأسود الهجوم بـ f5 فوراً قبل أن يكتسح الأبيض جناح الوزير.",
            difficultyLabelAr = "متقدم"
        ),
        ChessOpening(
            id = "nimzo_indian_e20",
            eco = "E20",
            nameAr = "الدفاع النيمزو-هندي",
            nameEn = "Nimzo-Indian Defense",
            category = OpeningCategory.INDIAN,
            movesSan = listOf("d4", "Nf6", "c4", "e6", "Nc3", "Bb4", "e3", "O-O", "Bd3", "d5"),
            summaryAr = "من أمتن الدفاعات في تاريخ الشطرنج؛ يثبت الحصان الأبيض ويسيطر على المربع الحاسم e4.",
            keyIdeaAr = "إضعاف هيكل بيادق الأبيض (بيادق c المضاعفة) والسيطرة الديناميكية على المربعات السوداء.",
            commonTrapAr = "التخلي عن زوج الفيلة يتطلب تعويضاً فورياً بالضغط على بيدق c4 الثابت.",
            difficultyLabelAr = "متوسط — متقدم"
        ),
        ChessOpening(
            id = "english_a10",
            eco = "A10",
            nameAr = "الافتتاح الإنجليزي",
            nameEn = "English Opening",
            category = OpeningCategory.FLANK,
            movesSan = listOf("c4", "e5", "Nc3", "Nf6", "g3", "d5", "cxd5", "Nxd5", "Bg2"),
            summaryAr = "افتتاح جناح استراتيجي يسيطر على المربع d5 من الجنب ويتحول غالباً إلى صقلي معكوس بنقلة إضافية.",
            keyIdeaAr = "نشر الفيل على القطر الطويل g2 وبناء ضغط جانبي مرن مع إبقاء الخيارات الوسطى مفتوحة.",
            commonTrapAr = "مراقبة دفع الأسود المبكر e4 لإزعاج الحصان الأبيض قبل إكمال التطور.",
            difficultyLabelAr = "متوسط"
        ),
        ChessOpening(
            id = "scotch_c45",
            eco = "C45",
            nameAr = "الافتتاح الإسكتلندي",
            nameEn = "Scotch Game",
            category = OpeningCategory.OPEN,
            movesSan = listOf("e4", "e5", "Nf3", "Nc6", "d4", "exd4", "Nxd4", "Bc5", "Be3", "Qf6"),
            summaryAr = "افتتاح مباشر وهجومي يفتح الوسط في النقلة الثالثة لتفادي تعقيدات الإسباني.",
            keyIdeaAr = "كسب مساحة فورية في الوسط وتطوير سريع للقطع نحو هجوم تكتيكي مفتوح.",
            commonTrapAr = "على الأسود الانتباه من أخذ d4 بشكل خاطئ يسمح للأبيض بهيمنة مركزية كاملة.",
            difficultyLabelAr = "مبتدئ — متوسط"
        ),
        ChessOpening(
            id = "slav_d10",
            eco = "D10",
            nameAr = "الدفاع السلافي",
            nameEn = "Slav Defense",
            category = OpeningCategory.CLOSED,
            movesSan = listOf("d4", "d5", "c4", "c6", "Nf3", "Nf6", "Nc3", "dxc4", "a4", "Bf5"),
            summaryAr = "دفاع صلب للغاية ضد مناورة الوزير يدعم بيدق d5 ببيدق c6 مع إبقاء طريق فيل c8 مفتوحاً.",
            keyIdeaAr = "تحقيق توازن مثالي بين الصلابة الدفاعية ونشاط الفيل الفاتح خارج سلسلة البيادق.",
            commonTrapAr = "عدم لعب a4 من الأبيض يسمح للأسود بحماية بيدق c4 الإضافي عبر b5.",
            difficultyLabelAr = "متوسط"
        ),
        ChessOpening(
            id = "vienna_c25",
            eco = "C25",
            nameAr = "افتتاح فيينا",
            nameEn = "Vienna Game",
            category = OpeningCategory.OPEN,
            movesSan = listOf("e4", "e5", "Nc3", "Nf6", "f4", "d5", "fxe5", "Nxe4", "Nf3"),
            summaryAr = "افتتاح هجومي مخادع يؤخر Nf3 لفتح المجال أمام دفعة f4 الشرسة (مناورة فيينا).",
            keyIdeaAr = "فتح العمود f للرخ بعد التبييت والضغط المباشر على مربع f7 ومركز الأسود.",
            commonTrapAr = "رد الأسود الخاطئ exf4 بعد مناورة فيينا يمنح الأبيض تفوقاً ساحقاً بعد e5!",
            difficultyLabelAr = "مبتدئ — متوسط"
        ),
        ChessOpening(
            id = "scandinavian_b01",
            eco = "B01",
            nameAr = "الدفاع الإسكندنافي",
            nameEn = "Scandinavian Defense",
            category = OpeningCategory.SEMI_OPEN,
            movesSan = listOf("e4", "d5", "exd5", "Qxd5", "Nc3", "Qa5", "d4", "Nf6", "Nf3", "Bf5"),
            summaryAr = "رد فوري ومباشر يكسر روتين 1.e4 من النقلة الأولى ويفرض بنية بيادق واضحة.",
            keyIdeaAr = "تطوير الفيل والقطع الخفيفة بسهولة ثم التبييت الطويل مع بنية متينة خالية من الضعف.",
            commonTrapAr = "لا تترك الوزير معرضاً لكشوفات مكشوفة؛ المربع الآمن الكلاسيكي هو Qa5 أو Qd6.",
            difficultyLabelAr = "مبتدئ"
        ),
        ChessOpening(
            id = "petrov_c42",
            eco = "C42",
            nameAr = "دفاع بتروف (الدفاع الروسي)",
            nameEn = "Petrov's Defense",
            category = OpeningCategory.OPEN,
            movesSan = listOf("e4", "e5", "Nf3", "Nf6", "Nxe5", "d6", "Nf3", "Nxe4", "d4", "d5"),
            summaryAr = "دفاع متماثل شديد الصلابة يعتمده أبطال العالم لإحباط خطط الأبيض الهجومية.",
            keyIdeaAr = "الهجوم المضاد على بيدق e4 مباشرة وتفكيك أي مبادرة بيضاء مبكرة.",
            commonTrapAr = "خطأ فادح شائع: لعب Nxe4 فوراً بدلاً من d6 يسمح للأبيض بـ Qe2 وكسب قطعة!",
            difficultyLabelAr = "متوسط"
        ),
        ChessOpening(
            id = "reti_a04",
            eco = "A04",
            nameAr = "افتتاح ريتي",
            nameEn = "Réti Opening",
            category = OpeningCategory.FLANK,
            movesSan = listOf("Nf3", "d5", "c4", "e6", "g3", "Nf6", "Bg2", "Be7", "O-O", "O-O"),
            summaryAr = "رائد المدرسة فوق الحديثة؛ يسيطر على المركز عن بُعد بالقطع بدلاً من احتلاله فوراً بالبيادق.",
            keyIdeaAr = "مرونة قصوى في التحول لأي بنية مفضلة وتدمير مركز الأسود بضربات جانبية دقيقة.",
            commonTrapAr = "احسب دائماً دفع الأسود d4 لإغلاق القطر الطويل وحضّر الرد b4 أو e3.",
            difficultyLabelAr = "متوسط — متقدم"
        )
    )
}
