package com.example.periodtrackingapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class Profile_Save : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.profile_save)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val emailText = findViewById<TextView>(R.id.txtmail)
        val saveButton = findViewById<Button>(R.id.btnSave)
        val nameEdit = findViewById<EditText>(R.id.Name)

        val user = auth.currentUser

        if (user != null) {  // Display their email in the read-only email field
            emailText.text = user.email

            // Load existing name
            loadUserProfile(user.uid, nameEdit)
        } else {
            // If no user is logged in, show a placeholder message
            emailText.text = "No user logged in"
        }

        saveButton.setOnClickListener {
            val enteredName = nameEdit.text.toString().trim() // Read the name the user typed, trimming whitespace

            if (user == null) { // If somehow no user is logged in at this point, alert them
                Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (enteredName.isEmpty()) { // If the name field is empty, show an error
                nameEdit.error = "Name cannot be empty"
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()

            } else { // If valid, save the name to Firestore
                saveUserProfile(user.uid, enteredName)
            }
        }
    }

    private fun saveUserProfile(userId: String, name: String) {   // Saves the user's name to their Firestore document
        val userProfile = hashMapOf(
            "name" to name, // The user's display name
            "updatedAt" to System.currentTimeMillis() // Timestamp of when it was last updated
        )

        firestore.collection("users") // Write the data to Firestore under "users/{userId}"

            .document(userId) // The document ID is the user's Firebase UID

            .set(userProfile) // .set() replaces the entire document with this data

            .addOnSuccessListener {
                Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show()
                finish() // Go back to Profile screen
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadUserProfile(userId: String, nameEdit: EditText) { // Loads the user's existing name from Firestore and pre-fills the EditText
        firestore.collection("users") // Fetches the user's Firestore document
            .document(userId)
            .get()
            .addOnSuccessListener { document -> // Runs when data is received
                if (document != null && document.exists()) {
                    val name = document.getString("name") // Read the "name" field from the document
                    nameEdit.setText(name) // Pre-fill the EditText with the saved name so the user can edit it
                }
            }
            .addOnFailureListener {
                // Silent fail - user will just see empty field
            }
    }
}