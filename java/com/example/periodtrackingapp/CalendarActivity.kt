package com.example.periodtrackingapp

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.util.Calendar


class CalendarActivity : AppCompatActivity() {

    private var periodDays: MutableSet<String> = mutableSetOf()
    private val predictedDays: MutableSet<String> = mutableSetOf()

    private lateinit var monthsContainer: LinearLayout
    private lateinit var yearTabContainer: LinearLayout
    private lateinit var yearTabScrollView: HorizontalScrollView
    private lateinit var mainScrollView: ScrollView

    private val YEARS_BACK = 3
    private val YEARS_FORWARD = 3

    private val monthNames = listOf(
        "JANUARY", "FEBRUARY", "MARCH", "APRIL",
        "MAY", "JUNE", "JULY", "AUGUST",
        "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.calendar)

        monthsContainer = findViewById(R.id.monthsContainer)
        yearTabContainer = findViewById(R.id.yearTabContainer)
        yearTabScrollView = findViewById(R.id.yearTabScrollView)
        mainScrollView = findViewById(R.id.calendarScrollView)

        val bottomNav = findViewById<BottomNavigationView>(R.id.navi_calendar)

        loadPeriodDays()
        calculatePredictedDays()
        buildYearTabs()
        buildFullCalendar()

        mainScrollView.post {
            scrollToYear(currentYear())
        }

        bottomNav.selectedItemId = R.id.calendar

        bottomNav.setOnItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.navi_dashboard -> {
                    startActivity(Intent(this, Dashboard::class.java))
                    true
                }
                R.id.calendar -> true
                R.id.Educational -> {
                    startActivity(Intent(this, Educational::class.java))
                    true
                }
                R.id.graph -> {
                    startActivity(Intent(this, Insight::class.java))
                    true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadPeriodDays()
        calculatePredictedDays()
        buildYearTabs()
        buildFullCalendar()
        mainScrollView.post { scrollToYear(currentYear()) }
    }

    // ✅ FIXED: Now uses UserPrefsManager so each user gets their own isolated data file.
    // Previously this was: getSharedPreferences("PeriodTracking", MODE_PRIVATE)
    // which gave ALL users the same shared file — meaning User A's period data
    // would overwrite User B's, and the Dashboard would read the wrong user's data.
    private fun getUserPrefs() = UserPrefsManager.getUserPrefs(this)

    private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    private fun startYear(): Int = currentYear() - YEARS_BACK

    private fun endYear(): Int = currentYear() + YEARS_FORWARD

    private fun buildYearTabs() {
        yearTabContainer.removeAllViews()
        yearTabContainer.addView(buildTabRow())

        yearTabScrollView.post {
            val currentYearView = yearTabContainer.findViewWithTag<TextView>("tab_${currentYear()}")
            currentYearView?.let { tab ->
                val scrollX = tab.left - (yearTabScrollView.width - tab.width) / 2
                yearTabScrollView.smoothScrollTo(scrollX.coerceAtLeast(0), 0)
            }
        }
    }

    private fun buildTabRow(): LinearLayout {
        val thisYear = currentYear()

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            for (year in startYear()..endYear()) {
                addView(TextView(this@CalendarActivity).apply {
                    tag = "tab_$year"
                    text = year.toString()
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setPadding(dpToPx(18), dpToPx(8), dpToPx(18), dpToPx(8))

                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(dpToPx(4), 0, dpToPx(4), 0)
                    }

                    if (year == thisYear) {
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.WHITE)
                        background = roundedBgDrawable(
                            ContextCompat.getColor(this@CalendarActivity, R.color.Deeprichred), 24f
                        )
                    } else {
                        setTypeface(null, Typeface.NORMAL)
                        setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe))
                        background = roundedBgDrawable(
                            ContextCompat.getColor(this@CalendarActivity, R.color.palePink), 24f
                        )
                    }
                    setOnClickListener { scrollToYear(year) }
                })
            }
        }
    }

    private fun scrollToYear(year: Int) {
        val target = monthsContainer.findViewWithTag<View>("year_$year") ?: return

        mainScrollView.post {
            var offsetY = 0
            var current: View = target

            while (current.parent is View && current.parent != mainScrollView) {
                offsetY += current.top
                current = current.parent as View
            }
            offsetY += current.top

            mainScrollView.smoothScrollTo(0, offsetY)
        }
    }

    private fun calculatePredictedDays() {
        predictedDays.clear()

        val prefs = getUserPrefs()
        val lastPeriodTimestamp = prefs.getLong("lastPeriodDate", 0L)
        val cycleLength = prefs.getInt("cycleLength", 28).coerceIn(15, 60)
        val periodLength = prefs.getInt("periodLength", 7).coerceIn(3, 10)

        if (lastPeriodTimestamp == 0L) return

        val lastStart = Calendar.getInstance().apply {
            timeInMillis = lastPeriodTimestamp
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startOfRange = Calendar.getInstance().apply {
            set(Calendar.YEAR, startYear())
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val endOfRange = Calendar.getInstance().apply {
            set(Calendar.YEAR, endYear())
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        fun addPredictedCycle(baseStart: Calendar) {
            for (d in 0 until periodLength) {
                val predicted = (baseStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, d)
                }

                if (predicted.before(startOfRange) || predicted.after(endOfRange)) continue

                val key = String.format(
                    "%04d-%02d-%02d",
                    predicted.get(Calendar.YEAR),
                    predicted.get(Calendar.MONTH) + 1,
                    predicted.get(Calendar.DAY_OF_MONTH)
                )

                if (!periodDays.contains(key)) {
                    predictedDays.add(key)
                }
            }
        }

        var cycleStart = lastStart.clone() as Calendar
        while (!cycleStart.after(endOfRange)) {
            if (!cycleStart.before(startOfRange)) {
                addPredictedCycle(cycleStart)
            }
            cycleStart = (cycleStart.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, cycleLength)
            }
        }

        cycleStart = (lastStart.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -cycleLength)
        }
        while (!cycleStart.before(startOfRange)) {
            addPredictedCycle(cycleStart)
            cycleStart = (cycleStart.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, -cycleLength)
            }
        }
    }

    private fun buildFullCalendar() {
        monthsContainer.removeAllViews()

        for (year in startYear()..endYear()) {
            addYearHeader(year)

            for (month in 0..11) {
                addMonthHeader(monthNames[month])
                addDayHeaders()

                val grid = GridLayout(this).apply {
                    columnCount = 7
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dpToPx(8)
                    }
                }

                buildMonthGrid(grid, year, month)
                monthsContainer.addView(grid)
                addMonthLegend(year, month)

                monthsContainer.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dpToPx(1)
                    ).apply {
                        setMargins(0, dpToPx(8), 0, dpToPx(16))
                    }
                    setBackgroundColor(ContextCompat.getColor(this@CalendarActivity, R.color.palePink))
                })
            }
        }
    }

    private fun addYearHeader(year: Int) {
        if (year != startYear()) {
            monthsContainer.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(3)
                ).apply {
                    setMargins(0, dpToPx(8), 0, dpToPx(8))
                }
                setBackgroundColor(ContextCompat.getColor(this@CalendarActivity, R.color.Deeprichred))
            })
        }

        monthsContainer.addView(TextView(this).apply {
            tag = "year_$year"
            text = year.toString()
            textSize = 30f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dpToPx(16), 0, dpToPx(16))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            setTextColor(
                if (year == currentYear()) {
                    ContextCompat.getColor(this@CalendarActivity, R.color.Deeprichred)
                } else {
                    ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe)
                }
            )
        })
    }

    private fun addMonthHeader(monthName: String) {
        monthsContainer.addView(TextView(this).apply {
            text = monthName
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dpToPx(2)
            }
        })
    }

    private fun addDayHeaders() {
        val cellWidth = getDayCellWidth()

        val row = GridLayout(this).apply {
            columnCount = 7
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dpToPx(4)
            }
        }

        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
            row.addView(TextView(this).apply {
                layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED)
                ).apply {
                    width = cellWidth
                    height = dpToPx(28)
                    setMargins(dpToPx(2), 0, dpToPx(2), 0)
                }
                text = day
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe))
            })
        }

        monthsContainer.addView(row)
    }

    private fun buildMonthGrid(grid: GridLayout, year: Int, month: Int) {
        grid.removeAllViews()
        grid.columnCount = 7

        val cal = Calendar.getInstance().apply {
            set(year, month, 1)
            firstDayOfWeek = Calendar.MONDAY
        }

        var firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY
        if (firstDayOfWeek < 0) firstDayOfWeek += 7

        repeat(firstDayOfWeek) {
            grid.addView(createEmptyCell())
        }

        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        for (day in 1..daysInMonth) {
            val dateKey = String.format("%04d-%02d-%02d", year, month + 1, day)
            val isPeriodDay = periodDays.contains(dateKey)
            val isPredictedDay = predictedDays.contains(dateKey)

            val cell = createDayCell(day.toString(), isPeriodDay, isPredictedDay)
            cell.setOnClickListener { openLog(dateKey) }
            grid.addView(cell)
        }
    }

    private fun createEmptyCell(): View {
        return View(this).apply {
            layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED)
            ).apply {
                width = getDayCellWidth()
                height = dpToPx(44)
                setMargins(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2))
            }
        }
    }

    private fun createDayCell(text: String, isPeriodDay: Boolean, isPredictedDay: Boolean): TextView {
        return TextView(this).apply {
            layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED)
            ).apply {
                width = getDayCellWidth()
                height = dpToPx(44)
                setMargins(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2))
            }

            this.text = text
            gravity = Gravity.CENTER
            textSize = 14f

            when {
                isPeriodDay -> {
                    background = ContextCompat.getDrawable(this@CalendarActivity, R.drawable.circle)
                    backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(this@CalendarActivity, R.color.Deeprichred)
                    )
                    setTextColor(Color.WHITE)
                    setTypeface(null, Typeface.BOLD)
                }
                isPredictedDay -> {
                    background = ContextCompat.getDrawable(this@CalendarActivity, R.drawable.circle)
                    backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(this@CalendarActivity, R.color.palePink)
                    )
                    setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe))
                    setTypeface(null, Typeface.NORMAL)
                }
                else -> {
                    background = null
                    setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe))
                    setTypeface(null, Typeface.NORMAL)
                }
            }
        }
    }

    private fun addMonthLegend(year: Int, month: Int) {
        val prefix = String.format("%04d-%02d", year, month + 1)
        val hasPredicted = predictedDays.any { it.startsWith(prefix) }
        val hasPeriod = periodDays.any { it.startsWith(prefix) }

        if (!hasPredicted && !hasPeriod) return

        val legendRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dpToPx(4), 0, dpToPx(8))
            }
        }

        if (hasPeriod) addLegendItem(legendRow, R.color.Deeprichred, "Period")
        if (hasPredicted) addLegendItem(legendRow, R.color.palePink, "Predicted")

        monthsContainer.addView(legendRow)
    }

    private fun addLegendItem(parent: LinearLayout, colorRes: Int, label: String) {
        parent.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(10), dpToPx(10)).apply {
                setMargins(dpToPx(8), 0, dpToPx(4), 0)
            }
            background = ContextCompat.getDrawable(this@CalendarActivity, R.drawable.circle)
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this@CalendarActivity, colorRes)
            )
        })

        parent.addView(TextView(this).apply {
            text = label
            textSize = 11f
            setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.Darkcoffe))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, dpToPx(16), 0)
            }
        })
    }

    private fun getDayCellWidth(): Int {
        val screenWidth = resources.displayMetrics.widthPixels
        val horizontalPadding = dpToPx(16) * 2
        val totalCellMargins = dpToPx(2) * 2 * 7
        return (screenWidth - horizontalPadding - totalCellMargins) / 7
    }

    private fun openLog(dateKey: String) {
        val intent = Intent(this, Log::class.java)
        intent.putExtra("DATE_KEY", dateKey)
        intent.putExtra("IS_ALREADY_PERIOD", periodDays.contains(dateKey))
        intent.putExtra("IS_PREDICTED_PERIOD", predictedDays.contains(dateKey))
        startActivity(intent)
    }

    private fun loadPeriodDays() {
        val prefs = getUserPrefs()
        val savedSet = prefs.getStringSet("periodDays", emptySet()) ?: emptySet()
        periodDays = savedSet.toMutableSet()
    }

    private fun roundedBgDrawable(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(color)
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
