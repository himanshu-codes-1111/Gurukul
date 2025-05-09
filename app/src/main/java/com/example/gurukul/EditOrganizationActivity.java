package com.example.gurukul;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EditOrganizationActivity extends AppCompatActivity {

    private static final String TAG = "EditOrganizationActivity";
    private static final int PICK_IMAGE_REQUEST = 1;

    private TextInputEditText etTitle, etDescription;
    private ImageView ivOrganizationImage;
    private MaterialButton btnChangeImage, btnSave;
    private RecyclerView recyclerTeachers;
    private TeacherAdapter teacherAdapter;
    private List<TeacherModel> teacherList;

    private String organizationId;
    private Uri imageUri;
    private String currentImageUrl;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_organization);

        // Initialize views
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        ivOrganizationImage = findViewById(R.id.ivOrganizationImage);
        btnChangeImage = findViewById(R.id.btnChangeImage);
        btnSave = findViewById(R.id.btnSave);
        recyclerTeachers = findViewById(R.id.recyclerTeachers);

        // Get organization ID from intent
        organizationId = getIntent().getStringExtra("organizationId");
        if (organizationId == null) {
            Toast.makeText(this, "Organization ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize progress dialog
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Loading...");
        progressDialog.setCancelable(false);

        // Set up RecyclerView
        teacherList = new ArrayList<>();
        teacherAdapter = new TeacherAdapter(this, teacherList);
        recyclerTeachers.setLayoutManager(new LinearLayoutManager(this));
        recyclerTeachers.setAdapter(teacherAdapter);

        // Load current organization data
        loadOrganizationData();

        // Set up click listeners
        btnChangeImage.setOnClickListener(v -> openImagePicker());
        btnSave.setOnClickListener(v -> saveOrganizationChanges());
    }

    private void loadOrganizationData() {
        progressDialog.show();
        
        FirebaseFirestore.getInstance()
                .collection("organizations")
                .document(organizationId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String title = documentSnapshot.getString("title");
                        String description = documentSnapshot.getString("description");
                        currentImageUrl = documentSnapshot.getString("imageUrl");
                        List<String> teacherIds = (List<String>) documentSnapshot.get("teachers");

                        etTitle.setText(title);
                        etDescription.setText(description);

                        if (currentImageUrl != null && !currentImageUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(currentImageUrl)
                                    .placeholder(R.drawable.placeholder_image)
                                    .error(R.drawable.placeholder_image)
                                    .into(ivOrganizationImage);
                        }

                        // Load teachers' data
                        if (teacherIds != null && !teacherIds.isEmpty()) {
                            loadTeachersData(teacherIds);
                        }
                    } else {
                        Toast.makeText(this, "Organization not found", Toast.LENGTH_SHORT).show();
                    }
                    progressDialog.dismiss();
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Failed to load organization data", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error loading organization data: ", e);
                });
    }

    private void loadTeachersData(List<String> teacherIds) {
        teacherList.clear();
        for (String teacherId : teacherIds) {
            FirebaseFirestore.getInstance()
                    .collection("teachers")
                    .document(teacherId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String name = documentSnapshot.getString("name");
                            String email = documentSnapshot.getString("email");
                            String profileImageUrl = documentSnapshot.getString("profileImageUrl");

                            TeacherModel teacher = new TeacherModel(name, email, teacherId);
                            teacher.setProfileImageUrl(profileImageUrl);
                            teacherList.add(teacher);
                            teacherAdapter.notifyDataSetChanged();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error loading teacher data: ", e);
                    });
        }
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
            ivOrganizationImage.setImageURI(imageUri);
        }
    }

    private void saveOrganizationChanges() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (title.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        progressDialog.setMessage("Saving changes...");
        progressDialog.show();

        if (imageUri != null) {
            // Upload new image first
            uploadImageAndSaveData(title, description);
        } else {
            // Save data with existing image URL
            saveOrganizationData(title, description, currentImageUrl);
        }
    }

    private void uploadImageAndSaveData(String title, String description) {
        StorageReference storageRef = FirebaseStorage.getInstance().getReference();
        String imageName = UUID.randomUUID().toString();
        StorageReference imageRef = storageRef.child("organization_images/" + imageName);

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
                        saveOrganizationData(title, description, downloadUri.toString());
                    } else {
                        progressDialog.dismiss();
                        Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Error uploading image: ", task.getException());
                    }
                });
    }

    private void saveOrganizationData(String title, String description, String imageUrl) {
        Map<String, Object> organizationData = new HashMap<>();
        organizationData.put("title", title);
        organizationData.put("description", description);
        organizationData.put("imageUrl", imageUrl);

        FirebaseFirestore.getInstance()
                .collection("organizations")
                .document(organizationId)
                .update(organizationData)
                .addOnSuccessListener(aVoid -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Organization updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Failed to update organization", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error updating organization: ", e);
                });
    }
} 