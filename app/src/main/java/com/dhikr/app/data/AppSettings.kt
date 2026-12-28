package com.dhikr.app.data

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "تلقائي"),
    LIGHT("light", "فاتح"),
    DARK("dark", "داكن");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class VibrationStrength(
    val key: String,
    val label: String,
    val durationMs: Long,
    val amplitude: Int
) {
    // Amplitudes and durations were raised in 1.1.2 and again in 1.3.0: inside a phone case the
    // previous pulses were easy to miss. STRONG now runs noticeably longer at the maximum amplitude
    // (255), so each tap is felt even through a cover.
    LIGHT("light", "خفيف", 20L, 150),
    MEDIUM("medium", "متوسط", 30L, 210),
    STRONG("strong", "قوي", 46L, 255);

    companion object {
        fun fromKey(key: String?): VibrationStrength = entries.firstOrNull { it.key == key } ?: STRONG
    }
}

enum class TasbeehTheme(
    val key: String,
    val title: String,
    val subtitle: String
) {
    CLASSIC("classic", "كلاسيكي", "دائرة خضراء بلمسة ذهبية هادئة"),
    MINIMAL("minimal", "بسيط", "خطوط نقية ومساحة مريحة للعين"),
    GEOMETRIC("geometric", "هندسي إسلامي", "نجمة ثمانية وزخارف هندسية دقيقة"),
    GLASS("glass", "زجاجي", "طبقات شفافة وألوان ناعمة متداخلة"),
    LUXE("luxe", "فخم", "أسود وذهبي بلمسة ملكية راقية"),
    BEADS("beads", "مسبحة تقليدية", "ثلاث وثلاثون خرزة تدور مع كل ذكر"),
    NIGHT("night", "ليلي", "سماء ليلية بهلال ونجوم ذهبية"),
    ROSE("rose", "ورد", "بتلات وردية ناعمة بلمسة ذهبية"),
    SEA("sea", "بحري", "أمواج هادئة بتدرّج أزرق"),
    SAND("sand", "رملي", "رمال دافئة وخطوط هادئة");

    companion object {
        fun fromKey(key: String?): TasbeehTheme = entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val tasbeehTheme: TasbeehTheme = TasbeehTheme.CLASSIC,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val vibrationStrength: VibrationStrength = VibrationStrength.STRONG,
    val goalHapticEnabled: Boolean = true,
    val showHijriDate: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val showTitle: Boolean = false,
    val defaultTarget: Int? = 33,
    // Daily adhkar reminders: off by default, each with its own time (minutes from midnight).
    val reminderMorningEnabled: Boolean = false,
    val reminderMorningMinute: Int = 390, // 06:30
    val reminderEveningEnabled: Boolean = false,
    val reminderEveningMinute: Int = 1080 // 18:00
) {
    companion object {
        val DEFAULT = AppSettings()
    }
}

/** Only morning and evening have reminders; the misc library has no schedule. */
val REMINDER_PERIODS: List<AdhkarPeriod> = listOf(AdhkarPeriod.MORNING, AdhkarPeriod.EVENING)

fun AppSettings.isReminderEnabled(period: AdhkarPeriod): Boolean = when (period) {
    AdhkarPeriod.MORNING -> reminderMorningEnabled
    AdhkarPeriod.EVENING -> reminderEveningEnabled
    AdhkarPeriod.MISCELLANEOUS -> false
}

fun AppSettings.reminderMinute(period: AdhkarPeriod): Int = when (period) {
    AdhkarPeriod.MORNING -> reminderMorningMinute
    AdhkarPeriod.EVENING -> reminderEveningMinute
    AdhkarPeriod.MISCELLANEOUS -> 0
}

object DhikrLimits {
    const val MAX_TITLE = 80
    const val MAX_DESCRIPTION = 300
    const val MAX_TARGET = 1_000_000
    const val TARGET_PRESETS = 1000
    const val HIJRI_OFFSET_LIMIT = 3
}
