package com.joy.workout

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private var isLightTheme = false
    private var timer: CountDownTimer? = null
    private var timerRunning = false

    private lateinit var tvStreak: TextView
    private lateinit var tvTodayStatus: TextView
    private lateinit var btnDoneToday: Button
    private lateinit var btnRestDay: Button
    private lateinit var weekStrip: LinearLayout

    private lateinit var tvTimerDisplay: TextView
    private lateinit var tvTimerMsg: TextView
    private lateinit var btnStopTimer: Button

    private lateinit var routineContainer: LinearLayout
    private lateinit var exerciseContainer: LinearLayout
    private lateinit var tvExerciseProgress: TextView

    private fun cPage() = if (isLightTheme) "#F8FAFC" else "#0B1120"
    private fun cCard() = if (isLightTheme) "#FFFFFF" else "#151F32"
    private fun cDeep() = if (isLightTheme) "#E2E8F0" else "#0F172A"
    private fun cStroke() = if (isLightTheme) "#CBD5E1" else "#26334D"
    private fun cText() = if (isLightTheme) "#0F172A" else "#F8FAFC"
    private fun cSubText() = if (isLightTheme) "#475569" else "#94A3B8"
    private fun cAccent() = if (isLightTheme) "#16A34A" else "#22C55E"
    private fun cRest() = if (isLightTheme) "#D97706" else "#F59E0B"
    private fun cTimerBlue() = if (isLightTheme) "#0284C7" else "#38BDF8"
    private fun cBtnOffBg() = if (isLightTheme) "#E2E8F0" else "#1E293B"
    private fun cBtnOffTxt() = if (isLightTheme) "#1E293B" else "#E2E8F0"

    private fun toggleTheme() {
        getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("is_light", !isLightTheme)
            .apply()
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        isLightTheme = getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
            .getBoolean("is_light", false)
        setTheme(
            if (isLightTheme) android.R.style.Theme_DeviceDefault_Light_NoActionBar
            else android.R.style.Theme_DeviceDefault_NoActionBar
        )
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor(cPage()))
            isVerticalScrollBarEnabled = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(26))
        }

        // Header Row
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(makeText("💪 Workout", 22f, cText(), bold = true))
        titleCol.addView(makeText(WorkoutStore.displayDateToday(), 12f, cSubText()))
        header.addView(titleCol)

        val btnTheme = Button(this).apply {
            text = if (isLightTheme) "🌙 Dark" else "☀️ Light"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor(cText()))
            background = roundBg(cCard(), 12, cStroke())
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener { toggleTheme() }
        }
        header.addView(btnTheme)
        root.addView(header, lpBottom(12))

        // 1. Streak & Daily Check-in Card
        val streakCard = makeCard()
        tvStreak = makeText("🔥 বর্তমান স্ট্রিক: 0 দিন", 19f, cAccent(), bold = true).apply {
            gravity = Gravity.CENTER
        }
        tvTodayStatus = makeText("আজকের অবস্থা: বাকি আছে", 12.5f, cSubText()).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(10))
        }
        streakCard.addView(tvStreak)
        streakCard.addView(tvTodayStatus)

        val checkRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        btnDoneToday = Button(this).apply {
            text = "✅ আজকের ব্যায়াম শেষ"
            textSize = 12.5f
            isAllCaps = false
            minHeight = 0; minimumHeight = 0
            setPadding(dp(10), dp(11), dp(10), dp(11))
            setOnClickListener {
                WorkoutStore.setTodayStatus(this@MainActivity, WorkoutStore.STATUS_DONE)
                refreshAll()
            }
        }
        btnRestDay = Button(this).apply {
            text = "😌 রেস্ট ডে"
            textSize = 12.5f
            isAllCaps = false
            minHeight = 0; minimumHeight = 0
            setPadding(dp(10), dp(11), dp(10), dp(11))
            setOnClickListener {
                WorkoutStore.setTodayStatus(this@MainActivity, WorkoutStore.STATUS_REST)
                refreshAll()
            }
        }
        checkRow.addView(btnDoneToday, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f).apply {
            marginEnd = dp(8)
        })
        checkRow.addView(btnRestDay, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f))
        streakCard.addView(checkRow, lpBottom(10))

        weekStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        streakCard.addView(weekStrip)
        root.addView(streakCard, lpBottom(12))

        // 2. Built-in Circuit & Rest Timer Card
        val timerCard = makeCard()
        timerCard.addView(makeText("⏱️ সার্কিট ও রেস্ট টাইমার", 15f, cText(), bold = true))
        tvTimerDisplay = makeText("00:30", 38f, cTimerBlue(), bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(2))
        }
        tvTimerMsg = makeText("সময় বেছে নিয়ে শুরু করুন", 12f, cSubText()).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        timerCard.addView(tvTimerDisplay)
        timerCard.addView(tvTimerMsg)

        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        quickRow.addView(makeTimerBtn("৩০ সেকেন্ড", cTimerBlue()) { startTimer(30) }, timerBtnLp(6))
        quickRow.addView(makeTimerBtn("৪৫ সেকেন্ড", cTimerBlue()) { startTimer(45) }, timerBtnLp(6))
        quickRow.addView(makeTimerBtn("১ মিনিট", cTimerBlue()) { startTimer(60) }, timerBtnLp(0))
        timerCard.addView(quickRow, lpBottom(8))

        btnStopTimer = Button(this).apply {
            text = "বন্ধ"
            textSize = 13f
            isAllCaps = false
            isEnabled = false
            minHeight = 0; minimumHeight = 0
            setPadding(dp(12), dp(9), dp(12), dp(9))
            setTextColor(Color.parseColor(cSubText()))
            background = roundBg(cBtnOffBg(), 10, cStroke())
            setOnClickListener { stopTimer("টাইমার বন্ধ করা হয়েছে") }
        }
        timerCard.addView(btnStopTimer, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(timerCard, lpBottom(12))

        // 3. Morning Routine Checklist Card
        val routineCard = makeCard()
        routineCard.addView(makeText("🌅 সকালের রুটিন চেকলিস্ট", 15f, cText(), bold = true).apply {
            setPadding(0, 0, 0, dp(6))
        })
        routineContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        routineCard.addView(routineContainer)
        root.addView(routineCard, lpBottom(12))

        // 4. Today's 7 Exercises Checklist Card
        val exCard = makeCard()
        val exHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }
        exHeader.addView(makeText("🏋️ আজকের ৭টি ব্যায়াম", 15f, cText(), bold = true).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvExerciseProgress = makeText("0 / 7 সম্পন্ন", 12f, cAccent(), bold = true)
        exHeader.addView(tvExerciseProgress)
        exCard.addView(exHeader)

        exerciseContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        exCard.addView(exerciseContainer)
        root.addView(exCard)

        scroll.addView(root)
        setContentView(scroll)

        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    private fun refreshAll() {
        val day = WorkoutStore.getDay(this)
        val streak = WorkoutStore.getCurrentStreak(this)
        tvStreak.text = "🔥 বর্তমান স্ট্রিক: $streak দিন"

        when (day.status) {
            WorkoutStore.STATUS_DONE -> {
                tvTodayStatus.text = "আজকের অবস্থা: ব্যায়াম সম্পন্ন ✅"
                tvTodayStatus.setTextColor(Color.parseColor(cAccent()))
                btnDoneToday.background = roundBg(cAccent(), 10, cAccent())
                btnDoneToday.setTextColor(Color.parseColor("#FFFFFF"))
                btnRestDay.background = roundBg(cBtnOffBg(), 10, cStroke())
                btnRestDay.setTextColor(Color.parseColor(cBtnOffTxt()))
            }
            WorkoutStore.STATUS_REST -> {
                tvTodayStatus.text = "আজকের অবস্থা: রেস্ট ডে (স্ট্রিক সুরক্ষিত) 😌"
                tvTodayStatus.setTextColor(Color.parseColor(cRest()))
                btnDoneToday.background = roundBg(cBtnOffBg(), 10, cStroke())
                btnDoneToday.setTextColor(Color.parseColor(cBtnOffTxt()))
                btnRestDay.background = roundBg(cRest(), 10, cRest())
                btnRestDay.setTextColor(Color.parseColor("#FFFFFF"))
            }
            else -> {
                tvTodayStatus.text = "আজকের অবস্থা: চেক-ইন বাকি আছে"
                tvTodayStatus.setTextColor(Color.parseColor(cSubText()))
                btnDoneToday.background = roundBg(cBtnOffBg(), 10, cAccent())
                btnDoneToday.setTextColor(Color.parseColor(cText()))
                btnRestDay.background = roundBg(cBtnOffBg(), 10, cRest())
                btnRestDay.setTextColor(Color.parseColor(cText()))
            }
        }

        // Last 7 days strip
        weekStrip.removeAllViews()
        for ((dayLabel, status) in WorkoutStore.getLast7Days(this)) {
            val dotBg = when (status) {
                WorkoutStore.STATUS_DONE -> cAccent()
                WorkoutStore.STATUS_REST -> cRest()
                else -> cDeep()
            }
            val symbol = when (status) {
                WorkoutStore.STATUS_DONE -> "✓"
                WorkoutStore.STATUS_REST -> "R"
                else -> "·"
            }
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            cell.addView(makeText(symbol, 12f, if (status.isNotEmpty()) "#FFFFFF" else cSubText(), bold = true).apply {
                gravity = Gravity.CENTER
                background = roundBg(dotBg, 14, if (status.isNotEmpty()) dotBg else cStroke())
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            })
            cell.addView(makeText(dayLabel, 10f, cSubText()).apply {
                setPadding(0, dp(3), 0, 0)
            })
            weekStrip.addView(cell)
        }

        // Morning Routine
        routineContainer.removeAllViews()
        for (item in WorkoutStore.MORNING_ROUTINE) {
            val checked = day.routineDone.contains(item.id)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundBg(cDeep(), 10, if (checked) cAccent() else cStroke())
                setPadding(dp(8), dp(6), dp(12), dp(6))
            }
            val cb = CheckBox(this).apply {
                text = "সকাল ${item.time} — ${item.label}"
                textSize = 13f
                isChecked = checked
                setTextColor(Color.parseColor(cText()))
                setOnCheckedChangeListener { _, isChecked ->
                    WorkoutStore.setRoutineChecked(this@MainActivity, item.id, isChecked)
                    refreshAll()
                }
            }
            row.addView(cb, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            routineContainer.addView(row, lpBottom(6))
        }

        // 7 Exercises
        exerciseContainer.removeAllViews()
        var doneCount = 0
        for (ex in WorkoutStore.EXERCISES) {
            val checked = day.exercisesDone.contains(ex.id)
            if (checked) doneCount++
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundBg(cDeep(), 10, if (checked) cAccent() else cStroke())
                setPadding(dp(8), dp(6), dp(12), dp(6))
            }
            val cb = CheckBox(this).apply {
                text = ex.name
                textSize = 13.5f
                isChecked = checked
                setTextColor(Color.parseColor(cText()))
                setOnCheckedChangeListener { _, isChecked ->
                    WorkoutStore.setExerciseChecked(this@MainActivity, ex.id, isChecked)
                    refreshAll()
                }
            }
            row.addView(cb, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(makeText(ex.target, 12f, if (checked) cAccent() else cSubText(), bold = true))
            exerciseContainer.addView(row, lpBottom(6))
        }
        tvExerciseProgress.text = "$doneCount / ${WorkoutStore.EXERCISES.size} সম্পন্ন"
    }

    private fun startTimer(seconds: Int) {
        timer?.cancel()
        timerRunning = true
        btnStopTimer.isEnabled = true
        btnStopTimer.background = roundBg("#DC2626", 10, "#DC2626")
        btnStopTimer.setTextColor(Color.parseColor("#FFFFFF"))
        tvTimerMsg.text = "টাইমার চলছে..."
        tvTimerMsg.setTextColor(Color.parseColor(cTimerBlue()))

        timer = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = ((millisUntilFinished + 999L) / 1000L).toInt()
                val m = sec / 60
                val s = sec % 60
                tvTimerDisplay.text = String.format(Locale.US, "%02d:%02d", m, s)
            }

            override fun onFinish() {
                timerRunning = false
                tvTimerDisplay.text = "00:00"
                tvTimerMsg.text = "শেষ! ✅"
                tvTimerMsg.setTextColor(Color.parseColor(cAccent()))
                resetStopButton()
                vibrateLight()
                Toast.makeText(this@MainActivity, "শেষ! ✅", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun stopTimer(msg: String) {
        timer?.cancel()
        timerRunning = false
        tvTimerMsg.text = msg
        tvTimerMsg.setTextColor(Color.parseColor(cSubText()))
        resetStopButton()
    }

    private fun resetStopButton() {
        btnStopTimer.isEnabled = false
        btnStopTimer.background = roundBg(cBtnOffBg(), 10, cStroke())
        btnStopTimer.setTextColor(Color.parseColor(cSubText()))
    }

    @Suppress("DEPRECATION")
    private fun vibrateLight() {
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(250)
            }
        } catch (_: Exception) {
        }
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg(cCard(), 16, cStroke())
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
    }

    private fun makeTimerBtn(label: String, color: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor("#FFFFFF"))
            background = roundBg(color, 10, color)
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(8), dp(10), dp(8), dp(10))
            setOnClickListener { onClick() }
        }
    }

    private fun timerBtnLp(endDp: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            if (endDp > 0) marginEnd = dp(endDp)
        }
    }

    private fun makeText(text: String, size: Float, color: String, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.parseColor(color))
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun roundBg(fill: String, radiusDp: Int, stroke: String): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), Color.parseColor(stroke))
        }
    }

    private fun lpBottom(bottomDp: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(bottomDp) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
