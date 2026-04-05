package com.example.periodtrackingapp

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class Log : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var dateKey: String

    private lateinit var seekBar: SeekBar
    private lateinit var textViewSleep: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvEditBadge: TextView

    private lateinit var flow: ChipGroup
    private lateinit var mood: ChipGroup
    private lateinit var symptoms: ChipGroup
    private lateinit var physical: ChipGroup

    private var isEditingExisting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.log)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        dateKey = intent.getStringExtra("DATE_KEY") ?: getTodayKey()

        val dateTv = findViewById<TextView>(R.id.tvDate)
        dateTv.text = formatDateKey(dateKey)

        flow = findViewById(R.id.flow)
        mood = findViewById(R.id.mood)
        symptoms = findViewById(R.id.symptoms)
        physical = findViewById(R.id.PhysicalActivity)

        val saveBtn = findViewById<Button>(R.id.btnsave)
        val cancelBtn = findViewById<Button>(R.id.btncancle)

        seekBar = findViewById(R.id.seekSleep)
        textViewSleep = findViewById(R.id.sleepQuality)
        tvSummary = findViewById(R.id.tvSummary)

        tvEditBadge = findViewById(R.id.tvEditBadge)
        tvEditBadge.visibility = View.GONE

        seekBar.max = 24
        seekBar.progress = 8
        textViewSleep.text = "Sleep Quality: ${seekBar.progress} hrs"

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                textViewSleep.text = "Sleep Quality: $progress hrs"
                refreshSummaryFromUi()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        setChipGroupListener(flow)
        setChipGroupListener(mood)
        setChipGroupListener(symptoms)
        setChipGroupListener(physical)

        loadExistingLog()

        saveBtn.setOnClickListener { saveLog() }
        cancelBtn.setOnClickListener { finish() }
    }

    private fun getUserPrefs(): android.content.SharedPreferences {
        return UserPrefsManager.getUserPrefs(this)
    }

    private fun saveLog() {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedFlow = getSelectedChipTexts(flow)
        val selectedMood = getSelectedChipTexts(mood)
        val selectedSymp = getSelectedChipTexts(symptoms)
        val selectedPhys = getSelectedChipTexts(physical)
        val sleepHours = seekBar.progress

        val logData = hashMapOf(
            "date" to dateKey,
            "flow" to selectedFlow,
            "mood" to selectedMood,
            "symptoms" to selectedSymp,
            "physicalActivity" to selectedPhys,
            "sleepHours" to sleepHours,
            "savedAt" to System.currentTimeMillis()
        )

        firestore.collection("users")
            .document(user.uid)
            .collection("periodLogs")
            .document(dateKey)
            .set(logData)
            .addOnSuccessListener {
                markPeriodDay(dateKey, selectedFlow)
                updateSummary(selectedFlow, selectedMood, selectedSymp, selectedPhys, sleepHours)

                val advice = getHealthAdvice(
                    selectedFlow,
                    selectedMood,
                    selectedSymp,
                    selectedPhys,
                    sleepHours
                )

                val title = if (isEditingExisting) "✏️ Log Updated" else "💜 The Causes"

                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(advice)
                    .setPositiveButton("Got it!") { dialog, _ ->
                        dialog.dismiss()
                        setResult(RESULT_OK)
                        finish()
                    }
                    .show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "FAILED: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun loadExistingLog() {
        val user = auth.currentUser ?: run {
            tvSummary.text = "Please log in to load your saved logs."
            return
        }

        firestore.collection("users")
            .document(user.uid)
            .collection("periodLogs")
            .document(dateKey)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    isEditingExisting = true

                    tvEditBadge.visibility = View.VISIBLE
                    tvEditBadge.text = "✏️ Editing existing log — changes will overwrite"

                    val savedFlow = (document.get("flow") as? List<*>)?.map { it.toString() } ?: emptyList()
                    val savedMood = (document.get("mood") as? List<*>)?.map { it.toString() } ?: emptyList()
                    val savedSymp = (document.get("symptoms") as? List<*>)?.map { it.toString() } ?: emptyList()
                    val savedPhys = (document.get("physicalActivity") as? List<*>)?.map { it.toString() } ?: emptyList()
                    val savedSleep = (document.getLong("sleepHours") ?: 8L).toInt()

                    checkChipsByText(flow, savedFlow)
                    checkChipsByText(mood, savedMood)
                    checkChipsByText(symptoms, savedSymp)
                    checkChipsByText(physical, savedPhys)

                    seekBar.progress = savedSleep
                    textViewSleep.text = "Sleep Quality: $savedSleep hrs"

                    updateSummary(savedFlow, savedMood, savedSymp, savedPhys, savedSleep)
                } else {
                    isEditingExisting = false
                    refreshSummaryFromUi()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading log", Toast.LENGTH_SHORT).show()
                refreshSummaryFromUi()
            }
    }

    private fun markPeriodDay(dateKey: String, selectedFlow: List<String>) {
        val prefs = getUserPrefs()
        val oldSet = prefs.getStringSet("periodDays", emptySet()) ?: emptySet()
        val periodDays = oldSet.toMutableSet()

        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val tappedDate = inputFormat.parse(dateKey) ?: return

        // ONLY heavy, medium, light = period
        val normalizedFlow = selectedFlow.map { it.trim().lowercase() }
        val isPeriodFlow = normalizedFlow.any {
            it == "heavy" || it == "medium" || it == "light"
        }

        if (isPeriodFlow) {
            // Check if tapped date already belongs to an existing 7-day cycle
            val existingCycleStart = findExistingCycleStart(periodDays, tappedDate, inputFormat)

            // If yes, keep that cycle start
            // If no, this tapped date becomes a brand new period start
            val periodStart = existingCycleStart ?: tappedDate

            val calendar = Calendar.getInstance().apply { time = periodStart }
            val newPeriodDays = mutableSetOf<String>()

            // Always mark exactly 7 days from the start date
            for (i in 0 until 7) {
                newPeriodDays.add(inputFormat.format(calendar.time))
                calendar.add(Calendar.DAY_OF_MONTH, 1)
            }

            periodDays.addAll(newPeriodDays)

            prefs.edit()
                .putStringSet("periodDays", periodDays)
                .putLong("lastPeriodDate", periodStart.time)
                .apply()

        } else {
            // If user edits the log and removes heavy/medium/light,
            // remove the current cycle that contains this tapped date
            val existingCycleStart = findExistingCycleStart(periodDays, tappedDate, inputFormat)

            if (existingCycleStart != null) {
                val calendar = Calendar.getInstance().apply { time = existingCycleStart }
                for (i in 0 until 7) {
                    periodDays.remove(inputFormat.format(calendar.time))
                    calendar.add(Calendar.DAY_OF_MONTH, 1)
                }

                prefs.edit()
                    .putStringSet("periodDays", periodDays)
                    .apply()
            }
        }
    }

    private fun findExistingCycleStart(
        periodDays: Set<String>,
        tappedDate: Date,
        inputFormat: SimpleDateFormat
    ): Date? {
        val tappedCal = Calendar.getInstance().apply {
            time = tappedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var earliestStart: Date? = null

        for (savedDay in periodDays) {
            val savedDate = inputFormat.parse(savedDay) ?: continue
            val savedCal = Calendar.getInstance().apply {
                time = savedDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val diffDays =
                ((tappedCal.timeInMillis - savedCal.timeInMillis) / (1000L * 60 * 60 * 24)).toInt()

            // if tapped date is inside a saved 7-day cycle, keep the earliest day
            if (diffDays in 0..6) {
                if (earliestStart == null || savedDate.before(earliestStart)) {
                    earliestStart = savedDate
                }
            }
        }

        return earliestStart
    }

    private fun getHealthAdvice(
        selectedFlow: List<String>,
        selectedMood: List<String>,
        selectedSymp: List<String>,
        selectedPhys: List<String>,
        sleepHours: Int
    ): String {

        val flow = selectedFlow.map { it.trim().lowercase() }
        val mood = selectedMood.map { it.trim().lowercase() }
        val symp = selectedSymp.map { it.trim().lowercase() }
        val phys = selectedPhys.map { it.trim().lowercase() }

        val isNoneFlow = flow.isEmpty() || flow.any { it == "none" }
        val hasHeavyFlow = flow.any { it == "heavy" }
        val hasSpotting = flow.any { it == "spotting" }
        val hasMediumFlow = flow.any { it == "medium" }

        val hasAnxiety = mood.any { it.contains("anxiety") || it.contains("anxious") }
        val hasHappy = mood.any { it.contains("happy") }
        val hasSad = mood.any { it.contains("sad") }
        val hasIrritable = mood.any { it.contains("irritable") }
        val hasCalm = mood.any { it.contains("calm") }
        val hasTiredMood = mood.any { it.contains("tired") }
        val hasMad = mood.any { it.contains("mad") }
        val hasMoodSwings = mood.any { it.contains("mood swing") }

        val hasCramps = symp.any { it == "cramps" }
        val hasHeadache = symp.any { it == "headache" }
        val hasNausea = symp.any { it == "nausea" }
        val hasBloating = symp.any { it == "bloating" }
        val hasBackPain = symp.any { it == "back pain" }
        val hasAcne = symp.any { it == "acne" }
        val hasInsomnia = symp.any { it == "insomnia" }
        val hasCraving = symp.any { it == "craving" }
        val hasNoSymptoms = symp.isEmpty()

        val hasNoExercise = phys.isEmpty() || phys.any { it.contains("didn't exercise") }
        val hasExercise = !hasNoExercise

        val noSleep = sleepHours == 0
        val poorSleep = sleepHours in 1..4
        val okSleep = sleepHours in 5..6
        val goodSleep = sleepHours in 7..9
        val overSleep = sleepHours > 9

        val advice = StringBuilder()

        when {
            isNoneFlow -> {
                advice.appendLine("📋 No Flow Logged (Symptom Log Only):")
                advice.appendLine("• This day is saved as a symptom-only log and will not count as a period day on your calendar.")
                advice.appendLine("• Tracking symptoms outside your period helps identify patterns over time.")
                advice.appendLine()
            }
            hasHeavyFlow -> {
                advice.appendLine("🩸 Heavy Flow — Why is this happening?")
                advice.appendLine("• According to Mayo Clinic, heavy menstrual bleeding (medically called menorrhagia) occurs when the balance between oestrogen and progesterone is disrupted, causing the uterine lining to become too thick and shed excessively.")
                advice.appendLine("• Common causes include uterine fibroids, adenomyosis, PCOS, or hormonal imbalance — all well-documented by Cleveland Clinic.")
                advice.appendLine("• ⚠️ Seek medical advice if you soak through a pad or tampon every hour for more than 2 hours in a row, or if bleeding lasts more than 7 days. (Source: Mayo Clinic)")
                advice.appendLine()
            }
            hasMediumFlow -> {
                advice.appendLine("🩸 Medium Flow — What does this mean?")
                advice.appendLine("• A medium flow typically reflects a balanced hormonal cycle and a healthy average uterine lining thickness.")
                advice.appendLine("• According to Cleveland Clinic, a normal period lasts 3–7 days with a cycle ranging from 21–35 days. Medium flow falls within the healthy range.")
                advice.appendLine()
            }
            hasSpotting -> {
                advice.appendLine("🩸 Spotting — What causes it?")
                advice.appendLine("• Spotting refers to very light bleeding between periods that does not require a pad or tampon.")
                advice.appendLine("• According to Mayo Clinic Health System, common causes include hormonal changes, ovulation, birth control, or early pregnancy. Spotting that becomes frequent or heavy should be evaluated by a doctor.")
                advice.appendLine()
            }
        }

        when {
            hasAnxiety && hasMoodSwings -> {
                advice.appendLine("😟 Anxiety + Mood Swings — Why is this happening?")
                advice.appendLine("• PMS affects approximately 47.8% of reproductive-age women worldwide, with mood swings and anxiety among the most reported symptoms.")
                advice.appendLine("• These symptoms are linked to fluctuating oestrogen and serotonin levels during the luteal phase of your cycle.")
                advice.appendLine()
            }
            hasAnxiety && hasIrritable -> {
                advice.appendLine("😤 Anxiety + Irritability — Why is this happening?")
                advice.appendLine("• During the luteal phase (days 15–28), declining oestrogen and progesterone can reduce serotonin levels in the brain, directly causing irritability and anxiety.")
                advice.appendLine()
            }
            hasSad && hasIrritable -> {
                advice.appendLine("😢 Sadness + Irritability — Why is this happening?")
                advice.appendLine("• Dropping hormone levels directly affect serotonin, often causing low mood and irritability in the first 1–3 days of your period.")
                advice.appendLine()
            }
            hasCalm -> {
                advice.appendLine("😌 Feeling Calm — What does this reflect?")
                advice.appendLine("• During the luteal phase, rising progesterone has a calming, sedative-like effect on the nervous system.")
                advice.appendLine()
            }
            hasAnxiety -> {
                advice.appendLine("😰 Anxiety — Why is this happening?")
                advice.appendLine("• Fluctuating serotonin levels are a key trigger for anxiety during the menstrual cycle.")
                advice.appendLine()
            }
            hasSad -> {
                advice.appendLine("😢 Low Mood / Sadness — Why is this happening?")
                advice.appendLine("• Low mood around your period is caused by hormonal fluctuations that reduce serotonin — the brain's natural mood stabiliser.")
                advice.appendLine()
            }
            hasMoodSwings -> {
                advice.appendLine("🎢 Mood Swings — Why is this happening?")
                advice.appendLine("• Mood swings are one of the most common overlapping symptoms of PMS, linked to the interaction between oestrogen, progesterone, serotonin, and GABA.")
                advice.appendLine()
            }
            hasIrritable -> {
                advice.appendLine("😤 Irritability — Why is this happening?")
                advice.appendLine("• The drop in oestrogen and progesterone after ovulation can cause a serotonin deficiency, directly triggering irritability and tension.")
                advice.appendLine()
            }
            hasHappy -> {
                advice.appendLine("😊 Feeling Happy — What does this reflect?")
                advice.appendLine("• Positive mood often reflects healthy endorphin and serotonin activity.")
                advice.appendLine()
            }
            hasTiredMood -> {
                advice.appendLine("😴 Feeling Tired — Why is this happening?")
                advice.appendLine("• Fatigue in women is commonly caused by iron deficiency anaemia, hormonal fluctuations, thyroid issues, or chronic stress.")
                advice.appendLine()
            }
            hasMad -> {
                advice.appendLine("😡 Feeling Angry — Why is this happening?")
                advice.appendLine("• Anger and irritability are among the most frequently reported PMDD and PMS symptoms.")
                advice.appendLine()
            }
        }

        if (hasCramps && hasHeadache && hasNausea) {
            advice.appendLine("🤕 Cramps + Headache + Nausea — Why all three together?")
            advice.appendLine("• Higher prostaglandin levels are associated with more severe cramps, headaches, and nausea together.")
            advice.appendLine()
        } else {
            if (hasCramps && hasBloating) {
                advice.appendLine("🤕 Cramps + Bloating — Why is this happening?")
                advice.appendLine("• Cramps occur when prostaglandins cause the uterus to contract. Bloating commonly accompanies this due to hormonal effects on the digestive system.")
                advice.appendLine()
            }
            if (hasHeadache) {
                advice.appendLine("🤯 Headache — Why is this happening?")
                advice.appendLine("• Hormonal fluctuations — especially the drop in oestrogen before menstruation — are a common headache trigger.")
                advice.appendLine()
            }
            if (hasNausea) {
                advice.appendLine("🤢 Nausea — Why is this happening?")
                advice.appendLine("• Prostaglandins released during menstruation can affect the digestive system, causing nausea.")
                advice.appendLine()
            }
        }

        if (hasBloating && !(hasCramps && hasBloating)) {
            advice.appendLine("🫧 Bloating — Why is this happening?")
            advice.appendLine("• Bloating before and during your period is caused by hormonal changes that slow digestion and cause water and gas retention.")
            advice.appendLine()
        }
        if (hasBackPain) {
            advice.appendLine("🔙 Back Pain — Why is this happening?")
            advice.appendLine("• Prostaglandins can cause pain to radiate from the uterus to the lower back and thighs during menstruation.")
            advice.appendLine()
        }
        if (hasAcne) {
            advice.appendLine("🧴 Acne — Why is this happening?")
            advice.appendLine("• Rising androgens before menstruation increase sebum production, which can clog pores and cause breakouts.")
            advice.appendLine()
        }
        if (hasInsomnia) {
            advice.appendLine("🌙 Insomnia — Why is this happening?")
            advice.appendLine("• Sleep disturbances affect up to 70% of women with PMS/PMDD during the late luteal phase.")
            advice.appendLine()
        }
        if (hasCraving) {
            advice.appendLine("🍫 Food Cravings — Why is this happening?")
            advice.appendLine("• Serotonin drops during the luteal phase trigger cravings, particularly for carbohydrates and sweets.")
            advice.appendLine()
        }
        if (hasNoSymptoms) {
            advice.appendLine("✅ No Symptoms Logged:")
            advice.appendLine("• Feeling well today — that is worth noting!")
            advice.appendLine()
        }

        when {
            hasNoExercise && (hasAnxiety || hasSad || hasCramps) -> {
                advice.appendLine("🏃 No Exercise Today (with mood/pain symptoms):")
                advice.appendLine("• Even a gentle 10-minute walk or stretching can meaningfully reduce cramp intensity and improve mood.")
                advice.appendLine()
            }
            hasNoExercise -> {
                advice.appendLine("🏃 No Exercise Today:")
                advice.appendLine("• Aim for light movement tomorrow — even a short walk supports hormonal balance.")
                advice.appendLine()
            }
            hasExercise -> {
                advice.appendLine("💪 Exercised Today — Great choice!")
                advice.appendLine("• Regular exercise reduces prostaglandin-related cramps and boosts serotonin and endorphins.")
                advice.appendLine()
            }
        }

        when {
            noSleep -> {
                advice.appendLine("😴 Sleep — 0 Hours Logged:")
                advice.appendLine("• Complete sleep deprivation significantly elevates cortisol, which suppresses reproductive hormones.")
                advice.appendLine()
            }
            poorSleep -> {
                advice.appendLine("😴 Sleep — Only $sleepHours Hour(s):")
                advice.appendLine("• Sleeping 5 hours or less is significantly associated with menstrual cycle irregularity.")
                advice.appendLine()
            }
            okSleep -> {
                advice.appendLine("😴 Sleep — $sleepHours Hours:")
                advice.appendLine("• At 5–6 hours, you may be missing critical REM sleep where emotional regulation is restored.")
                advice.appendLine()
            }
            goodSleep -> {
                advice.appendLine("✅ Sleep — $sleepHours Hours (Healthy Range):")
                advice.appendLine("• Sleeping 7–9 hours supports balanced reproductive hormone production and reduced cramp severity.")
                advice.appendLine()
            }
            overSleep -> {
                advice.appendLine("💤 Sleep — $sleepHours Hours (Oversleeping):")
                advice.appendLine("• Sleeping significantly more than 9 hours can disrupt the body's circadian rhythm.")
                advice.appendLine()
            }
        }

        val wellnessScore = listOf(
            goodSleep,
            hasExercise,
            hasHappy || hasCalm,
            !hasCramps,
            !hasHeavyFlow,
            !hasAnxiety,
            !hasSad
        ).count { it }

        advice.appendLine("─────────────────────")
        when {
            wellnessScore >= 6 -> advice.appendLine("🌟 Overall: Excellent day! Your body is well supported.")
            wellnessScore >= 4 -> advice.appendLine("💛 Overall: Pretty good day! A few things to improve but you're doing well.")
            wellnessScore >= 2 -> advice.appendLine("🤍 Overall: Challenging day. Focus on sleep, hydration, and gentle movement.")
            else -> advice.appendLine("🫶 Overall: Really hard day. Rest, be gentle with yourself, and take it one hour at a time.")
        }

        return advice.toString()
    }

    private fun getTodayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun formatDateKey(key: String): String {
        return try {
            val input = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val output = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val date = input.parse(key)
            output.format(date!!).uppercase()
        } catch (e: Exception) {
            key
        }
    }

    private fun setChipGroupListener(group: ChipGroup) {
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? Chip ?: continue
            chip.setOnCheckedChangeListener { _, _ -> refreshSummaryFromUi() }
        }
    }

    private fun getSelectedChipTexts(chipGroup: ChipGroup): List<String> {
        val selected = mutableListOf<String>()
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as? Chip ?: continue
            if (chip.isChecked) selected.add(chip.text.toString())
        }
        return selected
    }

    private fun checkChipsByText(chipGroup: ChipGroup, texts: List<String>) {
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as? Chip ?: continue
            val label = chip.text.toString().trim()
            chip.isChecked = texts.any { it.trim().equals(label, ignoreCase = true) }
        }
    }

    private fun refreshSummaryFromUi() {
        val selectedFlow = getSelectedChipTexts(flow)
        val selectedMood = getSelectedChipTexts(mood)
        val selectedSymp = getSelectedChipTexts(symptoms)
        val selectedPhys = getSelectedChipTexts(physical)
        updateSummary(selectedFlow, selectedMood, selectedSymp, selectedPhys, seekBar.progress)
    }

    private fun updateSummary(
        flow: List<String>,
        mood: List<String>,
        symp: List<String>,
        phys: List<String>,
        sleepHours: Int
    ) {
        val flowText = if (flow.isEmpty()) "None" else flow.joinToString(", ")
        val moodText = if (mood.isEmpty()) "None" else mood.joinToString(", ")
        val sympText = if (symp.isEmpty()) "None" else symp.joinToString(", ")
        val physText = if (phys.isEmpty()) "None" else phys.joinToString(", ")

        tvSummary.text =
            "Flow: $flowText\n" +
                    "Mood: $moodText\n" +
                    "Symptoms: $sympText\n" +
                    "Activity: $physText\n" +
                    "Sleep: $sleepHours hrs"
    }
}