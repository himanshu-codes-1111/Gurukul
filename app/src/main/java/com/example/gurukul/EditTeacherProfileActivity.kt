package com.example.gurukul

import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditTeacherProfileActivity : AppCompatActivity() {

    private val TAG = "EditTeacherProfile"

    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etQualification: TextInputEditText
    private lateinit var etExperience: TextInputEditText
    private lateinit var etExpertise: TextInputEditText
    private lateinit var spinnerGender: Spinner
    private lateinit var btnEdit: Button

    private lateinit var db: FirebaseFirestore
    private lateinit var mAuth: FirebaseAuth
    private lateinit var uid: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_teacher_profile)

        mAuth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        uid = mAuth.currentUser?.uid ?: ""

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etQualification = findViewById(R.id.etQualification)
        etExperience = findViewById(R.id.etExperience)
        etExpertise = findViewById(R.id.etExpertise)
        spinnerGender = findViewById(R.id.spinnerGender)
        btnEdit = findViewById(R.id.btnEditProfile)

        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.gender_array,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerGender.adapter = adapter

        loadTeacherData()

        btnEdit.setOnClickListener {
            updateTeacherProfile()
        }
    }

    private fun loadTeacherData() {
        db.collection("teachers").document(uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    etName.setText(document.getString("name"))
                    etEmail.setText(document.getString("email"))
                    etQualification.setText(document.getString("qualification"))
                    etExperience.setText(document.getString("experience"))
                    etExpertise.setText(document.getString("expertise"))

                    val gender = document.getString("gender")
                    gender?.let {
                        val adapter = spinnerGender.adapter as ArrayAdapter<CharSequence>
                        val position = adapter.getPosition(gender)
                        spinnerGender.setSelection(position)
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error loading teacher data", e)
            }
    }

    private fun updateTeacherProfile() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val qualification = etQualification.text.toString().trim()
        val experience = etExperience.text.toString().trim()
        val expertise = etExpertise.text.toString().trim()
        val gender = spinnerGender.selectedItem.toString()

        if (name.isEmpty() || email.isEmpty() || qualification.isEmpty() ||
            experience.isEmpty() || expertise.isEmpty()
        ) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show()
            return
        }

        val updated = hashMapOf(
            "name" to name,
            "email" to email,
            "qualification" to qualification,
            "experience" to experience,
            "expertise" to expertise,
            "gender" to gender
        )

        db.collection("teachers").document(uid)
            .update(updated as Map<String, Any>)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                Log.d(TAG, "Teacher profile updated")
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Update failed", e)
            }
    }
}
