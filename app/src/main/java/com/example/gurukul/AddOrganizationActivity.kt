package com.example.gurukul

import android.app.ProgressDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class AddOrganizationActivity : AppCompatActivity() {

    private lateinit var orgNameInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var teacherEmail1Input: TextInputEditText
    private lateinit var teacherEmail2Input: TextInputEditText
    private lateinit var orgImageView: ImageView
    private lateinit var imageUploadBtn: TextView
    private lateinit var addOrgBtn: Button

    private var selectedImageUri: Uri? = null
    private lateinit var progressDialog: ProgressDialog

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            selectedImageUri = result.data!!.data
            orgImageView.setImageURI(selectedImageUri)
            orgImageView.visibility = View.VISIBLE
            imageUploadBtn.text = "Re-upload Image"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_organization)

        orgNameInput = findViewById(R.id.orgNameInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        teacherEmail1Input = findViewById(R.id.teacherEmail1Input)
        teacherEmail2Input = findViewById(R.id.teacherEmail2Input)
        orgImageView = findViewById(R.id.orgImageView)
        imageUploadBtn = findViewById(R.id.imageUploadBtn)
        addOrgBtn = findViewById(R.id.addOrgBtn)

        progressDialog = ProgressDialog(this).apply { setCancelable(false) }

        imageUploadBtn.setOnClickListener { openImagePicker() }
        addOrgBtn.setOnClickListener { uploadOrganization() }
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        imagePickerLauncher.launch(intent)
    }

    private fun uploadOrganization() {
        val name = orgNameInput.text.toString().trim()
        val desc = descriptionInput.text.toString().trim()
        val email1 = teacherEmail1Input.text.toString().trim()
        val email2 = teacherEmail2Input.text.toString().trim()

        if (name.isEmpty() || desc.isEmpty() || email1.isEmpty() || selectedImageUri == null) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        progressDialog.setMessage("Uploading...")
        progressDialog.show()

        val imagePath = "organization_images/${UUID.randomUUID()}.jpg"
        val imageRef = storage.reference.child(imagePath)

        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener {
                imageRef.downloadUrl.addOnSuccessListener { imageUri ->
                    val emailList = mutableListOf(email1)
                    if (email2.isNotEmpty()) emailList.add(email2)

                    fetchTeacherUids(emailList) { uids ->
                        val orgData = hashMapOf(
                            "title" to name,
                            "description" to desc,
                            "imageUrl" to imageUri.toString(),
                            "ownerId" to auth.uid,
                            "teachers" to uids
                        )

                        db.collection("organizations").add(orgData)
                            .addOnSuccessListener {
                                progressDialog.dismiss()
                                Toast.makeText(this, "Organization added successfully", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { e ->
                                progressDialog.dismiss()
                                Toast.makeText(this, "Failed to save organization: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Image upload failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun fetchTeacherUids(emails: List<String>, callback: (List<String>) -> Unit) {
        val uids = mutableListOf<String>()
        db.collection("teachers")
            .whereIn("email", emails)
            .get()
            .addOnSuccessListener { snapshot ->
                for (doc in snapshot.documents) {
                    uids.add(doc.id)
                }
                callback(uids)
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Failed to fetch teachers: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
