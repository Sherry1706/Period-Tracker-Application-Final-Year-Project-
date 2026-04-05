package com.example.periodtrackingapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class Login : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var loginButton: Button
    private lateinit var reg: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.login)

        auth = FirebaseAuth.getInstance()

        emailEditText = findViewById(R.id.etEmail)
        passwordEditText = findViewById(R.id.etPassword)
        loginButton = findViewById(R.id.btnLogin)
        reg = findViewById(R.id.btnReg)

        loginButton.setOnClickListener {
            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()

            if (email.isEmpty()) {
                // If email field is empty, show error
                emailEditText.error = "Please enter email"
                emailEditText.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                // If password field is empty, show error
                passwordEditText.error = "Please enter password"
                passwordEditText.requestFocus()
                return@setOnClickListener
            }

            // Sign in with Firebase using the provided email and password
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {

                        // ✅ FIXED: Save the logged-in user's unique Firebase UID
                        // to UserSession immediately after a successful login.
                        // UserPrefsManager reads this UID to build a unique
                        // SharedPreferences file name for this user
                        // (e.g. "PeriodTracking_abc123xyz").
                        // Without this, UserPrefsManager always falls back to
                        // "PeriodTracking_guest" — meaning ALL users share the
                        // same period data file, so everyone sees the same
                        // period dates, predictions, and cycle length.
                        val userId = auth.currentUser?.uid ?: ""
                        getSharedPreferences("UserSession", MODE_PRIVATE)
                            .edit()
                            .putString("loggedInUser", userId)
                            .apply()

                        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, Dashboard::class.java)
                        intent.putExtra("USER_EMAIL", email)
                        startActivity(intent)
                        finish()

                    } else {
                        // If login fails (wrong email/password), show the error message
                        Toast.makeText(
                            this,
                            "Login failed: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        reg.setOnClickListener {
            // If the user wants to register instead, go to SignUp screen
            startActivity(Intent(this, SignUp::class.java))
        }
    }
}