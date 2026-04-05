package com.example.periodtrackingapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.util.Calendar
import kotlin.math.abs

class Dashboard : AppCompatActivity() {

    private lateinit var daysTextView: TextView
    private lateinit var subTitle: TextView
    private lateinit var daysLabelTextView: TextView
    private lateinit var dailyQuoteTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.dashboard_activiity)

        val profile = findViewById<Button>(R.id.btnProfile)
        val log = findViewById<Button>(R.id.btnLog)
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.navi_dashboard)

        subTitle = findViewById(R.id.Title)
        daysTextView = findViewById(R.id.days)
        daysLabelTextView = findViewById(R.id.secTitle)
        dailyQuoteTextView = findViewById(R.id.tvDailyQuote)

        requestNotificationPermission()// Asks the user to grant notification permission
        updatePeriodInfo() // Calculates and displays the period countdown or late indicator
        updateDailyQuote() // randomly displays today's quote

        log.setOnClickListener { showLogOptions() } // show 2 options for what to log

        profile.setOnClickListener {
            startActivity(Intent(this, Profile::class.java))
        }

        bottomNavigationView.setOnItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.navi_dashboard -> true
                R.id.Educational -> {
                    startActivity(Intent(this, Educational::class.java))
                    true
                }
                R.id.graph -> {
                    startActivity(Intent(this, Insight::class.java))
                    true
                }
                R.id.calendar -> {
                    startActivity(Intent(this, CalendarActivity::class.java))
                    true
                }
                else -> false
            }
        }

        bottomNavigationView.selectedItemId = R.id.navi_dashboard
    }

    // Called every time this screen comes back into view (e.g. returning from Profile)
    override fun onResume() {
        super.onResume() // Refresh the period countdown in case the user updated their data elsewhere
        updatePeriodInfo() // Refresh the daily quote (in case the date changed while the app was open)
        updateDailyQuote()
    }

    // Helper function that returns the SharedPreferences file for this user
    private fun getUserPrefs() = UserPrefsManager.getUserPrefs(this)

    // Shows an AlertDialog asking the user what they want to log today
    private fun showLogOptions() {
        val options = arrayOf(
            "🩸  Log Period Days",
            "📋  Log Symptoms & Mood"
        )
        // Build and show the dialog
        AlertDialog.Builder(this)
            .setTitle("What would you like to log?")
            .setItems(options) { _, which ->  // Runs when the user taps an option
                when (which) {
                    // Option 0: Go to the Calendar to log period days
                    0 -> startActivity(Intent(this, CalendarActivity::class.java))
                    1 -> {
                        // Passes today's date key so the Log screen opens on today
                        val intent = Intent(this, Log::class.java)
                        intent.putExtra("DATE_KEY", getTodayKey())
                        startActivity(intent)
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show() // Cancel button dismisses the dialog
    }

    private fun getTodayKey(): String {  // Returns today's date formatted as "yyyy-MM-dd" (e.g. "2025-03-15")
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        return sdf.format(java.util.Date())
    }
    // Calculates the period countdown and updates the UI text views
    private fun updatePeriodInfo() {
        val prefs = getUserPrefs() // Load the user's saved preferences
        val lastPeriodTimestamp = prefs.getLong("lastPeriodDate", 0L)  // Read the last period start date (0L means not set yet)
        val cycleLength = prefs.getInt("cycleLength", 28) // Read the cycle length, defaulting to 28 days

        if (lastPeriodTimestamp == 0L) {   // If tak period, tujuk no cycle and tap to start
            daysTextView.text = "-"
            subTitle.text = "No cycle recorded yet"
            daysLabelTextView.text = "Tap log to get started"
            return
        }

        val currentTimeMillis = System.currentTimeMillis() // Gets the current time in milliseconds

        // Calculates how many full days have passed since the recent period started
        val daysSinceLastPeriod =
            ((currentTimeMillis - lastPeriodTimestamp) / (1000L * 60 * 60 * 24)).toInt()

        // Calculates berapa lama lagi for next period
        val daysUntilNextPeriod = cycleLength - daysSinceLastPeriod

        when { // apa yg nk display for calculated values

            daysSinceLastPeriod < 0 -> { // If the date is in the future (shouldn't happen, but handle it safely)
                daysTextView.text = "-"
                subTitle.text = "Invalid date"
                daysLabelTextView.text = ""
            }
            daysUntilNextPeriod > 0 -> { // kalau cycle lenght dah 0, maksudnya nk period the next day or dah 28 hari
                daysTextView.text = daysUntilNextPeriod.toString()
                subTitle.text = "Your next cycle is in"
                daysLabelTextView.text = "days"
            }
            daysUntilNextPeriod == 0 -> { //kalau hari tu start hari pertama, maksud dah period
                daysTextView.text = "0"
                subTitle.text = "Your period is expected today"
                daysLabelTextView.text = ""
            }
            else -> { // If the period is overdue (negative days remaining)
                val daysLate = abs(daysUntilNextPeriod)
                daysTextView.text = daysLate.toString()
                subTitle.text = "Days late"
                daysLabelTextView.text = "days"
            }
        }
    }

    private fun updateDailyQuote() { // Randomly and displays quote that rotates based on the day of the year
        val quotes = listOf( //(29 qoute)

            // Health & Body
            "\"Our bodies are our gardens – our wills are our gardeners.\"– William Shakespeare",
            "\"To keep the body in good health is a duty, otherwise we shall not be able to keep our mind strong and clear.\" — Buddha",
            "\"A calm mind brings inner strength and self-confidence, so that’s very important for good health.\" – Dalai Lama",
            "\"Keep your vitality. A life without health is like a river without water.\" – Maxime Lagacé.",
            "\"If you don’t do what’s best for your body, you’re the one who comes up on the short end.\"– Julius Erving.",

            // Lifes
            "\"In three words I can sum up everything I've learned about life: it goes on.\" ― Robert Frost.",
            "\"To be yourself in a world that is constantly trying to make you something else is the greatest accomplishment.\" ― Ralph Waldo Emerson",
            "\"Imperfection is beauty, madness is genius and it's better to be absolutely ridiculous than absolutely boring.\" ― Marilyn Monroe",
            "\"A woman is like a tea bag; you never know how strong it is until it's in hot water.\" ― Eleanor Roosevelt",
            "\"I like nonsense, it wakes up the brain cells. Fantasy is a necessary ingredient in living.\" ― Dr. Seuss",

            // Strength & Resilience
            "\"Self-care is how you take your power back.\" —  Lalah Delia",
            "\"It takes strength, to feel so much. To feel so deeply.\"  Ava Reid, A Theory of Dreaming",
            "\"Be like the sun; never let the opinions of those who hate you dull your shine\" ― Matshona Dhliwayo",
            "\"The most courageous act is still to think for yourself. Aloud.\" — Coco Chanel",
            "\"I am not afraid of storms, for I am learning how to sail my ship.\" — Louisa May Alcott",

            // Awareness & Mindfulness
            "\"The body always leads us home, if we can simply learn to trust sensation.\" — Pat Ogden",
            "\"Your body hears everything your mind says.\" — Naomi Judd",
            "\"Knowing yourself is the beginning of all wisdom.\" — Aristotle",
            "\"Within you, there is a stillness and a sanctuary.\" — Hermann Hesse",
            "\"Wherever you are, be all there.\" — Jim Elliot",

            // Rest & Balance
            "\"Rest when you are weary. Refresh and renew yourself.\" — Ralph Marston",
            "\"Almost everything will work again if you unplug it for a few minutes, including you.\" — Anne Lamott",
            "\"Rest is not idleness, it is the key to a longer and happier life.\" — Walter Savage Landor",
            "\"Balance is not something you find, it's something you create.\" — Jana Kingsford",

            // Women Empowerment
            "\"A woman is the full circle. Within her is the power to create, nurture and transform.\" — Diane Mariechild",
            "\"The beauty of a woman is not in a facial mode, but the true beauty in a woman is reflected in her soul.\" — Audrey Hepburn",
            "\"Women are the real architects of society.\" — Harriet Beecher Stowe",
            "\"There is no force more powerful than a woman determined to rise.\" — W.E.B. Du Bois",
            "\"The saddest thing a girl can do is dumb herself down for a guy.\" ― Emma Watson"
        )

        val today = Calendar.getInstance() // Gets today's Calendar instance
        val dayOfYear = today.get(Calendar.DAY_OF_YEAR)  // Gets which day of the year today is (1–365)

        val quoteIndex = (dayOfYear - 1) % 28 // the quote based on day of year, berputar 28 days
        dailyQuoteTextView.text = quotes[quoteIndex]  // Shows the selected quote in the TextView
    }
    // Asks the user to grant notification permission
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission( // Check if POST_NOTIFICATIONS permission is already granted
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) { // If not yet granted, show the system permission request dialog
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), // Which permission to request
                    100 // Request code (used to identify this request in the callback)
                )
            }
        }
    }
}
