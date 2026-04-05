package com.example.periodtrackingapp

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.NumberPicker
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class Cycle_Lenght : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.cycle_lenght)

        val back = findViewById<ImageButton>(R.id.btnBack)
        val forward = findViewById<ImageButton>(R.id.btnForward)
        val numberPicker = findViewById<NumberPicker>(R.id.numberPicker)
        val txtCycleValue = findViewById<TextView>(R.id.txtCycleValue)

        // ✅ FIXED: Now reads from the current logged-in user's own file via UserPrefsManager
        // (e.g. "PeriodTracking_alice") instead of the hardcoded shared "PeriodTracking" file.
        // Previously, if Alice saved cycleLength = 30 and Bob saved cycleLength = 25,
        // they would overwrite each other. Now each user has their own separate value.
        // Dashboard and CalendarActivity both read cycleLength from the same per-user file,
        // so after this fix the countdown and predicted days will reflect the correct
        // cycle length for whoever is currently logged in.
        val sharedPreferences = UserPrefsManager.getUserPrefs(this)

        // Reads the saved cycle length for this user, defaulting to 28 days if not yet set
        val savedCycleLength = sharedPreferences.getInt("cycleLength", 28)

        numberPicker.minValue = 21 // Minimum selectable cycle length
        numberPicker.maxValue = 35 // Maximum selectable cycle length
        numberPicker.value = savedCycleLength // Start the picker at the previously saved value
        txtCycleValue.text = "$savedCycleLength days" // Show the saved value as text

        numberPicker.setFormatter { value -> "$value days" } // Adds " days" after each number in the picker

        numberPicker.setOnValueChangedListener { _, _, newVal -> // Runs whenever the user scrolls to a new number
            txtCycleValue.text = "$newVal days" // Update the display text
        }

        back.setOnClickListener {
            startActivity(Intent(this, BeginPeriod::class.java))
            finish()
        }

        forward.setOnClickListener {
            val selectedCycleLength = numberPicker.value

            // ✅ FIXED: Saves cycleLength and periodLength to the current user's own file.
            // Previously saved to the shared "PeriodTracking" file, so Dashboard and
            // CalendarActivity (which read from the per-user file) would always fall back
            // to the default 28-day cycle even if the user had chosen a different length.
            sharedPreferences.edit()
                .putInt("cycleLength", selectedCycleLength) // Save the chosen cycle length
                .putInt("periodLength", 7) // Save the default period length of 7 days
                .apply()

            startActivity(Intent(this, Dashboard::class.java))
            finish()
        }
    }
}