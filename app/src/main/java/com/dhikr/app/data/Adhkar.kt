package com.dhikr.app.data

import com.dhikr.app.util.ArabicText

/** The sections of the Adhkar page: the two daily wirds plus the curated misc library. */
enum class AdhkarPeriod(val key: String, val title: String, val shortLabel: String) {
    MORNING("morning", "أذكار الصباح", "الصباح"),
    EVENING("evening", "أذكار المساء", "المساء"),
    MISCELLANEOUS("misc", "أذكار متنوعة", "متنوعة");

    companion object {
        fun fromKey(key: String?): AdhkarPeriod = entries.firstOrNull { it.key == key } ?: MORNING
        fun fromKeyOrNull(key: String?): AdhkarPeriod? = entries.firstOrNull { it.key == key }
    }
}

/** A labelled part of a dhikr (used by al-Mu'awwidhat to list each surah separately). */
data class AdhkarSection(val title: String, val text: String)

/**
 * One dhikr of the catalog. Everything is bundled in the app: no network is used to show content.
 *
 * [counts] lists the valid targets for the dhikr (e.g. 3, or 10 and 100 for at-tahleel). The first
 * entry is the default. An empty list means the dhikr has no fixed number in the Sunnah: the label
 * is "بدون عدد محدد" and the counter runs without a goal.
 *
 * [occasion], [source], [sourceUrl] and [grade] are filled for the misc library items so every
 * entry carries its reference, grading and time/context. They stay null for the morning/evening
 * items whose wording was supplied verbatim.
 */
data class AdhkarItem(
    val id: String,
    val period: AdhkarPeriod,
    val order: Int,
    val title: String,
    val body: String = "",
    val sections: List<AdhkarSection> = emptyList(),
    val counts: List<Int> = emptyList(),
    val countLabel: String,
    val meaning: String,
    val virtue: String,
    val occasion: String? = null,
    val source: String? = null,
    val sourceUrl: String? = null,
    val grade: String? = null
) {
    /** Full text as read by the user; for al-Mu'awwidhat the three surahs are listed with names. */
    val text: String
        get() = if (sections.isEmpty()) body else sections.joinToString("\n\n") { "${it.title}\n${it.text}" }

    /** False for adhkar whose number is not fixed in the Sunnah (open-ended counting). */
    val hasFixedCount: Boolean get() = counts.isNotEmpty()

    /** First allowed count, or 0 when [hasFixedCount] is false. */
    val defaultCount: Int get() = counts.firstOrNull() ?: 0
}

/** A chosen dhikr + count pair, used as a goal (target) for the live counter. Null count = open. */
data class AdhkarGoal(val item: AdhkarItem, val count: Int?)

/** Plain-text share body: the dhikr itself followed by its virtue, source and grade when known. */
fun AdhkarItem.shareText(): String = buildString {
    append(title).append("\n\n")
    append(text).append("\n\n")
    if (virtue.isNotBlank()) append("الفضل: ").append(virtue).append("\n")
    if (!occasion.isNullOrBlank()) append("الوقت: ").append(occasion).append("\n")
    if (!source.isNullOrBlank()) append("المصدر: ").append(source).append("\n")
    if (!grade.isNullOrBlank()) append("الدرجة: ").append(grade).append("\n")
    append("\n— من تطبيق ذِكر")
}

/** Wording for a goal's repetition count, e.g. "بعدد ٣" or "بدون عدد محدد". */
fun goalCountPhrase(count: Int?): String =
    if (count == null) "بدون عدد محدد" else "بعدد ${ArabicText.formatNumber(count)}"

/** "مرة واحدة", "٣ مرات", "١٠٠ مرة" — Arabic number wording for a repetition count. */
fun countOptionLabel(count: Int): String = when {
    count == 1 -> "مرة واحدة"
    count in 3..10 -> "${ArabicText.formatNumber(count)} مرات"
    else -> "${ArabicText.formatNumber(count)} مرة"
}

/**
 * The morning and evening adhkar exactly as provided, with their counts, meaning and virtue.
 * The texts are kept verbatim and are never edited in code.
 */
object AdhkarCatalog {

    private val muawwidhat = listOf(
        AdhkarSection(
            title = "سورة الإخلاص",
            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n" +
                "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ."
        ),
        AdhkarSection(
            title = "سورة الفلق",
            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n" +
                "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ ۝ وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ."
        ),
        AdhkarSection(
            title = "سورة الناس",
            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n" +
                "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ."
        )
    )

    // ── Shared wording (identical for morning and evening) ────────────────────
    private const val MEANING_MUAWWIDHAT =
        "قراءة سور الإخلاص والفلق والناس لإعلان التوحيد والتحصّن بالله من كل شر خفي أو ظاهر."
    private const val VIRTUE_MUAWWIDHAT =
        "تُعدّ كفايةً وحماية شاملة للمسلم في يومه وليلته من مختلف الأذى والمخاطر."

    private const val MEANING_ISTIADHA =
        "اعتراف بربوبية الله وملكه المطلق لكل ما يُرى وما يغيب، وطلب النجاة من هوى النفس ومكايد الشيطان وشركه."
    private const val VIRTUE_ISTIADHA =
        "وصية نبوية لأبي بكر الصديق رضي الله عنه لمداومة الاستعاذة في الصباح والمساء وعند النوم، وقد صحّحها جمع من المحدثين."

    private const val MEANING_HAYYU_QAYYUM =
        "استغاثة صريحة بالله الحي القيوم لتدبير أمور الحياة كلها وعدم ترك الإنسان لقدراته المحدودة ولو لحظة واحدة."
    private const val VIRTUE_HAYYU_QAYYUM =
        "وصية نبوية لفاطمة رضي الله عنها بطلب الثبات وصلاح الشأن، وحسّنها بعض أهل العلم بشواهدها."

    private const val MEANING_HIFZ =
        "احتمَاءٌ باسم الله الأعظم الذي لا يقف أمامه ضرر مادي أو معنوي، مع استحضار كمال سمعه وعلمه."
    private const val VIRTUE_HIFZ =
        "سببٌ للوقاية من المفاجآت المؤذية طوال اليوم حتى المساء، وهو من الأذكار التي اعتمدها أهل العلم في التحصين."

    private const val MEANING_TAHLEEL =
        "تجديد كلمة التوحيد الخالصة وإثبات تمام القدرة والملك والحمد لله وحده."
    private const val VIRTUE_TAHLEEL =
        "من أعظم أذكار اليوم؛ ففي العدد الكبير (المئة) يُرجى له ثواب عظيم يشبه عتق الرقاب ومحو السيئات والحفظ من الشيطان، وتُذكر في كتب التخريج روايات متعددة للعدد (بين العشرة والمئة)."

    private const val MEANING_FITRA =
        "تجديد الانتماء العقدي الصافي للفطرة السليمة ولرسالة النبي محمد ﷺ ولحنفية إبراهيم عليه السلام."
    private const val VIRTUE_FITRA =
        "ذكر صباحي مأثور في مسند أحمد والسنن، وله عند أهل العلم كلام في تفاوت أسانيده بين التحسين والتضعيف."

    private const val MEANING_AFWA =
        "طلب الصفح والسلامة الشاملة في الدين والدنيا والأهل والمال، والحفظ من الجهات الست ومن الاغتيال أو الأذى المباغت."
    private const val VIRTUE_AFWA =
        "من أجمع أدعية العافية التي أوصى بها أهل العلم في الصباح والمساء، وصحّحها الألباني في تخريجه لأبي داود."

    private const val MEANING_MULK =
        "إظهار الافتقار الكامل لله وسؤال خير اليوم وما يتلوه، مع الاستعاذة من الكسل وسوء الكبر وعذاب القبر والنار."
    private const val VIRTUE_MULK =
        "أصل الذكر ثابت في صحيح مسلم بنحوه، وتنبّه كتب الشروح إلى تمييز الزيادات اللفظية التي قد تختلف من نسخة لأخرى."

    private const val MEANING_SAYYID =
        "إقرار بالعبودية ونعمة الخلق والاعتراف بالذنب مع طلب المغفرة التي لا يملكها غير الله."
    private const val VIRTUE_SAYYID =
        "أعظم صيغة للاستغفار في الصباح والمساء؛ من قالها بيقين وصدق فمات في يومه أو ليلته بُشّر بدخول الجنة كما في صحيح البخاري."

    private const val MEANING_THANA =
        "افتتاح اليوم بالثناء على الله والاعتراف بالوحدانية."
    private const val VIRTUE_THANA =
        "له أصل في السنة عن أبي هريرة بلفظٍ أقرب إلى الكمال في كتب التخريج (مثل أحمد والترمذي وابن حبان)، بينما يراعى في النشر الالتزام بالصيغة المعتبرة عند المحققين."

    private const val MEANING_TASBEEH =
        "تنزيه الله عن كل نقص مع حمده وشكره في آنٍ واحد."
    private const val VIRTUE_TASBEEH =
        "ذكر يسير اللفظ عظيم الأجر؛ يُرجى به تكفير الخطايا ولو كثرت، ولا يسبقه في الفضل إلا من أتى بمثله أو زاد عليه، وهو متفق عليه في الصحيحين."

    private const val BODY_ISTIADHA =
        "اللَّهُمَّ عَالِمَ الْغَيْبِ وَالشَّهَادَةِ، فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ، رَبَّ كُلِّ شَيْءٍ وَمَلِيكَهُ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَعُوذُ بِكَ مِنْ شَرِّ نَفْسِي، وَمِنْ شَرِّ الشَّيْطَانِ وَشِرْكِهِ، وَأَنْ أَقْتَرِفَ عَلَى نَفْسِي سُوءًا أَوْ أَجُرَّهُ إِلَى مُسْلِمٍ."
    private const val BODY_HAYYU_QAYYUM =
        "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ."
    private const val BODY_HIFZ =
        "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ، وَلَا فِي السَّمَاءِ، وَهُوَ السَّمِيعُ الْعَلِيمُ."
    private const val BODY_TAHLEEL =
        "لَا إِلَهَ إِلَّا اللَّهُ، وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ."
    private const val BODY_AFWA =
        "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي، وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي."
    private const val BODY_SAYYID =
        "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي، فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ."
    private const val BODY_TASBEEH = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ."

    val morning: List<AdhkarItem> = listOf(
        AdhkarItem(
            id = "morning:1",
            period = AdhkarPeriod.MORNING,
            order = 1,
            title = "المعوذات",
            sections = muawwidhat,
            counts = listOf(9),
            countLabel = "٣ مرات لكل سورة",
            meaning = MEANING_MUAWWIDHAT,
            virtue = VIRTUE_MUAWWIDHAT
        ),
        AdhkarItem(
            id = "morning:2",
            period = AdhkarPeriod.MORNING,
            order = 2,
            title = "دعاء الصباح",
            body = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = "إقرار بأن بداية اليوم ونهايته، والحياة والموت، والرجوع النهائي كلها بيد الله وحده.",
            virtue = "ترسيخ التوكل واليقين في القلب مع استهلال اليوم، وقد وردت في دواوين السنة كالأدب المفرد والترمذي مع اختلاف أهل العلم في ثبوت بعض صيغها."
        ),
        AdhkarItem(
            id = "morning:3",
            period = AdhkarPeriod.MORNING,
            order = 3,
            title = "دعاء الاستعاذة من شر النفس والشيطان",
            body = BODY_ISTIADHA,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_ISTIADHA,
            virtue = VIRTUE_ISTIADHA
        ),
        AdhkarItem(
            id = "morning:4",
            period = AdhkarPeriod.MORNING,
            order = 4,
            title = "دعاء يا حي يا قيوم",
            body = BODY_HAYYU_QAYYUM,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_HAYYU_QAYYUM,
            virtue = VIRTUE_HAYYU_QAYYUM
        ),
        AdhkarItem(
            id = "morning:5",
            period = AdhkarPeriod.MORNING,
            order = 5,
            title = "دعاء الحفظ",
            body = BODY_HIFZ,
            counts = listOf(3),
            countLabel = "٣ مرات",
            meaning = MEANING_HIFZ,
            virtue = VIRTUE_HIFZ
        ),
        AdhkarItem(
            id = "morning:6",
            period = AdhkarPeriod.MORNING,
            order = 6,
            title = "التهليل",
            body = BODY_TAHLEEL,
            counts = listOf(10, 100),
            countLabel = "١٠ مرات أو ١٠٠ مرة",
            meaning = MEANING_TAHLEEL,
            virtue = VIRTUE_TAHLEEL
        ),
        AdhkarItem(
            id = "morning:7",
            period = AdhkarPeriod.MORNING,
            order = 7,
            title = "دعاء الفطرة",
            body = "أَصْبَحْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ، حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ.",
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_FITRA,
            virtue = VIRTUE_FITRA
        ),
        AdhkarItem(
            id = "morning:8",
            period = AdhkarPeriod.MORNING,
            order = 8,
            title = "دعاء العفو والعافية",
            body = BODY_AFWA,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_AFWA,
            virtue = VIRTUE_AFWA
        ),
        AdhkarItem(
            id = "morning:9",
            period = AdhkarPeriod.MORNING,
            order = 9,
            title = "دعاء أصبحنا وأصبح الملك لله",
            body = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ.",
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_MULK,
            virtue = VIRTUE_MULK
        ),
        AdhkarItem(
            id = "morning:10",
            period = AdhkarPeriod.MORNING,
            order = 10,
            title = "سيد الاستغفار",
            body = BODY_SAYYID,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_SAYYID,
            virtue = VIRTUE_SAYYID
        ),
        AdhkarItem(
            id = "morning:11",
            period = AdhkarPeriod.MORNING,
            order = 11,
            title = "دعاء الثناء",
            body = "أَصْبَحْتُ أُثْنِي عَلَيْكَ حَمْدًا، وَأَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ.",
            counts = listOf(3),
            countLabel = "٣ مرات",
            meaning = MEANING_THANA,
            virtue = VIRTUE_THANA
        ),
        AdhkarItem(
            id = "morning:12",
            period = AdhkarPeriod.MORNING,
            order = 12,
            title = "التسبيح",
            body = BODY_TASBEEH,
            counts = listOf(100),
            countLabel = "١٠٠ مرة",
            meaning = MEANING_TASBEEH,
            virtue = VIRTUE_TASBEEH
        )
    )

    val evening: List<AdhkarItem> = listOf(
        AdhkarItem(
            id = "evening:1",
            period = AdhkarPeriod.EVENING,
            order = 1,
            title = "المعوذات",
            sections = muawwidhat,
            counts = listOf(9),
            countLabel = "٣ مرات لكل سورة",
            meaning = MEANING_MUAWWIDHAT,
            virtue = VIRTUE_MUAWWIDHAT
        ),
        AdhkarItem(
            id = "evening:2",
            period = AdhkarPeriod.EVENING,
            order = 2,
            title = "دعاء المساء",
            body = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = "إقرار بأن بداية اليوم ونهايته، والحياة والموت، والرجوع النهائي كلها بيد الله وحده.",
            virtue = "ترسيخ التوكل واليقين في القلب مع استهلال اليوم، وقد وردت في دواوين السنة كالأدب المفرد والترمذي مع اختلاف أهل العلم في ثبوت بعض صيغها."
        ),
        AdhkarItem(
            id = "evening:3",
            period = AdhkarPeriod.EVENING,
            order = 3,
            title = "دعاء الاستعاذة من شر النفس والشيطان",
            body = BODY_ISTIADHA,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_ISTIADHA,
            virtue = VIRTUE_ISTIADHA
        ),
        AdhkarItem(
            id = "evening:4",
            period = AdhkarPeriod.EVENING,
            order = 4,
            title = "دعاء يا حي يا قيوم",
            body = BODY_HAYYU_QAYYUM,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_HAYYU_QAYYUM,
            virtue = VIRTUE_HAYYU_QAYYUM
        ),
        AdhkarItem(
            id = "evening:5",
            period = AdhkarPeriod.EVENING,
            order = 5,
            title = "دعاء الحفظ",
            body = BODY_HIFZ,
            counts = listOf(3),
            countLabel = "٣ مرات",
            meaning = MEANING_HIFZ,
            virtue = VIRTUE_HIFZ
        ),
        AdhkarItem(
            id = "evening:6",
            period = AdhkarPeriod.EVENING,
            order = 6,
            title = "التهليل",
            body = BODY_TAHLEEL,
            counts = listOf(10, 100),
            countLabel = "١٠ مرات أو ١٠٠ مرة",
            meaning = MEANING_TAHLEEL,
            virtue = VIRTUE_TAHLEEL
        ),
        AdhkarItem(
            id = "evening:7",
            period = AdhkarPeriod.EVENING,
            order = 7,
            title = "دعاء الفطرة",
            body = "أَمْسَيْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ، حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ.",
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_FITRA,
            virtue = VIRTUE_FITRA
        ),
        AdhkarItem(
            id = "evening:8",
            period = AdhkarPeriod.EVENING,
            order = 8,
            title = "دعاء العفو والعافية",
            body = BODY_AFWA,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_AFWA,
            virtue = VIRTUE_AFWA
        ),
        AdhkarItem(
            id = "evening:9",
            period = AdhkarPeriod.EVENING,
            order = 9,
            title = "دعاء أمسينا وأمسى الملك لله",
            body = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ.",
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_MULK,
            virtue = VIRTUE_MULK
        ),
        AdhkarItem(
            id = "evening:10",
            period = AdhkarPeriod.EVENING,
            order = 10,
            title = "سيد الاستغفار",
            body = BODY_SAYYID,
            counts = listOf(1),
            countLabel = "مرة واحدة",
            meaning = MEANING_SAYYID,
            virtue = VIRTUE_SAYYID
        ),
        AdhkarItem(
            id = "evening:11",
            period = AdhkarPeriod.EVENING,
            order = 11,
            title = "دعاء الثناء",
            body = "أَمْسَيْتُ أُثْنِي عَلَيْكَ حَمْدًا، وَأَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ.",
            counts = listOf(3),
            countLabel = "٣ مرات",
            meaning = MEANING_THANA,
            virtue = VIRTUE_THANA
        ),
        AdhkarItem(
            id = "evening:12",
            period = AdhkarPeriod.EVENING,
            order = 12,
            title = "التسبيح",
            body = BODY_TASBEEH,
            counts = listOf(100),
            countLabel = "١٠٠ مرة",
            meaning = MEANING_TASBEEH,
            virtue = VIRTUE_TASBEEH
        )
    )

    /** The curated misc library lives in its own file so adding adhkar never touches this one. */
    val misc: List<AdhkarItem> = AdhkarMisc.items

    val all: List<AdhkarItem> = morning + evening + misc

    fun items(period: AdhkarPeriod): List<AdhkarItem> = when (period) {
        AdhkarPeriod.MORNING -> morning
        AdhkarPeriod.EVENING -> evening
        AdhkarPeriod.MISCELLANEOUS -> misc
    }

    fun byId(id: String?): AdhkarItem? = if (id == null) null else all.firstOrNull { it.id == id }

    /** The dhikr that follows [item] inside its own section, or null at the end of the section. */
    fun next(item: AdhkarItem): AdhkarItem? {
        val list = items(item.period)
        val index = list.indexOfFirst { it.id == item.id }
        return if (index >= 0 && index + 1 < list.size) list[index + 1] else null
    }

    /** The dhikr that precedes [item] inside its own section, or null at the start of the section. */
    fun previous(item: AdhkarItem): AdhkarItem? {
        val list = items(item.period)
        val index = list.indexOfFirst { it.id == item.id }
        return if (index > 0) list[index - 1] else null
    }

    /** Every selectable (dhikr, count) goal for a period. Open-ended adhkar have no goal entry. */
    fun goals(period: AdhkarPeriod): List<AdhkarGoal> =
        items(period).flatMap { item -> item.counts.map { AdhkarGoal(item, it) } }
}
