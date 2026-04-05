package com.example.periodtrackingapp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

class Insight : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var chartFlow: LineChart
    private lateinit var chartSymptom: BarChart
    private lateinit var chartSleep: LineChart
    private lateinit var chartPhysical: BarChart

    private lateinit var tvInsightSummary: TextView

    private lateinit var tvFlowExplain: TextView
    private lateinit var tvSymptomExplain: TextView
    private lateinit var tvSleepExplain: TextView
    private lateinit var tvPhysicalExplain: TextView

    private lateinit var tvFlowAvg: TextView
    private lateinit var tvSymptomAvg: TextView
    private lateinit var tvSleepAvg: TextView
    private lateinit var tvPhysicalAvg: TextView

    private lateinit var tvFlowBadge: TextView
    private lateinit var tvSymptomBadge: TextView
    private lateinit var tvSleepBadge: TextView
    private lateinit var tvPhysicalBadge: TextView

    private lateinit var monthSummaryContainer: LinearLayout
    private lateinit var yearSummaryContainer: LinearLayout

    private lateinit var flowTipsBox: LinearLayout
    private lateinit var symptomTipsBox: LinearLayout
    private lateinit var sleepTipsBox: LinearLayout
    private lateinit var physicalTipsBox: LinearLayout

    private lateinit var bottomNavigationView: BottomNavigationView

    private val DAYS_TO_SHOW = 7

    private val colorPrimary = Color.parseColor("#C97B8A")
    private val colorAccent = Color.parseColor("#D9A5B3")
    private val colorLight = Color.parseColor("#F6D6DD")
    private val colorCardBg = Color.parseColor("#FFF5F7")
    private val colorTextDark = Color.parseColor("#5C2A35")
    private val colorTextMid = Color.parseColor("#A05060")
    private val colorGreen = Color.parseColor("#5BAD8A")
    private val colorAmber = Color.parseColor("#E8A838")
    private val colorRed = Color.parseColor("#D95565")

    private val symptomSeverityMap = mapOf(
        "none" to 5,
        "no symptoms" to 5,
        "cramps" to 3,
        "headache" to 3,
        "bloating" to 3,
        "back pain" to 3,
        "nausea" to 3,
        "vomiting" to 2,
        "acne" to 3,
        "trouble sleeping" to 4,
        "insomnia" to 3,
        "no sleep" to 1,
        "craving" to 4
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.insight)

        bindViews()
        setupStaticDescriptions()
        setupCharts()
        setupBottomNav()
        loadFirestoreAndRender()
    }

    override fun onResume() {
        super.onResume()
        loadFirestoreAndRender()
    }

    private fun bindViews() {
        chartFlow = findViewById(R.id.chartFlow)
        chartSymptom = findViewById(R.id.chartSymptom)
        chartSleep = findViewById(R.id.chartSleep)
        chartPhysical = findViewById(R.id.chartPhysical)

        tvInsightSummary = findViewById(R.id.tvInsightSummary)

        tvFlowExplain = findViewById(R.id.tvFlowExplain)
        tvSymptomExplain = findViewById(R.id.tvSymptomExplain)
        tvSleepExplain = findViewById(R.id.tvSleepExplain)
        tvPhysicalExplain = findViewById(R.id.tvPhysicalExplain)

        tvFlowAvg = findViewById(R.id.tvFlowAvg)
        tvSymptomAvg = findViewById(R.id.tvSymptomAvg)
        tvSleepAvg = findViewById(R.id.tvSleepAvg)
        tvPhysicalAvg = findViewById(R.id.tvPhysicalAvg)

        tvFlowBadge = findViewById(R.id.tvFlowBadge)
        tvSymptomBadge = findViewById(R.id.tvSymptomBadge)
        tvSleepBadge = findViewById(R.id.tvSleepBadge)
        tvPhysicalBadge = findViewById(R.id.tvPhysicalBadge)

        monthSummaryContainer = findViewById(R.id.monthSummaryContainer)
        yearSummaryContainer = findViewById(R.id.yearSummaryContainer)

        flowTipsBox = findViewById(R.id.flowTipsBox)
        symptomTipsBox = findViewById(R.id.symptomTipsBox)
        sleepTipsBox = findViewById(R.id.sleepTipsBox)
        physicalTipsBox = findViewById(R.id.physicalTipsBox)

        bottomNavigationView = findViewById(R.id.bottomNav)
    }

    private fun setupStaticDescriptions() {
        tvFlowExplain.text =
            "Flow analysis shows how heavy or light your bleeding was over the last 7 days. Higher score means heavier flow."

        tvSymptomExplain.text =
            "Symptom analysis shows how strong your symptoms were. Higher score means fewer or milder symptoms."

        tvSleepExplain.text =
            "Sleep analysis shows your sleep quality based on your logged sleep hours. Higher score means better sleep."

        tvPhysicalExplain.text =
            "Activity analysis shows how active you were during the week. Higher score means more movement."
    }

    private fun setupBottomNav() {
        bottomNavigationView.selectedItemId = R.id.graph

        bottomNavigationView.setOnItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.navi_dashboard -> {
                    finish()
                    true
                }
                R.id.Educational -> {
                    startActivity(Intent(this, Educational::class.java))
                    true
                }
                R.id.graph -> true
                R.id.calendar -> {
                    startActivity(Intent(this, CalendarActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFirestoreAndRender() {
        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .collection("periodLogs")
            .orderBy("date")
            .get()
            .addOnSuccessListener { snap ->
                val allLogs = snap.documents.mapNotNull { it.toObject(PeriodLogDoc::class.java) }

                if (allLogs.isEmpty()) {
                    showEmptyState()
                    return@addOnSuccessListener
                }

                val weeklyLogs = allLogs.takeLast(min(DAYS_TO_SHOW, allLogs.size))
                val monthlyLogs = getLogsWithinDays(allLogs, 30)
                val yearlyLogs = getLogsWithinDays(allLogs, 365)

                renderWeeklyChartsAndInsight(weeklyLogs)
                renderMonthlySummaryGraphic(monthlyLogs)
                renderYearlySummaryGraphic(yearlyLogs)
            }
            .addOnFailureListener {
                showEmptyState()
            }
    }

    private fun showEmptyState() {
        tvInsightSummary.text =
            "No insight data is available yet. Start logging your period flow, symptoms, sleep, and activity to see your analysis."

        monthSummaryContainer.removeAllViews()
        yearSummaryContainer.removeAllViews()

        monthSummaryContainer.addView(
            makeEmptyCard("No monthly data available yet.\nStart logging to see your 30-day summary.")
        )

        yearSummaryContainer.addView(
            makeEmptyCard("No yearly data available yet.\nStart logging to see your 12-month summary.")
        )

        flowTipsBox.removeAllViews()
        symptomTipsBox.removeAllViews()
        sleepTipsBox.removeAllViews()
        physicalTipsBox.removeAllViews()

        addTip(flowTipsBox, "Log your daily flow to track light, moderate, or heavy bleeding patterns.")
        addTip(symptomTipsBox, "Log symptoms like cramps, headache, bloating, or nausea to understand discomfort trends.")
        addTip(sleepTipsBox, "Log your sleep hours daily so the app can measure your sleep quality.")
        addTip(physicalTipsBox, "Log physical activity like walking, yoga, or cardio to understand your movement pattern.")
    }

    private fun renderWeeklyChartsAndInsight(logs: List<PeriodLogDoc>) {
        if (logs.isEmpty()) return

        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val outputFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

        val xLabels = logs.map { log ->
            try {
                outputFormat.format(inputFormat.parse(log.date)!!)
            } catch (e: Exception) {
                log.date
            }
        }

        val flowVals = logs.map { flowToScore5(it.flow).toFloat() }
        val symptomVals = logs.map { symptomToScore5(it.symptoms).toFloat() }
        val sleepVals = logs.map { sleepToScore5(parseSleepHours(it.sleepHours)).toFloat() }
        val physVals = logs.map { physicalToScore5(it.physicalActivity).toFloat() }

        renderLineChart(chartFlow, flowVals, xLabels, 5f)
        renderBarChart(chartSymptom, symptomVals, xLabels, 5f)
        renderLineChart(chartSleep, sleepVals, xLabels, 5f)
        renderBarChart(chartPhysical, physVals, xLabels, 5f)

        updateAverageUI(flowVals, symptomVals, sleepVals, physVals)
        updateInsightSummary(flowVals, symptomVals, sleepVals, physVals)
        updateDynamicTips(flowVals, symptomVals, sleepVals, physVals)
    }

    private fun renderMonthlySummaryGraphic(logs: List<PeriodLogDoc>) {
        monthSummaryContainer.removeAllViews()

        if (logs.isEmpty()) {
            monthSummaryContainer.addView(makeEmptyCard("No monthly data available yet."))
            return
        }

        val avgFlow = logs.map { flowToScore5(it.flow) }.average()
        val avgSymptom = logs.map { symptomToScore5(it.symptoms) }.average()
        val avgSleep = logs.map { sleepToScore5(parseSleepHours(it.sleepHours)) }.average()
        val avgPhys = logs.map { physicalToScore5(it.physicalActivity) }.average()

        val totalDays = logs.size
        val heavyFlowDays = logs.count { flowToScore5(it.flow) >= 4 }
        val lowSleepDays = logs.count { sleepToScore5(parseSleepHours(it.sleepHours)) <= 2 }
        val severeSympDays = logs.count { symptomToScore5(it.symptoms) <= 2 }
        val activeDays = logs.count { physicalToScore5(it.physicalActivity) >= 3 }

        monthSummaryContainer.addView(makeSectionHeader("📅  Last 30 Days  ·  $totalDays logs recorded"))
        monthSummaryContainer.addView(makeMetricRow("🩸  Flow", labelFlow(avgFlow), avgFlow, colorPrimary))
        monthSummaryContainer.addView(makeMetricRow("💊  Symptoms", labelSymptom(avgSymptom), avgSymptom, colorAmber))
        monthSummaryContainer.addView(makeMetricRow("😴  Sleep", labelSleep(avgSleep), avgSleep, colorGreen))
        monthSummaryContainer.addView(makeMetricRow("🏃  Activity", labelPhysical(avgPhys), avgPhys, colorAccent))
        monthSummaryContainer.addView(makeDivider())

        monthSummaryContainer.addView(
            makeStatChipRow(
                listOf(
                    Triple("$heavyFlowDays", "heavy\nflow days", colorPrimary),
                    Triple("$severeSympDays", "severe\nsymptom days", colorRed),
                    Triple("$lowSleepDays", "low\nsleep days", colorAmber),
                    Triple("$activeDays", "active\ndays", colorGreen)
                )
            )
        )
    }

    private fun renderYearlySummaryGraphic(logs: List<PeriodLogDoc>) {
        yearSummaryContainer.removeAllViews()

        if (logs.isEmpty()) {
            yearSummaryContainer.addView(makeEmptyCard("No yearly data available yet."))
            return
        }

        val avgFlow = logs.map { flowToScore5(it.flow) }.average()
        val avgSymptom = logs.map { symptomToScore5(it.symptoms) }.average()
        val avgSleep = logs.map { sleepToScore5(parseSleepHours(it.sleepHours)) }.average()
        val avgPhys = logs.map { physicalToScore5(it.physicalActivity) }.average()

        val totalLogs = logs.size
        val heavyFlowDays = logs.count { flowToScore5(it.flow) >= 4 }
        val severeSymptomDays = logs.count { symptomToScore5(it.symptoms) <= 2 }
        val poorSleepDays = logs.count { sleepToScore5(parseSleepHours(it.sleepHours)) <= 2 }
        val lowActivityDays = logs.count { physicalToScore5(it.physicalActivity) <= 1 }

        val goodDays = logs.count {
            symptomToScore5(it.symptoms) >= 4 &&
                    sleepToScore5(parseSleepHours(it.sleepHours)) >= 4 &&
                    physicalToScore5(it.physicalActivity) >= 3
        }

        yearSummaryContainer.addView(makeSectionHeader("📆  Last 12 Months  ·  $totalLogs logs recorded"))
        yearSummaryContainer.addView(makeMetricRow("🩸  Flow", labelFlow(avgFlow), avgFlow, colorPrimary))
        yearSummaryContainer.addView(makeMetricRow("💊  Symptoms", labelSymptom(avgSymptom), avgSymptom, colorAmber))
        yearSummaryContainer.addView(makeMetricRow("😴  Sleep", labelSleep(avgSleep), avgSleep, colorGreen))
        yearSummaryContainer.addView(makeMetricRow("🏃  Activity", labelPhysical(avgPhys), avgPhys, colorAccent))
        yearSummaryContainer.addView(makeDivider())

        yearSummaryContainer.addView(
            makeStatChipRow(
                listOf(
                    Triple("$heavyFlowDays", "heavy\nflow days", colorPrimary),
                    Triple("$severeSymptomDays", "severe\nsymptom days", colorRed),
                    Triple("$poorSleepDays", "poor\nsleep days", colorAmber),
                    Triple("$lowActivityDays", "low\nactivity days", colorAccent)
                )
            )
        )

        if (goodDays > 0) {
            yearSummaryContainer.addView(makeWellnessHighlight(goodDays, totalLogs))
        }
    }

    private fun makeSectionHeader(title: String): TextView {
        return TextView(this).apply {
            text = title
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colorTextMid)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 22 }
        }
    }

    private fun makeMetricRow(
        label: String,
        valueLabel: String,
        value: Double,
        barColor: Int
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 20 }
        }

        val tvLabel = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(colorTextDark)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                2.2f
            )
        }

        val mid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                4f
            )
        }

        val tvValue = TextView(this).apply {
            text = valueLabel
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(barColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 5 }
        }

        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = ((value / 5.0) * 100).roundToInt().coerceIn(0, 100)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                20
            )
            progressDrawable = buildProgressDrawable(barColor)
        }

        val tvScore = TextView(this).apply {
            text = "${format1(value)}/5"
            textSize = 12f
            setTextColor(colorTextMid)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.3f
            )
        }

        mid.addView(tvValue)
        mid.addView(progress)

        row.addView(tvLabel)
        row.addView(mid)
        row.addView(tvScore)

        return row
    }

    private fun buildProgressDrawable(filledColor: Int): LayerDrawable {
        val track = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f
            setColor(Color.parseColor("#F0E0E5"))
        }

        val fill = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f
            setColor(filledColor)
        }

        val clip = ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL)

        return LayerDrawable(arrayOf(track, clip)).also {
            it.setId(0, android.R.id.background)
            it.setId(1, android.R.id.progress)
        }
    }

    private fun makeStatChipRow(chips: List<Triple<String, String, Int>>): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also {
                it.topMargin = 4
                it.bottomMargin = 4
            }
        }

        chips.forEachIndexed { index, (number, sublabel, color) ->
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(10, 18, 10, 18)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).also {
                    if (index < chips.lastIndex) it.marginEnd = 10
                }
                background = buildRoundedBg(
                    Color.argb(35, Color.red(color), Color.green(color), Color.blue(color)),
                    color,
                    2,
                    18f
                )
            }

            chip.addView(
                TextView(this).apply {
                    text = number
                    textSize = 24f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(color)
                    gravity = Gravity.CENTER
                }
            )

            chip.addView(
                TextView(this).apply {
                    text = sublabel
                    textSize = 10f
                    setTextColor(color)
                    gravity = Gravity.CENTER
                    setLineSpacing(0f, 1.2f)
                }
            )

            row.addView(chip)
        }

        return row
    }

    private fun makeWellnessHighlight(goodDays: Int, totalDays: Int): LinearLayout {
        val pct = ((goodDays.toDouble() / totalDays) * 100).roundToInt()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = 18 }
            background = buildRoundedBg(Color.argb(25, 91, 173, 138), colorGreen, 2, 20f)
        }

        card.addView(
            TextView(this).apply {
                text = "✨  Wellness Highlight"
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(colorGreen)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.bottomMargin = 8 }
            }
        )

        card.addView(
            TextView(this).apply {
                text =
                    "You had $goodDays day(s) ($pct%) where your symptoms, sleep, and activity were all in a good range. That is your body at its best — keep up those habits!"
                textSize = 12f
                setTextColor(Color.parseColor("#2E6B50"))
                setLineSpacing(0f, 1.4f)
            }
        )

        return card
    }

    private fun makeDivider(): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            ).also {
                it.topMargin = 18
                it.bottomMargin = 18
            }
            setBackgroundColor(Color.parseColor("#F0D8DF"))
        }
    }

    private fun makeEmptyCard(msg: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = buildRoundedBg(colorCardBg, colorLight, 1, 20f)
        }

        card.addView(
            TextView(this).apply {
                text = msg
                textSize = 13f
                setTextColor(colorTextMid)
                gravity = Gravity.CENTER
                setLineSpacing(0f, 1.4f)
            }
        )

        return card
    }

    private fun buildRoundedBg(
        fillColor: Int,
        strokeColor: Int,
        strokeWidth: Int,
        radius: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(fillColor)
            setStroke(strokeWidth, strokeColor)
        }
    }

    private fun setupCharts() {
        styleLine(chartFlow)
        styleBar(chartSymptom)
        styleLine(chartSleep)
        styleBar(chartPhysical)
    }

    private fun styleLine(chart: LineChart) {
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.axisRight.isEnabled = false
        chart.setTouchEnabled(true)
        chart.setPinchZoom(true)

        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(false)
            granularity = 1f
            labelRotationAngle = 0f
            textSize = 10f
            textColor = Color.parseColor("#B09898")
        }

        chart.axisLeft.apply {
            axisMinimum = 0f
            axisMaximum = 5f
            granularity = 1f
            textSize = 10f
            textColor = Color.parseColor("#B09898")
            setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART)
        }
    }

    private fun styleBar(chart: BarChart) {
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.axisRight.isEnabled = false
        chart.setTouchEnabled(true)
        chart.setPinchZoom(false)
        chart.setScaleEnabled(false)

        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(false)
            granularity = 1f
            labelRotationAngle = 0f
            textSize = 10f
            textColor = Color.parseColor("#B09898")
        }

        chart.axisLeft.apply {
            axisMinimum = 0f
            axisMaximum = 5f
            granularity = 1f
            textSize = 10f
            textColor = Color.parseColor("#B09898")
            setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART)
        }
    }

    private fun renderLineChart(
        chart: LineChart,
        y: List<Float>,
        xLabels: List<String>,
        yMax: Float
    ) {
        val entries = y.mapIndexed { i, v -> Entry(i.toFloat(), v) }

        val set = LineDataSet(entries, "").apply {
            lineWidth = 2.2f
            setDrawCircles(false)
            setDrawValues(false)
            setDrawFilled(true)
            color = Color.parseColor("#C97B8A")
            fillColor = Color.parseColor("#F6D6DD")
        }

        chart.axisLeft.axisMaximum = yMax
        chart.data = LineData(set)
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(xLabels)
        chart.invalidate()
    }

    private fun renderBarChart(
        chart: BarChart,
        y: List<Float>,
        xLabels: List<String>,
        yMax: Float
    ) {
        val entries = y.mapIndexed { i, v -> BarEntry(i.toFloat(), v) }

        val set = BarDataSet(entries, "").apply {
            setDrawValues(false)
            color = Color.parseColor("#D9A5B3")
        }

        chart.axisLeft.axisMaximum = yMax
        chart.data = BarData(set).apply { barWidth = 0.65f }
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(xLabels)
        chart.invalidate()
    }

    private fun updateAverageUI(
        flow: List<Float>,
        symptoms: List<Float>,
        sleep: List<Float>,
        phys: List<Float>
    ) {
        val avgFlow = flow.average()
        val avgSymptom = symptoms.average()
        val avgSleep = sleep.average()
        val avgPhys = phys.average()

        tvFlowAvg.text = "Flow Analysis: ${labelFlow(avgFlow)}"
        tvSymptomAvg.text = "Symptom Analysis: ${labelSymptom(avgSymptom)}"
        tvSleepAvg.text = "Sleep Analysis: ${labelSleep(avgSleep)}"
        tvPhysicalAvg.text = "Activity Analysis: ${labelPhysical(avgPhys)}"

        tvFlowBadge.text = "${format1(avgFlow)}/5"
        tvSymptomBadge.text = "${format1(avgSymptom)}/5"
        tvSleepBadge.text = "${format1(avgSleep)}/5"
        tvPhysicalBadge.text = "${format1(avgPhys)}/5"
    }

    private fun updateInsightSummary(
        flow: List<Float>,
        symptoms: List<Float>,
        sleep: List<Float>,
        phys: List<Float>
    ) {
        val avgFlow = flow.average()
        val avgSymptom = symptoms.average()
        val avgSleep = sleep.average()
        val avgPhys = phys.average()

        tvInsightSummary.text =
            "This page shows your last 7 days of period health insight. Your flow was ${labelFlow(avgFlow).lowercase()}, " +
                    "your symptoms were ${labelSymptom(avgSymptom).lowercase()}, your sleep was ${labelSleep(avgSleep).lowercase()}, " +
                    "and your activity level was ${labelPhysical(avgPhys).lowercase()}. These charts and tips help you understand your body pattern more clearly."
    }

    private fun updateDynamicTips(
        flow: List<Float>,
        symptoms: List<Float>,
        sleep: List<Float>,
        phys: List<Float>
    ) {
        val avgFlow = flow.average()
        val avgSymptom = symptoms.average()
        val avgSleep = sleep.average()
        val avgPhys = phys.average()

        flowTipsBox.removeAllViews()
        symptomTipsBox.removeAllViews()
        sleepTipsBox.removeAllViews()
        physicalTipsBox.removeAllViews()

        when {
            avgFlow >= 4.0 -> {
                addTip(flowTipsBox, "Your flow looks heavier this week. Drink more water and watch for dizziness or unusual tiredness.")
                addTip(flowTipsBox, "Try iron-rich foods like spinach, eggs, lentils, or red meat.")
                addTip(flowTipsBox, "If your bleeding feels unusually heavy, consider speaking to a doctor.")
            }
            avgFlow >= 2.5 -> {
                addTip(flowTipsBox, "Your flow is moderate this week. Keep tracking daily changes to understand your cycle pattern better.")
                addTip(flowTipsBox, "Stay hydrated and use comfortable protection that suits your daily activity.")
            }
            avgFlow >= 1.0 -> {
                addTip(flowTipsBox, "Your flow is light this week. Light movement like walking or stretching may help you feel better.")
                addTip(flowTipsBox, "Keep logging daily so the app can detect your cycle transitions more clearly.")
            }
            else -> {
                addTip(flowTipsBox, "There was little or no flow this week. Continue tracking to build a more complete cycle pattern.")
                addTip(flowTipsBox, "Watch for unexpected spotting outside your normal period window.")
            }
        }

        when {
            avgSymptom >= 4.5 -> {
                addTip(symptomTipsBox, "You had little to no symptoms this week. That is a positive sign.")
                addTip(symptomTipsBox, "Keep maintaining good sleep, hydration, and balanced meals.")
            }
            avgSymptom >= 3.5 -> {
                addTip(symptomTipsBox, "You had mild symptoms this week. Small self-care habits may be enough to manage them.")
                addTip(symptomTipsBox, "Warm drinks, lighter meals, and rest may help with mild discomfort.")
            }
            avgSymptom >= 2.5 -> {
                addTip(symptomTipsBox, "Your symptoms were moderate this week and may have affected your daily comfort.")
                addTip(symptomTipsBox, "A heat pad, hydration, gentle movement, and enough rest may help reduce discomfort.")
                addTip(symptomTipsBox, "Magnesium-rich foods like bananas, nuts, and leafy greens may help cramps and headaches.")
            }
            avgSymptom >= 1.5 -> {
                addTip(symptomTipsBox, "You had severe symptoms this week. It is okay to slow down and prioritise rest.")
                addTip(symptomTipsBox, "Try a heat pad, hydration, and suitable pain relief if appropriate for you.")
                addTip(symptomTipsBox, "If severe symptoms happen often, it may be helpful to speak to a doctor.")
            }
            else -> {
                addTip(symptomTipsBox, "Your symptoms were very severe this week. Please do not ignore intense pain.")
                addTip(symptomTipsBox, "If this keeps happening, consider getting medical advice for proper evaluation.")
                addTip(symptomTipsBox, "Conditions like endometriosis, fibroids, or PCOS can cause severe symptoms.")
            }
        }

        when {
            avgSleep >= 4.2 -> {
                addTip(sleepTipsBox, "You slept well this week. Try to keep your bedtime routine consistent.")
                addTip(sleepTipsBox, "A cool, quiet room can help maintain good sleep quality.")
            }
            avgSleep >= 3.0 -> {
                addTip(sleepTipsBox, "Your sleep is okay, but there is room to improve.")
                addTip(sleepTipsBox, "Try sleeping and waking at similar times every day.")
                addTip(sleepTipsBox, "Reduce screen time before bed when possible.")
            }
            avgSleep >= 2.0 -> {
                addTip(sleepTipsBox, "You did not get enough quality sleep this week.")
                addTip(sleepTipsBox, "A warm shower, quiet reading, or relaxing tea may help before bed.")
                addTip(sleepTipsBox, "Avoid caffeine late in the day and keep your phone away from bed.")
            }
            else -> {
                addTip(sleepTipsBox, "Your sleep quality was poor this week. Poor sleep can worsen cramps, headaches, and tiredness.")
                addTip(sleepTipsBox, "Try creating a calming bedtime routine and avoid scrolling before sleep.")
                if (avgSymptom <= 2.5) {
                    addTip(sleepTipsBox, "Your symptoms may also be affecting your sleep. A heat pad before bed may help.")
                }
                addTip(sleepTipsBox, "If poor sleep happens often, consider speaking with a healthcare professional.")
            }
        }

        when {
            avgPhys >= 4.2 -> {
                addTip(physicalTipsBox, "You were very active this week. Great job keeping your body moving.")
                addTip(physicalTipsBox, "Remember to hydrate well and eat enough protein for recovery.")
            }
            avgPhys >= 3.0 -> {
                addTip(physicalTipsBox, "Your activity level is moderate this week. That is a healthy balance.")
                addTip(physicalTipsBox, "Walking, yoga, or stretching can help ease cramps and back pain.")
            }
            avgPhys > 0.0 -> {
                addTip(physicalTipsBox, "Your activity was a bit low this week. Even short walks can help reduce discomfort.")
                addTip(physicalTipsBox, "Try lighter movement if your body feels tired, such as stretching or slow yoga.")
                if (avgSymptom <= 2.0) {
                    addTip(physicalTipsBox, "Severe symptoms may have made movement difficult this week, and that is completely okay.")
                }
            }
            else -> {
                addTip(physicalTipsBox, "You had very little physical activity this week. Start with small and easy movement.")
                addTip(physicalTipsBox, "Short walks or gentle stretching are a good starting point.")
            }
        }
    }

    private fun addTip(container: LinearLayout, tip: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(24, 20, 24, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 12 }
            background = ContextCompat.getDrawable(this@Insight, R.drawable.bg_tip_item)
            gravity = Gravity.CENTER_VERTICAL
        }

        row.addView(
            TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                text = tip
                textSize = 13f
                setTextColor(Color.parseColor("#A52A2A"))
                setLineSpacing(0f, 1.4f)
            }
        )

        container.addView(row)
    }

    private fun parseSleepHours(raw: Any?): Int {
        return when (raw) {
            is Int -> raw
            is Long -> raw.toInt()
            is Double -> raw.toInt()
            is String -> raw.toIntOrNull() ?: 0
            else -> 0
        }
    }

    private fun flowToScore5(flow: List<String>): Int {
        val f = flow.joinToString(" ").lowercase()
        return when {
            f.contains("heavy") -> 5
            f.contains("medium") -> 4
            f.contains("moderate") -> 4
            f.contains("light") -> 2
            f.contains("spotting") -> 1
            flow.isEmpty() || f.contains("none") -> 0
            else -> 0
        }
    }

    private fun symptomToScore5(symptoms: List<String>): Int {
        if (symptoms.isEmpty()) return 5

        val scores = symptoms.mapNotNull { word ->
            val key = word.trim().lowercase()
            symptomSeverityMap[key]
                ?: symptomSeverityMap.entries.firstOrNull { (k, _) ->
                    key.contains(k) || k.contains(key)
                }?.value
        }

        return if (scores.isEmpty()) 3 else scores.average().toInt().coerceIn(1, 5)
    }

    private fun sleepToScore5(hours: Int): Int {
        return when {
            hours <= 0 -> 0
            hours in 1..4 -> 1
            hours in 5..6 -> 3
            hours in 7..9 -> 5
            hours >= 10 -> 4
            else -> 3
        }
    }

    private fun physicalToScore5(phys: List<String>): Int {
        if (phys.isEmpty()) return 0

        val p = phys.joinToString(" ").lowercase()
        return when {
            p.contains("didn't") || p.contains("didnt") -> 0
            p.contains("strength") || p.contains("cardio") -> 4
            p.contains("walk") || p.contains("yoga") -> 3
            else -> 3
        }
    }

    private fun getLogsWithinDays(allLogs: List<PeriodLogDoc>, days: Int): List<PeriodLogDoc> {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance().also { it.add(Calendar.DAY_OF_YEAR, -days) }
        val cutoff = cal.time

        return allLogs.filter { log ->
            try {
                val d = inputFormat.parse(log.date)
                d != null && !d.before(cutoff)
            } catch (e: Exception) {
                false
            }
        }
    }

    private fun labelFlow(avg: Double): String {
        return when {
            avg >= 4.0 -> "Heavy Flow"
            avg >= 2.5 -> "Moderate Flow"
            avg >= 1.0 -> "Light Flow"
            avg > 0.0 -> "Spotting"
            else -> "No Flow"
        }
    }

    private fun labelSymptom(avg: Double): String {
        return when {
            avg >= 4.5 -> "No Symptoms"
            avg >= 3.5 -> "Mild Symptoms"
            avg >= 2.5 -> "Moderate Symptoms"
            avg >= 1.5 -> "Severe Symptoms"
            else -> "Very Severe Symptoms"
        }
    }

    private fun labelSleep(avg: Double): String {
        return when {
            avg >= 4.2 -> "Good Sleep"
            avg >= 3.0 -> "Okay Sleep"
            avg >= 2.0 -> "Fair Sleep"
            else -> "Poor Sleep"
        }
    }

    private fun labelPhysical(avg: Double): String {
        return when {
            avg >= 4.2 -> "Very Active"
            avg >= 3.0 -> "Moderately Active"
            avg > 0.0 -> "Lightly Active"
            else -> "Not Active"
        }
    }

    private fun format1(v: Double): String {
        return String.format(Locale.getDefault(), "%.1f", v)
    }
}