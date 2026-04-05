package com.example.periodtrackingapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class Profile : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore // Firestore database instance — used to read/write user profile data

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.profile)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val emailText   = findViewById<TextView>(R.id.Email)
        val nameText    = findViewById<TextView>(R.id.etName)
        val editButton  = findViewById<Button>(R.id.btnEdit)
        val back        = findViewById<ImageButton>(R.id.btnBack)
        val logoutButton = findViewById<Button>(R.id.btnlogout)

        val user = auth.currentUser

        if (user != null) {
            emailText.text = user.email // Display their Firebase email address
            loadUserProfile(user.uid, nameText) // Load their name from Firestore
        } else {
            emailText.text = "No user logged in"
            nameText.text  = "Not logged in"
        }

        // Navigate to the Edit Profile screen
        editButton.setOnClickListener {
            startActivity(Intent(this, Profile_Save::class.java))
        }

        logoutButton.setOnClickListener {

            // ✅ FIXED: Clear the saved UID from UserSession before signing out.
            // Without this, UserPrefsManager would still return the previous
            // user's UID after logout — so if a new user logs in on the same
            // device, they might briefly read the wrong person's period data
            // before their own UID is saved by Login.kt.
            // Clearing UserSession here ensures a clean slate between users.
            getSharedPreferences("UserSession", MODE_PRIVATE)
                .edit()
                .remove("loggedInUser")
                .apply()

            auth.signOut() // Sign the user out of Firebase Authentication
            startActivity(Intent(this, Login::class.java))
            finish()
        }

        back.setOnClickListener {
            startActivity(Intent(this, Dashboard::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload the profile name when returning from the Edit Profile screen
        val user = auth.currentUser
        if (user != null) {
            val nameText = findViewById<TextView>(R.id.etName)
            loadUserProfile(user.uid, nameText)
        }
    }

    // Fetches the user's name from Firestore and displays it in the given TextView
    private fun loadUserProfile(userId: String, nameTextView: TextView) {
        firestore.collection("users")
            .document(userId) // Each user has their own Firestore document keyed by their UID
            .get()            // Fetch the document from Firestore
            .addOnSuccessListener { document ->

                if (document != null && document.exists()) {
                    val name = document.getString("name") // Read the "name" field
                    nameTextView.text = name ?: "Not set" // Show name, or "Not set" if null
                } else {
                    // Document doesn't exist yet — user hasn't set a name
                    nameTextView.text = "Not set"
                }
            }
            .addOnFailureListener {
                // Fetch failed — likely no internet connection
                nameTextView.text = "Error loading name"
            }
    }
}