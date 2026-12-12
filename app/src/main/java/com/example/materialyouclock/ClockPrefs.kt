package com.example.materialyouclock

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.core.content.ContextCompat

enum class DialShape(val label: String) {
    SCALLOPED("Волна (Pixel)"),
    CLOVER("Клевер"),
    SQUIRCLE("Сквиркл"),
    CIRCLE("Круг")
}

enum class ColorTheme(val label: String) {
    DYNAMIC_WALLPAPER("Material You (обои)"),
    TERRACOTTA("Терракота (пример)"),
    OCEAN("Океан"),
    FOREST("Лес"),
    LAVENDER("Лаванда"),
    MONOCHROME("Монохром"),
    CUSTOM("Свои цвета")
}

enum class SecondHandStyle(val label: String) {
    DOT("Точка (как на фото)"),
    CLASSIC("Классическая"),
    PILL("Штрих у края"),
    OFF("Скрыть")
}

enum class TickStyle(val label: String) {
    NONE("Без меток"),
    DOTS_4("4 точки"),
    DOTS_12("12 точек"),
    TICKS_12("12 штрихов")
}

enum class TapAction(val label: String) {
    OPEN_CLOCK("Открыть будильник"),
    OPEN_SETTINGS("Открыть настройки")
}

data class ClockConfig(
    val shape: DialShape = DialShape.SCALLOPED,
    val scallopLobes: Int = 12,
    val scallopDepth: Float = 0.065f,
    val theme: ColorTheme = ColorTheme.TERRACOTTA,
    val secondStyle: SecondHandStyle = SecondHandStyle.DOT,
    val tickStyle: TickStyle = TickStyle.NONE,
    val handThickness: Float = 1.0f,
    val handOutline: Boolean = true,
    val showDate: Boolean = true,
    val dateFormat: String = "EEE d",
    val dateSizeSp: Float = 15f,
    val tapAction: TapAction = TapAction.OPEN_CLOCK,
    // Custom colors (used when theme == CUSTOM)
    val customDialColor: Int = Color.parseColor("#E8E6E1"),
    val customHourColor: Int = Color.parseColor("#3B1600"),
    val customMinuteColor: Int = Color.parseColor("#9C3600"),
    val customSecondColor: Int = Color.parseColor("#C7C5C0"),
    val customDateColor: Int = Color.parseColor("#1D1B18"),
    val customTickColor: Int = Color.parseColor("#787570")
)

data class ResolvedColors(
    val dial: Int,
    val dialStroke: Int,
    val hourHand: Int,
    val minuteHand: Int,
    val handOutline: Int,
    val secondHand: Int,
    val dateText: Int,
    val ticks: Int
)

object ClockPrefs {
    private const val PREFS_NAME = "material_you_clock_prefs"

    fun save(context: Context, widgetId: Int, cfg: ClockConfig) {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val k = "w_${widgetId}_"
        p.putString("${k}shape", cfg.shape.name)
        p.putInt("${k}lobes", cfg.scallopLobes)
        p.putFloat("${k}depth", cfg.scallopDepth)
        p.putString("${k}theme", cfg.theme.name)
        p.putString("${k}second", cfg.secondStyle.name)
        p.putString("${k}ticks", cfg.tickStyle.name)
        p.putFloat("${k}thickness", cfg.handThickness)
        p.putBoolean("${k}outline", cfg.handOutline)
        p.putBoolean("${k}showDate", cfg.showDate)
        p.putString("${k}dateFmt", cfg.dateFormat)
        p.putFloat("${k}dateSize", cfg.dateSizeSp)
        p.putString("${k}tap", cfg.tapAction.name)
        p.putInt("${k}cDial", cfg.customDialColor)
        p.putInt("${k}cHour", cfg.customHourColor)
        p.putInt("${k}cMin", cfg.customMinuteColor)
        p.putInt("${k}cSec", cfg.customSecondColor)
        p.putInt("${k}cDate", cfg.customDateColor)
        p.putInt("${k}cTick", cfg.customTickColor)
        p.apply()
    }

    fun load(context: Context, widgetId: Int): ClockConfig {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val k = "w_${widgetId}_"
        val def = ClockConfig()
        return ClockConfig(
            shape = enumValueOfOrDefault(p.getString("${k}shape", null), def.shape),
            scallopLobes = p.getInt("${k}lobes", def.scallopLobes),
            scallopDepth = p.getFloat("${k}depth", def.scallopDepth),
            theme = enumValueOfOrDefault(p.getString("${k}theme", null), def.theme),
            secondStyle = enumValueOfOrDefault(p.getString("${k}second", null), def.secondStyle),
            tickStyle = enumValueOfOrDefault(p.getString("${k}ticks", null), def.tickStyle),
            handThickness = p.getFloat("${k}thickness", def.handThickness),
            handOutline = p.getBoolean("${k}outline", def.handOutline),
            showDate = p.getBoolean("${k}showDate", def.showDate),
            dateFormat = p.getString("${k}dateFmt", def.dateFormat) ?: def.dateFormat,
            dateSizeSp = p.getFloat("${k}dateSize", def.dateSizeSp),
            tapAction = enumValueOfOrDefault(p.getString("${k}tap", null), def.tapAction),
            customDialColor = p.getInt("${k}cDial", def.customDialColor),
            customHourColor = p.getInt("${k}cHour", def.customHourColor),
            customMinuteColor = p.getInt("${k}cMin", def.customMinuteColor),
            customSecondColor = p.getInt("${k}cSec", def.customSecondColor),
            customDateColor = p.getInt("${k}cDate", def.customDateColor),
            customTickColor = p.getInt("${k}cTick", cfgOrDefault(def.customTickColor))
        )
    }

    fun delete(context: Context, widgetId: Int) {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = "w_${widgetId}_"
        val editor = p.edit()
        p.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    private fun cfgOrDefault(v: Int): Int = v

    private inline fun <reified T : Enum<T>> enumValueOfOrDefault(name: String?, def: T): T {
        if (name == null) return def
        return try {
            enumValueOf<T>(name)
        } catch (_: IllegalArgumentException) {
            def
        }
    }

    fun resolveColors(context: Context, cfg: ClockConfig): ResolvedColors {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        return when (cfg.theme) {
            ColorTheme.DYNAMIC_WALLPAPER -> {
                if (isDark) {
                    val dial = ContextCompat.getColor(context, android.R.color.system_neutral1_800)
                    val hour = ContextCompat.getColor(context, android.R.color.system_accent1_200)
                    val minute = ContextCompat.getColor(context, android.R.color.system_accent3_200)
                    val second = ContextCompat.getColor(context, android.R.color.system_neutral2_500)
                    val text = ContextCompat.getColor(context, android.R.color.system_neutral1_100)
                    ResolvedColors(
                        dial = dial,
                        dialStroke = adjustAlpha(text, 0.08f),
                        hourHand = hour,
                        minuteHand = minute,
                        handOutline = dial,
                        secondHand = second,
                        dateText = text,
                        ticks = adjustAlpha(text, 0.35f)
                    )
                } else {
                    val dial = ContextCompat.getColor(context, android.R.color.system_neutral1_50)
                    val hour = ContextCompat.getColor(context, android.R.color.system_accent1_700)
                    val minute = ContextCompat.getColor(context, android.R.color.system_accent3_600)
                    val second = ContextCompat.getColor(context, android.R.color.system_neutral2_300)
                    val text = ContextCompat.getColor(context, android.R.color.system_neutral1_900)
                    ResolvedColors(
                        dial = dial,
                        dialStroke = adjustAlpha(text, 0.08f),
                        hourHand = hour,
                        minuteHand = minute,
                        handOutline = dial,
                        secondHand = second,
                        dateText = text,
                        ticks = adjustAlpha(text, 0.35f)
                    )
                }
            }

            ColorTheme.TERRACOTTA -> {
                val dial = Color.parseColor("#EAE8E3")
                ResolvedColors(
                    dial = dial,
                    dialStroke = Color.parseColor("#22000000"),
                    hourHand = Color.parseColor("#3B1600"),
                    minuteHand = Color.parseColor("#9C3600"),
                    handOutline = dial,
                    secondHand = Color.parseColor("#C7C5C0"),
                    dateText = Color.parseColor("#1D1B18"),
                    ticks = Color.parseColor("#663B1600")
                )
            }

            ColorTheme.OCEAN -> {
                val dial = Color.parseColor("#E3F0FA")
                ResolvedColors(
                    dial = dial,
                    dialStroke = Color.parseColor("#22003258"),
                    hourHand = Color.parseColor("#003258"),
                    minuteHand = Color.parseColor("#00639B"),
                    handOutline = dial,
                    secondHand = Color.parseColor("#7CA8C9"),
                    dateText = Color.parseColor("#001D36"),
                    ticks = Color.parseColor("#66003258")
                )
            }

            ColorTheme.FOREST -> {
                val dial = Color.parseColor("#E5F0E3")
                ResolvedColors(
                    dial = dial,
                    dialStroke = Color.parseColor("#220F3312"),
                    hourHand = Color.parseColor("#133817"),
                    minuteHand = Color.parseColor("#386A36"),
                    handOutline = dial,
                    secondHand = Color.parseColor("#94B391"),
                    dateText = Color.parseColor("#0B200D"),
                    ticks = Color.parseColor("#66133817")
                )
            }

            ColorTheme.LAVENDER -> {
                val dial = Color.parseColor("#F1EBF8")
                ResolvedColors(
                    dial = dial,
                    dialStroke = Color.parseColor("#22321B54"),
                    hourHand = Color.parseColor("#361B5E"),
                    minuteHand = Color.parseColor("#7348B5"),
                    handOutline = dial,
                    secondHand = Color.parseColor("#BBA5DB"),
                    dateText = Color.parseColor("#210D42"),
                    ticks = Color.parseColor("#66361B5E")
                )
            }

            ColorTheme.MONOCHROME -> {
                val dial = Color.parseColor("#202124")
                ResolvedColors(
                    dial = dial,
                    dialStroke = Color.parseColor("#33FFFFFF"),
                    hourHand = Color.parseColor("#E8EAED"),
                    minuteHand = Color.parseColor("#9AA0A6"),
                    handOutline = dial,
                    secondHand = Color.parseColor("#5F6368"),
                    dateText = Color.parseColor("#F1F3F4"),
                    ticks = Color.parseColor("#66E8EAED")
                )
            }

            ColorTheme.CUSTOM -> {
                ResolvedColors(
                    dial = cfg.customDialColor,
                    dialStroke = adjustAlpha(cfg.customDateColor, 0.12f),
                    hourHand = cfg.customHourColor,
                    minuteHand = cfg.customMinuteColor,
                    handOutline = cfg.customDialColor,
                    secondHand = cfg.customSecondColor,
                    dateText = cfg.customDateColor,
                    ticks = cfg.customTickColor
                )
            }
        }
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }
}
