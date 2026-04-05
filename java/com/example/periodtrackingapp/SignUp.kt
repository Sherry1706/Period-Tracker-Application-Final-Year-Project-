package com.example.periodtrackingapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SignUp : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.signup)

        auth = FirebaseAuth.getInstance()

        val etEmail     = findViewById<EditText>(R.id.etEmail)
        val etPassword  = findViewById<EditText>(R.id.etPassword)
        val etConfirm   = findViewById<EditText>(R.id.etConfirm)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val btnBack     = findViewById<Button>(R.id.btnBack)

        btnRegister.setOnClickListener {
            val email    = etEmail.text.toString().trim()    // Trim whitespace to avoid email mistakes
            val password = etPassword.text.toString()        // No trim — passwords can intentionally have spaces
            val confirm  = etConfirm.text.toString()

            // Validation checks before attempting registration
            if (email.isEmpty()) {
                etEmail.error = "Email is required"
                etEmail.requestFocus()
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                etPassword.error = "Password is required"
                etPassword.requestFocus()
                return@setOnClickListener
            }
            if (password.length < 6) {
                // Firebase requires a minimum of 6 characters for passwords
                etPassword.error = "Password must be at least 6 characters"
                etPassword.requestFocus()
                return@setOnClickListener
            }
            if (confirm.isEmpty()) {
                etConfirm.error = "Please confirm your password"
                etConfirm.requestFocus()
                return@setOnClickListener
            }
            if (password != confirm) {
                // Both password fields must match before allowing registration
                etPassword.error = "Passwords do not match"
                etConfirm.error  = "Passwords do not match"
                etConfirm.requestFocus()
                return@setOnClickListener
            }

            // Register a new account with Firebase Authentication
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {

                        // ✅ FIX 1: Save the new user's unique Firebase UID to UserSession
                        // immediately after successful registration.
                        // UserPrefsManager uses this UID to create a unique
                        // SharedPreferences file for this user
                        // (e.g. "PeriodTracking_abc123xyz").
                        // Without this, new users also fall back to
                        // "PeriodTracking_guest" and see whatever data
                        // was previously stored there by other users.
                        val userId = auth.currentUser?.uid ?: ""
                        getSharedPreferences("UserSession", MODE_PRIVATE)
                            .edit()
                            .putString("loggedInUser", userId)
                            .apply()

                        // ✅ FIX 2: Removed clearAllPeriodData() call.
                        // That function was clearing the old hardcoded
                        // "PeriodTracking" shared file which is no longer
                        // used by anyone after all the other fixes.
                        // A new user's own file (e.g. "PeriodTracking_abc123xyz")
                        // is brand new and already empty by default —
                        // no manual clearing is needed.

                        Toast.makeText(this, "Account created!", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, BeginPeriod::class.java))
                        finish()

                    } else {
                        // If registration fails, show the Firebase error message
                        Toast.makeText(
                            this,
                            "Error: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        btnBack.setOnClickListener {
            // If the user doesn't want to sign up, go back to main screen
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    // ✅ REMOVED: clearAllPeriodData() has been deleted entirely.
    // It was clearing "PeriodTracking" — a shared file that no longer
    // holds any user data after all the fixes were applied.
    // New users automatically get a fresh empty file based on their UID,
    // so there is nothing to clear.
}