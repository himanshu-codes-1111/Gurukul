package com.example.gurukul

import android.app.ProgressDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class AddCourseActivity : AppCompatActivity() {

    private lateinit var etCourseName: TextInputEditText
    private lateinit var etPrice: TextInputEditText
    private lateinit var etDuration: TextInputEditText
    private lateinit var etDescription: TextInputEditText
    private lateinit var etTeacherEmail: TextInputEditText
    private lateinit var tvUploadImage: TextView
    private lateinit var ivCourseImage: ImageView
    private lateinit var btnAddCourse: MaterialButton

    private var selectedImageUri: Uri? = null
    private lateinit var progressDialog: ProgressDialog

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            selectedImageUri = result.data?.data
            Glide.with(this).load(selectedImageUri).into(ivCourseImage)
            ivCourseImage.visibility = View.VISIBLE
            tvUploadImage.text = "Re-upload Course Image"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_course)

        etCourseName = findViewById(R.id.etCourseName)
        etPrice = findViewById(R.id.etPrice)
        etDuration = findViewById(R.id.etDuration)
        etDescription = findViewById(R.id.etDescription)
        etTeacherEmail = findViewById(R.id.etTeacherEmail)
        tvUploadImage = findViewById(R.id.tvUploadImage)
        ivCourseImage = findViewById(R.id.ivCourseImage)
        btnAddCourse = findViewById(R.id.btnAddCourse)

        progressDialog = ProgressDialog(this).apply {
            setCancelable(false)
        }

        tvUploadImage.setOnClickListener { openImagePicker() }
        btnAddCourse.setOnClickListener { uploadCourse() }
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        imagePickerLauncher.launch(intent)
    }

    private fun uploadCourse() {
        val courseName = etCourseName.text.toString().trim()
        val price = etPrice.text.toString().trim()
        val duration = etDuration.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val teacherEmail = etTeacherEmail.text.toString().trim()

        if (courseName.isEmpty() || price.isEmpty() || duration.isEmpty() ||
            description.isEmpty() || teacherEmail.isEmpty() || selectedImageUri == null
        ) {
            Toast.makeText(this, "Please fill all fields and upload image", Toast.LENGTH_SHORT).show()
            return
        }

        progressDialog.setMessage("Uploading...")
        progressDialog.show()

        val imagePath = "course_images/${UUID.randomUUID()}.jpg"
        val imageRef = storage.reference.child(imagePath)

        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener {
                imageRef.downloadUrl.addOnSuccessListener { imageUrl ->
                    findTeacherUid(teacherEmail) { teacherUid ->
                        if (teacherUid == null) {
                            progressDialog.dismiss()
                            Toast.makeText(this, "Teacher not found", Toast.LENGTH_SHORT).show()
                            return@findTeacherUid
                        }

                        findOrganizationId(teacherUid) { orgId ->
                            if (orgId == null) {
                                progressDialog.dismiss()
                                Toast.makeText(this, "Organization not found for this teacher", Toast.LENGTH_SHORT).show()
                                return@findOrganizationId
                            }

                            val courseData = hashMapOf(
                                "courseName" to courseName,
                                "price" to price,
                                "duration" to duration,
                                "description" to description,
                                "teacherId" to teacherUid,
                                "organizationId" to orgId,
                                "ownerId" to auth.uid,
                                "imageUrl" to imageUrl.toString()
                            )

                            db.collection("courses").add(courseData)
                                .addOnSuccessListener {
                                    progressDialog.dismiss()
                                    Toast.makeText(this, "Course added successfully", Toast.LENGTH_SHORT).show()
                                    finish()
                                }
                                .addOnFailureListener { e ->
                                    progressDialog.dismiss()
                                    Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Image upload failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun findTeacherUid(email: String, callback: (String?) -> Unit) {
        db.collection("teachers")
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val uid = snapshot.documents[0].id
                    callback(uid)
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error fetching teacher: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun findOrganizationId(teacherUid: String, callback: (String?) -> Unit) {
        db.collection("organizations")
            .whereArrayContains("teachers", teacherUid)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val orgId = snapshot.documents[0].id
                    callback(orgId)
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error fetching organization: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
