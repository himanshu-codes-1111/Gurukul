package com.example.gurukul

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var spinnerRole: Spinner
    private lateinit var btnSignIn: Button
    private lateinit var btnSignupStudent: Button
    private lateinit var btnSignupTeacher: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Initialize views
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        spinnerRole = findViewById(R.id.spinnerRole)
        btnSignIn = findViewById(R.id.btnSignIn)
        btnSignupStudent = findViewById(R.id.btnSignupStudent)
        btnSignupTeacher = findViewById(R.id.btnSignupTeacher)

        btnSignupStudent.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        btnSignupTeacher.setOnClickListener {
            val intent = Intent(this, TeacherRegisterActivity::class.java)
            startActivity(intent)
        }

        // Firebase setup
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Spinner values
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.roles_array, android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerRole.adapter = adapter

        btnSignIn.setOnClickListener {
            loginUser()
        }
    }

    private fun loginUser() {
        val email = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val selectedRole = spinnerRole.selectedItem.toString()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedRole == "Select Role") {
            Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show()
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user == null) {
                        Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show()
                        return@addOnCompleteListener
                    }

                    val uid = user.uid
                    val collectionName = if (selectedRole.equals("Student", ignoreCase = true)) "students" else "teachers"

                    db.collection(collectionName).document(uid).get()
                        .addOnSuccessListener { documentSnapshot ->
                            if (documentSnapshot.exists()) {
                                Toast.makeText(this, "Login successful as $selectedRole", Toast.LENGTH_SHORT).show()
                                val intent: Intent
                                if (selectedRole.equals("Student", ignoreCase = true)) {
                                    intent = Intent(this, StudentProfile::class.java)
                                    startActivity(intent)
                                    Toast.makeText(this, "Student", Toast.LENGTH_SHORT).show()
                                } else {
                                    intent = Intent(this, TeacherDashboard::class.java)
                                    startActivity(intent)
                                    Toast.makeText(this, "Teacher", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(this, "$selectedRole not found", Toast.LENGTH_LONG).show()
                                auth.signOut()
                            }
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Error fetching user data: ${e.message}", Toast.LENGTH_LONG).show()
                        }

                } else {
                    Toast.makeText(this, "Authentication failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }
}
