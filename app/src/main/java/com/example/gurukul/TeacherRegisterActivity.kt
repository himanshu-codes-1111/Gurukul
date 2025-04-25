package com.example.gurukul

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class TeacherRegisterActivity : AppCompatActivity() {

    private val TAG = "TeacherRegister"

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etQualification: EditText
    private lateinit var etExperience: EditText
    private lateinit var etExpertise: EditText
    private lateinit var etPassword: EditText
    private lateinit var spinnerGender: Spinner
    private lateinit var btnRegister: Button
    private lateinit var tvLogin: TextView

    private lateinit var mAuth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_register)

        mAuth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Init Views
        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etQualification = findViewById(R.id.etQualification)
        etExperience = findViewById(R.id.etExperience)
        etExpertise = findViewById(R.id.etExpertise)
        etPassword = findViewById(R.id.etPassword)
        spinnerGender = findViewById(R.id.spinnerGender)
        btnRegister = findViewById(R.id.btnRegister)
        tvLogin = findViewById(R.id.tvLogin)

        tvLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        // Spinner Setup
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.gender_array, android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerGender.adapter = adapter

        btnRegister.setOnClickListener { registerTeacher() }
    }

    private fun registerTeacher() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val qualification = etQualification.text.toString().trim()
        val experience = etExperience.text.toString().trim()
        val expertise = etExpertise.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val gender = spinnerGender.selectedItem.toString()

        if (name.isEmpty() || email.isEmpty() || qualification.isEmpty() || experience.isEmpty()
            || expertise.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid ?: return@addOnSuccessListener
                val teacherId = UUID.randomUUID().toString() // Unique ID

                val teacher = hashMapOf(
                    "uid" to uid,
                    "teacherId" to teacherId,
                    "name" to name,
                    "email" to email,
                    "qualification" to qualification,
                    "experience" to experience,
                    "expertise" to expertise,
                    "gender" to gender,
                    "role" to "Teacher"
                )

                db.collection("teachers").document(uid)
                    .set(teacher)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Teacher Registered!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, LoginActivity::class.java)
                        startActivity(intent)
                        Log.d(TAG, "Teacher data saved to Firestore.")
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to save teacher info", Toast.LENGTH_SHORT).show()
                        Log.e(TAG, "Firestore write failed", e)
                    }

            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Registration failed: ${e.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Firebase Auth failed: ", e)
            }
    }
}
