package com.example.periodtrackingapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth // lateinit = will be assigned later
    private lateinit var newUserButton: Button //bagi tahu user if she is new or not ?
    private lateinit var existingUserText: Button
    private lateinit var titleText: TextView
    private lateinit var helpButton: Button //for user manual

    override fun onCreate(savedInstanceState: Bundle?) { //what the srceen see first
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        NotificationHelper.setup(this) //// Sets up the notification channel and schedules daily reminders

        titleText      = findViewById(R.id.titleText)
        newUserButton  = findViewById(R.id.newUserButton)
        existingUserText = findViewById(R.id.existingUserText)
        helpButton     = findViewById(R.id.helpButton)

        setupWelcomeScreen() // Calls the function that wires up all button click actions
    }

    private fun setupWelcomeScreen() {
        newUserButton.setOnClickListener {
            startActivity(Intent(this, SignUp::class.java))
        } //tekan butang ni terus ker signup page

        existingUserText.setOnClickListener {
            startActivity(Intent(this, Login::class.java))
        } //tekan sini login page

        // Opens your YouTube help video directly
        helpButton.setOnClickListener {//intent for go to the youtube app
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://youtu.be/SIXTGkrBcIk?si=RwIH8ymJ0N08BWVN")//its for clickable link, so andorid nampak dia terus ke link youtube tu
            )
            startActivity(intent) //ini kalau user tak tahu guna, tekan help manual
        }
    }
}
