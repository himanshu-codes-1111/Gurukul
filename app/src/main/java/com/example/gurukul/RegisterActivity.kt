package com.example.gurukul

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class RegisterActivity : AppCompatActivity() {

    private val TAG = "RegisterActivity"

    private lateinit var etUsername: EditText
    private lateinit var etEmail: EditText
    private lateinit var etMobile: EditText
    private lateinit var etPassword: EditText
    private lateinit var etDOB: EditText
    private lateinit var spinnerGender: Spinner
    private lateinit var btnSignUp: Button
    private lateinit var tvLogin: TextView

    private lateinit var mAuth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Firebase init
        mAuth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Init views
        etUsername = findViewById(R.id.etUsername)
        etEmail = findViewById(R.id.etEmail)
        etMobile = findViewById(R.id.etMobile)
        etPassword = findViewById(R.id.etPassword)
        etDOB = findViewById(R.id.etDOB)
        spinnerGender = findViewById(R.id.spinnerGender)
        btnSignUp = findViewById(R.id.btnSignUp)
        tvLogin = findViewById(R.id.tvLogin)

        tvLogin.setOnClickListener {
            val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
            startActivity(intent)
        }

        // Gender spinner setup
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.gender_array,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerGender.adapter = adapter

        // Date Picker for DOB
        etDOB.setOnClickListener { showDatePicker() }

        btnSignUp.setOnClickListener { registerStudent() }
    }

    private fun registerStudent() {
        val name = etUsername.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val mobile = etMobile.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val gender = spinnerGender.selectedItem.toString()
        val dob = etDOB.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || mobile.isEmpty() || password.isEmpty() || dob.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            Log.w(TAG, "Validation failed: one or more fields are empty.")
            return
        }

        // Firebase Auth
        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                Log.d(TAG, "Firebase Auth Success. UID: $uid")

                // Create student map
                val student = hashMapOf(
                    "uid" to uid,
                    "name" to name,
                    "email" to email,
                    "mobile" to mobile,
                    "gender" to gender,
                    "dob" to dob,
                    "enrolledCourses" to ArrayList<String>(),
                    "completedCourses" to ArrayList<String>()
                )

                // Save to Firestore
                db.collection("students").document(uid ?: "")
                    .set(student)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Student Registered!", Toast.LENGTH_SHORT).show()
                        Log.d(TAG, "Student document created successfully in Firestore.")
                        val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
                        startActivity(intent)
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to save student info", Toast.LENGTH_SHORT).show()
                        Log.e(TAG, "Firestore document write failed: ", e)
                    }

            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Registration failed: $e", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Firebase Auth failed: ", e)
            }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val dialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val dob = "$dayOfMonth/${month + 1}/$year"
                etDOB.setText(dob)
                Log.d(TAG, "DOB selected: $dob")
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        dialog.show()
    }
}
