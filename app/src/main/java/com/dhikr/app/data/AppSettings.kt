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
    // Amplitudes and durations were raised in 1.1.2: on real phones the previous values felt too
    // faint, especially the light and medium steps. STRONG now uses the vibrator's maximum (255).
    LIGHT("light", "خفيف", 14L, 110),
    MEDIUM("medium", "متوسط", 22L, 175),
    STRONG("strong", "قوي", 34L, 255);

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
    BEADS("beads", "مسبحة تقليدية", "ثلاث وثلاثون خرزة تدور مع كل ذكر");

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
    val defaultTarget: Int? = 33
) {
    companion object {
        val DEFAULT = AppSettings()
    }
}

object DhikrLimits {
    const val MAX_TITLE = 80
    const val MAX_DESCRIPTION = 300
    const val MAX_TARGET = 1_000_000
    const val TARGET_PRESETS = 1000
    const val HIJRI_OFFSET_LIMIT = 3
}
