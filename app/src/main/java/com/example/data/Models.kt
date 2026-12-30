package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.BombEnd
import com.example.ui.theme.BombStart
import com.example.ui.theme.CharadesEnd
import com.example.ui.theme.CharadesStart
import com.example.ui.theme.HeadsUpEnd
import com.example.ui.theme.HeadsUpStart
import com.example.ui.theme.OutOfBoxEnd
import com.example.ui.theme.OutOfBoxStart
import com.example.ui.theme.WouldYouRatherEnd
import com.example.ui.theme.WouldYouRatherStart
import com.example.ui.theme.WrongAnswerEnd
import com.example.ui.theme.WrongAnswerStart

enum class GameId(val routeKey: String) {
    OUT_OF_BOX("out_of_box"),
    ANSWER_WRONG("answer_wrong"),
    CHARADES("charades"),
    HEADS_UP("heads_up"),
    WOULD_YOU_RATHER("would_you_rather"),
    BOMB("bomb")
}

enum class GameFilter(val label: String) {
    ALL("الكل"),
    DEDUCTION("ذكاء وتمويه"),
    SPEED("سرعة وضحك"),
    ACTING("تمثيل وتخمين")
}

enum class WrongAnswerMode(val title: String, val description: String) {
    PARTY("وضع الحفلة", "أكثر لاعب يجمع إجابات خاطئة صحيحة خلال الجولات يفوز!"),
    SURVIVAL("وضع البقاء", "لكل لاعب 3 قلوب؛ الخطأ أو التأخر ينقص قلباً وآخر صامد يفوز!")
}

data class GameInfo(
    val id: GameId,
    val title: String,
    val subtitle: String,
    val playersLabel: String,
    val durationLabel: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val filter: GameFilter,
    val badge: String?,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector,
    val rules: List<String>,
    val categories: List<String> = emptyList()
)

data class Player(
    val id: Int,
    val name: String,
    val colorIndex: Int,
    val score: Int = 0,
    val lives: Int = 3
)

data class WrongAnswerQuestion(
    val question: String,
    val correctAnswerHint: String,
    val funnyWrongExample: String
)

data class WouldYouRatherPrompt(
    val id: Int,
    val optionA: String,
    val optionB: String,
    val category: String
)

data class AppSettings(
    val isDarkMode: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val savedPlayers: List<String> = defaultPlayerNames(),
    val totalRoundsPlayed: Int = 0
)

fun defaultPlayerNames(): List<String> = listOf("أحمد", "سارة", "خالد", "نورة")

val ALL_GAMES: List<GameInfo> = listOf(
    GameInfo(
        id = GameId.OUT_OF_BOX,
        title = "برا الموضوع",
        subtitle = "اكشف الشخص الذي لا يعرف الكلمة السرية!",
        playersLabel = "٣ - ١٠ لاعبين",
        durationLabel = "٥-١٠ دقائق",
        minPlayers = 3,
        maxPlayers = 10,
        filter = GameFilter.DEDUCTION,
        badge = "الأكثر شعبية",
        startColor = OutOfBoxStart,
        endColor = OutOfBoxEnd,
        icon = Icons.Rounded.VisibilityOff,
        rules = listOf(
            "مرر الهاتف على كل لاعب ليرى دوره بسرية تامة.",
            "جميع اللاعبين يعرفون الكلمة السرية إلا شخصاً واحداً (برا الموضوع).",
            "تناوبوا في طرح أسئلة ذكية دون كشف الكلمة مباشرة.",
            "بعد انتهاء الوقت، صوّتوا لمن تشكّون أنه برا الموضوع!",
            "إذا انكشف، يحصل على فرصة أخيرة لتخمين الكلمة السرية من 8 خيارات."
        ),
        categories = listOf("عشوائي", "أكلات", "حيوانات", "أماكن", "مهن", "أشياء يومية")
    ),
    GameInfo(
        id = GameId.ANSWER_WRONG,
        title = "جاوب غلط",
        subtitle = "ممنوع الإجابة الصحيحة... جاوب غلط وبسرعة!",
        playersLabel = "٣ - ١٠ لاعبين",
        durationLabel = "٣-٧ دقائق",
        minPlayers = 3,
        maxPlayers = 10,
        filter = GameFilter.SPEED,
        badge = "ضحك متواصل",
        startColor = WrongAnswerStart,
        endColor = WrongAnswerEnd,
        icon = Icons.Rounded.Psychology,
        rules = listOf(
            "اقرأ السؤال بسرعة للاعب صاحب الدور.",
            "يجب عليه الإجابة بإجابة خاطئة تماماً قبل انتهاء العداد!",
            "الإجابة الصحيحة أو التكرار أو التردد تعتبر خطأ عليه.",
            "في وضع الحفلة: يجمع اللاعب نقاطاً عن كل إجابة خاطئة ذكية.",
            "في وضع البقاء: لكل لاعب 3 قلوب، وآخر صامد يتوّج بطلاً!"
        ),
        categories = listOf("ثقافة عامة", "معلومات يومية")
    ),
    GameInfo(
        id = GameId.CHARADES,
        title = "ولا كلمة",
        subtitle = "مثّل الكلمة بدون صوت وخلّ فريقك يخمنها!",
        playersLabel = "فريقين (٢ - ١٠)",
        durationLabel = "٥-١٢ دقيقة",
        minPlayers = 2,
        maxPlayers = 10,
        filter = GameFilter.ACTING,
        badge = "للفرق",
        startColor = CharadesStart,
        endColor = CharadesEnd,
        icon = Icons.Rounded.TheaterComedy,
        rules = listOf(
            "ينقسم الجميع إلى فريقين: الفريق الأزرق والفريق البرتقالي.",
            "يقوم ممثل واحد من الفريق بقراءة الكلمة سراً ثم تمثيلها بالإشارة فقط.",
            "ممنوع الكلام أو إصدار أصوات أو الإشارة لحروف!",
            "كل كلمة يخمنها الفريق قبل انتهاء المؤقت تمنحهم نقطة.",
            "أعلى فريق في مجموع النقاط بعد الجولات يفوز بالكأس!"
        ),
        categories = listOf("عشوائي", "أفلام ومسلسلات", "أفعال وحركات", "مهن", "حيوانات", "أمثال عربية")
    ),
    GameInfo(
        id = GameId.HEADS_UP,
        title = "على راسك",
        subtitle = "حط الجوال على جبهتك وخلهم يلمّحون لك!",
        playersLabel = "٢ - ١٠ لاعبين",
        durationLabel = "٦٠-٩٠ ثانية",
        minPlayers = 2,
        maxPlayers = 10,
        filter = GameFilter.ACTING,
        badge = "بالميلان",
        startColor = HeadsUpStart,
        endColor = HeadsUpEnd,
        icon = Icons.Rounded.ScreenRotation,
        rules = listOf(
            "ضع الهاتف على جبهتك وشاشته موجهة نحو أصدقائك.",
            "يصف أصدقاؤك الكلمة دون ذكرها أو ترجمتها.",
            "عند الإجابة الصحيحة: أمِل الهاتف للأسفل (أو اضغط زر صح).",
            "للتخطي: أمِل الهاتف للأعلى (أو اضغط زر تخطي).",
            "اجمع أكبر عدد ممكن من الكلمات الصحيحة قبل نفاد الوقت!"
        ),
        categories = listOf("عشوائي", "أكلات عربية", "دول ومدن", "رياضات", "شخصيات ومشاهير", "أشياء في البيت")
    ),
    GameInfo(
        id = GameId.WOULD_YOU_RATHER,
        title = "لو خيروك",
        subtitle = "خيارات صعبة ومضحكة تشعل النقاش في الجمعة!",
        playersLabel = "٢+ لاعبين",
        durationLabel = "مفتوح",
        minPlayers = 2,
        maxPlayers = 20,
        filter = GameFilter.DEDUCTION,
        badge = "نقاش",
        startColor = WouldYouRatherStart,
        endColor = WouldYouRatherEnd,
        icon = Icons.Rounded.CompareArrows,
        rules = listOf(
            "يظهر سؤال بخيارين صعبين أو طريفين.",
            "على كل لاعب أن يختار خياراً واحداً ويدافع عن رأيه!",
            "استخدموا أزرار التصويت الجماعي لحساب النتيجة فوراً.",
            "يمكنكم حفظ الأسئلة المفضلة أو التبديل لسؤال عشوائي في أي لحظة."
        ),
        categories = listOf("الكل", "مضحك", "حياة ومغامرة", "أكل وسفر")
    ),
    GameInfo(
        id = GameId.BOMB,
        title = "القنبلة",
        subtitle = "اذكر مثالاً ومرر الهاتف قبل أن تنفجر!",
        playersLabel = "٢ - ١٢ لاعب",
        durationLabel = "سريع وحماسي",
        minPlayers = 2,
        maxPlayers = 12,
        filter = GameFilter.SPEED,
        badge = "حماس",
        startColor = BombStart,
        endColor = BombEnd,
        icon = Icons.Rounded.FlashOn,
        rules = listOf(
            "تظهر فئة عشوائية في منتصف الشاشة وتبدأ القنبلة بالعدّ السري.",
            "اللاعب الذي يحمل الهاتف يجب أن يذكر إجابة صحيحة وغير مكررة.",
            "بعد الإجابة مباشرة اضغط (تم! مرر) وأعطِ الهاتف للي بعدك.",
            "الوقت العشوائي غير معروف... من تنفجر بيده يخسر الجولة!"
        ),
        categories = listOf("الكل")
    )
)

fun gameInfoById(id: GameId): GameInfo = ALL_GAMES.first { it.id == id }
