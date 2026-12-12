package com.example.materialyouclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ClockConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var config: ClockConfig
    private lateinit var previewView: ClockPreviewView

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            previewView.invalidate()
            handler.postDelayed(this, 250L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)

        setResult(Activity.RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If opened from launcher, edit widget #0 (default template) or first active widget
        val storageId = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) appWidgetId else 0
        config = ClockPrefs.load(this, storageId)

        buildUi(storageId)
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildUi(storageId: Int) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
        }

        val toolbar = MaterialToolbar(this).apply {
            title = "Настройка часов Material You"
        }
        root.addView(toolbar)

        // Live Preview Card
        val previewCard = MaterialCardView(this).apply {
            radius = dp(24).toFloat()
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(230)
            ).apply {
                setMargins(dp(16), dp(8), dp(16), dp(8))
            }
            layoutParams = lp
        }
        previewView = ClockPreviewView(this)
        previewView.updateConfig(config)
        previewCard.addView(
            previewView,
            FrameLayout.LayoutParams(dp(200), dp(200), Gravity.CENTER)
        )
        root.addView(previewCard)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }
        scroll.addView(content)
        root.addView(scroll)

        // 1. Shape Section
        content.addView(sectionTitle("Форма циферблата"))
        val shapeGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        DialShape.entries.forEach { shape ->
            val chip = Chip(this).apply {
                text = shape.label
                isCheckable = true
                isChecked = config.shape == shape
                setOnClickListener {
                    config = config.copy(shape = shape)
                    refreshPreview()
                }
            }
            shapeGroup.addView(chip)
        }
        content.addView(shapeGroup)

        // Scallop parameters
        content.addView(subLabel("Количество волн (для формы «Волна»)"))
        content.addView(Slider(this).apply {
            valueFrom = 6f
            valueTo = 18f
            stepSize = 1f
            value = config.scallopLobes.toFloat().coerceIn(6f, 18f)
            addOnChangeListener { _, v, _ ->
                config = config.copy(scallopLobes = v.toInt())
                refreshPreview()
            }
        })

        content.addView(subLabel("Глубина волны"))
        content.addView(Slider(this).apply {
            valueFrom = 0.02f
            valueTo = 0.11f
            value = config.scallopDepth.coerceIn(0.02f, 0.11f)
            addOnChangeListener { _, v, _ ->
                config = config.copy(scallopDepth = v)
                refreshPreview()
            }
        })

        // 2. Theme / Colors Section
        content.addView(sectionTitle("Цветовая палитра"))
        val themeGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        val customColorPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (config.theme == ColorTheme.CUSTOM) View.VISIBLE else View.GONE
            setPadding(0, dp(8), 0, dp(8))
        }
        ColorTheme.entries.forEach { theme ->
            val chip = Chip(this).apply {
                text = theme.label
                isCheckable = true
                isChecked = config.theme == theme
                setOnClickListener {
                    config = config.copy(theme = theme)
                    customColorPanel.visibility =
                        if (theme == ColorTheme.CUSTOM) View.VISIBLE else View.GONE
                    refreshPreview()
                }
            }
            themeGroup.addView(chip)
        }
        content.addView(themeGroup)

        customColorPanel.addView(colorPickerRow("Фон циферблата", { config.customDialColor }) {
            config = config.copy(customDialColor = it); refreshPreview()
        })
        customColorPanel.addView(colorPickerRow("Часовая стрелка", { config.customHourColor }) {
            config = config.copy(customHourColor = it); refreshPreview()
        })
        customColorPanel.addView(colorPickerRow("Минутная стрелка", { config.customMinuteColor }) {
            config = config.copy(customMinuteColor = it); refreshPreview()
        })
        customColorPanel.addView(colorPickerRow("Секундная стрелка", { config.customSecondColor }) {
            config = config.copy(customSecondColor = it); refreshPreview()
        })
        customColorPanel.addView(colorPickerRow("Текст даты", { config.customDateColor }) {
            config = config.copy(customDateColor = it); refreshPreview()
        })
        customColorPanel.addView(colorPickerRow("Метки (деления)", { config.customTickColor }) {
            config = config.copy(customTickColor = it); refreshPreview()
        })
        content.addView(customColorPanel)

        // 3. Second Hand Style
        content.addView(sectionTitle("Секундная стрелка"))
        val secGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        SecondHandStyle.entries.forEach { style ->
            val chip = Chip(this).apply {
                text = style.label
                isCheckable = true
                isChecked = config.secondStyle == style
                setOnClickListener {
                    config = config.copy(secondStyle = style)
                    refreshPreview()
                }
            }
            secGroup.addView(chip)
        }
        content.addView(secGroup)

        // 4. Hands & Ticks
        content.addView(sectionTitle("Стрелки и деления"))
        content.addView(subLabel("Толщина стрелок"))
        content.addView(Slider(this).apply {
            valueFrom = 0.6f
            valueTo = 1.5f
            value = config.handThickness.coerceIn(0.6f, 1.5f)
            addOnChangeListener { _, v, _ ->
                config = config.copy(handThickness = v)
                refreshPreview()
            }
        })

        content.addView(MaterialSwitch(this).apply {
            text = "Обводка на минутной стрелке"
            isChecked = config.handOutline
            setOnCheckedChangeListener { _, checked ->
                config = config.copy(handOutline = checked)
                refreshPreview()
            }
        })

        content.addView(subLabel("Деления на циферблате"))
        val tickGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        TickStyle.entries.forEach { t ->
            val chip = Chip(this).apply {
                text = t.label
                isCheckable = true
                isChecked = config.tickStyle == t
                setOnClickListener {
                    config = config.copy(tickStyle = t)
                    refreshPreview()
                }
            }
            tickGroup.addView(chip)
        }
        content.addView(tickGroup)

        // 5. Date Settings
        content.addView(sectionTitle("Дата"))
        content.addView(MaterialSwitch(this).apply {
            text = "Показывать дату сверху"
            isChecked = config.showDate
            setOnCheckedChangeListener { _, checked ->
                config = config.copy(showDate = checked)
                refreshPreview()
            }
        })

        val formats = listOf("EEE d" to "Sat 22", "d MMM" to "22 Dec", "dd.MM" to "22.12", "EEEE" to "Saturday")
        val fmtGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        formats.forEach { (fmt, example) ->
            val chip = Chip(this).apply {
                text = example
                isCheckable = true
                isChecked = config.dateFormat == fmt
                setOnClickListener {
                    config = config.copy(dateFormat = fmt)
                    refreshPreview()
                }
            }
            fmtGroup.addView(chip)
        }
        content.addView(fmtGroup)

        content.addView(subLabel("Размер шрифта даты"))
        content.addView(Slider(this).apply {
            valueFrom = 11f
            valueTo = 20f
            stepSize = 1f
            value = config.dateSizeSp.coerceIn(11f, 20f)
            addOnChangeListener { _, v, _ ->
                config = config.copy(dateSizeSp = v)
                refreshPreview()
            }
        })

        // 6. Tap Action
        content.addView(sectionTitle("Нажатие на виджет"))
        val tapGroup = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        TapAction.entries.forEach { action ->
            val chip = Chip(this).apply {
                text = action.label
                isCheckable = true
                isChecked = config.tapAction == action
                setOnClickListener {
                    config = config.copy(tapAction = action)
                }
            }
            tapGroup.addView(chip)
        }
        content.addView(tapGroup)

        // Save button
        val saveBtn = MaterialButton(this).apply {
            text = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                "Применить к виджету"
            } else {
                "Сохранить и обновить все виджеты"
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(16), dp(8), dp(16), dp(16))
            }
            layoutParams = lp
            setOnClickListener {
                saveAndApply(storageId)
            }
        }
        root.addView(saveBtn)

        setContentView(root)
    }

    private fun refreshPreview() {
        previewView.updateConfig(config)
    }

    private fun saveAndApply(storageId: Int) {
        val manager = AppWidgetManager.getInstance(this)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            ClockPrefs.save(this, appWidgetId, config)
            MaterialClockWidgetProvider.updateWidget(this, manager, appWidgetId)
            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(Activity.RESULT_OK, result)
            finish()
        } else {
            ClockPrefs.save(this, 0, config)
            val ids = manager.getAppWidgetIds(
                ComponentName(this, MaterialClockWidgetProvider::class.java)
            )
            for (id in ids) {
                ClockPrefs.save(this, id, config)
                MaterialClockWidgetProvider.updateWidget(this, manager, id)
            }
            Toast.makeText(
                this,
                if (ids.isEmpty()) "Сохранено! Добавьте виджет с рабочего стола." else "Обновлено виджетов: ${ids.size}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun sectionTitle(title: String): TextView = TextView(this).apply {
        text = title
        textSize = 16f
        setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(16), 0, dp(6))
    }

    private fun subLabel(title: String): TextView = TextView(this).apply {
        text = title
        textSize = 13f
        alpha = 0.8f
        setPadding(0, dp(6), 0, dp(2))
    }

    private fun colorPickerRow(
        label: String,
        currentColor: () -> Int,
        onSelected: (Int) -> Unit
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        val tv = TextView(this).apply {
            text = label
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val swatch = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(currentColor())
                setStroke(dp(1), Color.GRAY)
            }
        }
        row.setOnClickListener {
            showColorDialog(label, currentColor()) { chosen ->
                (swatch.background as GradientDrawable).setColor(chosen)
                onSelected(chosen)
            }
        }
        row.addView(tv)
        row.addView(swatch)
        return row
    }

    private fun showColorDialog(title: String, initial: Int, onPicked: (Int) -> Unit) {
        val presets = listOf(
            "#EAE8E3", "#FFFFFF", "#202124", "#000000",
            "#3B1600", "#9C3600", "#C7C5C0", "#D32F2F",
            "#00639B", "#386A36", "#7348B5", "#E91E63",
            "#FFB300", "#00897B"
        )
        val hexInput = EditText(this).apply {
            hint = "#RRGGBB"
            inputType = InputType.TYPE_CLASS_TEXT
            setText(String.format("#%06X", 0xFFFFFF and initial))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }

        val grid = ChipGroup(this)
        presets.forEach { hex ->
            val c = Color.parseColor(hex)
            val chip = Chip(this).apply {
                text = "   "
                chipBackgroundColor = android.content.res.ColorStateList.valueOf(c)
                setOnClickListener {
                    hexInput.setText(hex)
                }
            }
            grid.addView(chip)
        }
        container.addView(grid)
        container.addView(hexInput)

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setView(container)
            .setPositiveButton("Выбрать") { _, _ ->
                try {
                    val parsed = Color.parseColor(hexInput.text.toString().trim())
                    onPicked(parsed)
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(this, "Неверный HEX цвет", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private class ClockPreviewView(context: Context) : View(context) {
        private var cfg = ClockConfig()
        private var dialBmp: Bitmap? = null
        private var hourBmp: Bitmap? = null
        private var minBmp: Bitmap? = null
        private var secBmp: Bitmap? = null
        private var colors = ClockPrefs.resolveColors(context, cfg)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        fun updateConfig(newCfg: ClockConfig) {
            cfg = newCfg
            colors = ClockPrefs.resolveColors(context, cfg)
            dialBmp = ClockRenderer.renderDialBitmap(cfg, colors, 512)
            hourBmp = ClockRenderer.renderHourHandBitmap(cfg, colors, 512)
            minBmp = ClockRenderer.renderMinuteHandBitmap(cfg, colors, 512)
            secBmp = ClockRenderer.renderSecondHandBitmap(cfg, colors, 512)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val size = minOf(width, height).toFloat()
            val scale = size / 512f
            val cx = width / 2f
            val cy = height / 2f

            canvas.save()
            canvas.translate(cx - size / 2f, cy - size / 2f)
            canvas.scale(scale, scale)

            dialBmp?.let { canvas.drawBitmap(it, 0f, 0f, null) }

            val cal = Calendar.getInstance()
            val sec = cal.get(Calendar.SECOND).toFloat()
            val min = cal.get(Calendar.MINUTE) + sec / 60f
            val hour = (cal.get(Calendar.HOUR) % 12) + min / 60f

            // Hour hand
            hourBmp?.let {
                canvas.save()
                canvas.rotate(hour * 30f, 256f, 256f)
                canvas.drawBitmap(it, 0f, 0f, null)
                canvas.restore()
            }

            // Minute hand
            minBmp?.let {
                canvas.save()
                canvas.rotate(min * 6f, 256f, 256f)
                canvas.drawBitmap(it, 0f, 0f, null)
                canvas.restore()
            }

            // Second hand
            if (cfg.secondStyle != SecondHandStyle.OFF) {
                secBmp?.let {
                    canvas.save()
                    canvas.rotate(sec * 6f, 256f, 256f)
                    canvas.drawBitmap(it, 0f, 0f, null)
                    canvas.restore()
                }
            }

            if (cfg.showDate) {
                textPaint.color = colors.dateText
                textPaint.textSize = cfg.dateSizeSp * 2.3f
                val dateStr = try {
                    SimpleDateFormat(cfg.dateFormat, Locale.getDefault()).format(cal.time)
                } catch (_: Exception) {
                    "Sat 22"
                }
                canvas.drawText(dateStr, 256f, 92f, textPaint)
            }

            canvas.restore()
        }
    }
}
