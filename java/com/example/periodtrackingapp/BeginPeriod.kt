package com.example.periodtrackingapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class BeginPeriod : AppCompatActivity() {

    private var selectedDateTimestamp: Long = 0L // Starts at 0L to indicate "no date selected yet"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.begin_period)

        val button = findViewById<Button>(R.id.btnSelectDate)
        val textView = findViewById<TextView>(R.id.txtSelectedDate)
        val forward = findViewById<ImageButton>(R.id.btnForward)

        button.setOnClickListener {
            val constraints = CalendarConstraints.Builder() // Build constraints that restrict user from picking a future date
                .setEnd(MaterialDatePicker.todayInUtcMilliseconds()) // Only allow up to today
                .build()

            val datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Recent Period Date") // Title shown at top of dialog
                .setCalendarConstraints(constraints) // Apply the date restriction
                .build()

            datePicker.show(supportFragmentManager, "DATE_PICKER") // Show the date picker dialog

            // Runs when the user taps OK/confirm in the date picker
            datePicker.addOnPositiveButtonClickListener { selection ->
                selectedDateTimestamp = selection

                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) // Format as 13 May 202X
                val formattedDate = sdf.format(Date(selection)) // Convert to readable format
                textView.text = "Selected: $formattedDate" // Display the selected date
            }
        }

        forward.setOnClickListener {
            if (selectedDateTimestamp != 0L) { // If the user already selected a date

                // ✅ FIXED: Now saves to the current logged-in user's own file
                // (e.g. "PeriodTracking_alice") via UserPrefsManager.
                // Previously used getSharedPreferences("PeriodTracking", MODE_PRIVATE)
                // which saved ALL users' data into one shared file — so the Dashboard
                // and Calendar could never find the correct user's period date.
                val prefs = UserPrefsManager.getUserPrefs(this)
                prefs.edit()
                    .putLong("lastPeriodDate", selectedDateTimestamp) // Save the selected date timestamp
                    .apply()

                generateSevenPeriodDays(selectedDateTimestamp) // Generate and save 7 period days from selected date

                startActivity(Intent(this, Cycle_Lenght::class.java))
                finish()
            } else {
                // If the user hasn't selected a date yet
                Toast.makeText(
                    this,
                    "Please select a date first",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Generates 7 date strings starting from the given timestamp and saves them
    // in the current user's SharedPreferences as their period days
    private fun generateSevenPeriodDays(startTimestamp: Long) {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = startTimestamp // Decode timestamp into a real date

        val newPeriodDays = mutableSetOf<String>() // Empty set to hold the 7 date strings

        for (i in 0 until 7) {
            val tempCal = calendar.clone() as Calendar // Clone so we don't modify the original
            tempCal.add(Calendar.DAY_OF_MONTH, i) // Move forward i days

            // Format the date as "YYYY-MM-DD" (e.g. "2025-03-15")
            val dateKey = String.format(
                Locale.getDefault(),
                "%04d-%02d-%02d", // 4-digit year, 2-digit month, 2-digit day
                tempCal.get(Calendar.YEAR),
                tempCal.get(Calendar.MONTH) + 1, // Month is 0-based in Calendar, so +1
                tempCal.get(Calendar.DAY_OF_MONTH)
            )

            newPeriodDays.add(dateKey) // Add this date string to the set
        }

        // ✅ FIXED: Now reads and writes to the current user's own file via UserPrefsManager.
        // Previously used getSharedPreferences("PeriodTracking", MODE_PRIVATE) which wrote
        // to a shared file — so CalendarActivity (also now fixed) could never find
        // this user's period days and the calendar showed nothing highlighted.
        val prefs = UserPrefsManager.getUserPrefs(this)

        val existing = prefs.getStringSet("periodDays", emptySet())
            ?.toMutableSet() // Convert to mutable so we can add to it
            ?: mutableSetOf() // If null, start fresh

        existing.addAll(newPeriodDays) // Merge the new 7 days into any existing period days

        prefs.edit()
            .putStringSet("periodDays", existing) // Save the merged set back
            .apply()
    }
}