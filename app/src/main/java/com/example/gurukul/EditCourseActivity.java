package com.example.gurukul;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EditCourseActivity extends AppCompatActivity {

    private static final String TAG = "EditCourseActivity";
    private static final int PICK_IMAGE_REQUEST = 1;

    private TextInputEditText etCourseName, etDescription, etDuration, etPrice;
    private ImageView ivCourseImage;
    private MaterialButton btnChangeImage, btnSave;
    private String courseId;
    private Uri imageUri;
    private String currentImageUrl;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_course);

        // Initialize views
        etCourseName = findViewById(R.id.etCourseName);
        etDescription = findViewById(R.id.etDescription);
        etDuration = findViewById(R.id.etDuration);
        etPrice = findViewById(R.id.etPrice);
        ivCourseImage = findViewById(R.id.ivCourseImage);
        btnChangeImage = findViewById(R.id.btnChangeImage);
        btnSave = findViewById(R.id.btnSave);

        // Get course ID from intent
        courseId = getIntent().getStringExtra("courseId");
        if (courseId == null) {
            Toast.makeText(this, "Course ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize progress dialog
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Loading...");
        progressDialog.setCancelable(false);

        // Load current course data
        loadCourseData();

        // Set up click listeners
        btnChangeImage.setOnClickListener(v -> openImagePicker());
        btnSave.setOnClickListener(v -> saveCourseChanges());
    }

    private void loadCourseData() {
        progressDialog.show();
        
        FirebaseFirestore.getInstance()
                .collection("courses")
                .document(courseId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String courseName = documentSnapshot.getString("courseName");
                        String description = documentSnapshot.getString("description");
                        String duration = documentSnapshot.getString("duration");
                        String price = documentSnapshot.getString("price");
                        currentImageUrl = documentSnapshot.getString("imageUrl");

                        etCourseName.setText(courseName);
                        etDescription.setText(description);
                        etDuration.setText(duration);
                        etPrice.setText(price);

                        if (currentImageUrl != null && !currentImageUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(currentImageUrl)
                                    .placeholder(R.drawable.placeholder_image)
                                    .error(R.drawable.placeholder_image)
                                    .into(ivCourseImage);
                        }
                    } else {
                        Toast.makeText(this, "Course not found", Toast.LENGTH_SHORT).show();
                    }
                    progressDialog.dismiss();
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Failed to load course data", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error loading course data: ", e);
                });
    }

    private void openImagePicker() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageUri = data.getData();
            ivCourseImage.setImageURI(imageUri);
        }
    }

    private void saveCourseChanges() {
        String courseName = etCourseName.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String duration = etDuration.getText().toString().trim();
        String price = etPrice.getText().toString().trim();

        if (courseName.isEmpty() || description.isEmpty() || duration.isEmpty() || price.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        progressDialog.setMessage("Saving changes...");
        progressDialog.show();

        if (imageUri != null) {
            // Upload new image first
            uploadImageAndSaveData(courseName, description, duration, price);
        } else {
            // Save data with existing image URL
            saveCourseData(courseName, description, duration, price, currentImageUrl);
        }
    }

    private void uploadImageAndSaveData(String courseName, String description, String duration, String price) {
        StorageReference storageRef = FirebaseStorage.getInstance().getReference();
        String imageName = UUID.randomUUID().toString();
        StorageReference imageRef = storageRef.child("course_images/" + imageName);

        imageRef.putFile(imageUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    return imageRef.getDownloadUrl();
                })
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Uri downloadUri = task.getResult();
                        saveCourseData(courseName, description, duration, price, downloadUri.toString());
                    } else {
                        progressDialog.dismiss();
                        Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Error uploading image: ", task.getException());
                    }
                });
    }

    private void saveCourseData(String courseName, String description, String duration, String price, String imageUrl) {
        Map<String, Object> courseData = new HashMap<>();
        courseData.put("courseName", courseName);
        courseData.put("description", description);
        courseData.put("duration", duration);
        courseData.put("price", price);
        courseData.put("imageUrl", imageUrl);

        FirebaseFirestore.getInstance()
                .collection("courses")
                .document(courseId)
                .update(courseData)
                .addOnSuccessListener(aVoid -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Course updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Failed to update course", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error updating course: ", e);
                });
    }
} 