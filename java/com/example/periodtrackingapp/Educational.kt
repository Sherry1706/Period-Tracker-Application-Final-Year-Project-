package com.example.periodtrackingapp

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.google.android.material.bottomnavigation.BottomNavigationView

class Educational : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.educational)

        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.Educational)

        // Sets up the first accordion section
        setupAccordion(
            header = findViewById<LinearLayout>(R.id.header1),  // The tappable title row
            content = findViewById<LinearLayout>(R.id.content1), // The expandable body
            arrow = findViewById<ImageView>(R.id.arrow1)         // The arrow icon that rotates
        )
        // Sets up the second accordion section
        setupAccordion(
            header = findViewById<LinearLayout>(R.id.header2),
            content = findViewById<LinearLayout>(R.id.content2),
            arrow = findViewById<ImageView>(R.id.arrow2)
        )
        // Sets up the third accordion section
        setupAccordion(
            header = findViewById<LinearLayout>(R.id.header3),
            content = findViewById<LinearLayout>(R.id.content3),
            arrow = findViewById<ImageView>(R.id.arrow3)
        )

        bottomNavigationView.setOnItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.navi_dashboard -> {
                    startActivity(Intent(this, Dashboard::class.java))
                    true
                }
                R.id.Educational -> true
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
    }

    private fun setupAccordion(header: LinearLayout, content: LinearLayout, arrow: ImageView) { // Tracks whether this section is currently open or closed
        var isOpen = false


        header.setOnClickListener { // Flip the open or closed state
            isOpen = !isOpen

            // Show the content if open, hide it if closed
            content.visibility = if (isOpen) View.VISIBLE else View.GONE

            arrow.animate()
                .rotation(if (isOpen) 0f else 180f) // Target rotation in degrees
                // - When open (isOpen = true), rotate to 0° (pointing down)
                // - When closed (isOpen = false), rotate to 180° (pointing up)

                .setDuration(300) // Animation takes 0.3 sec
                .start()
        }
    }
}