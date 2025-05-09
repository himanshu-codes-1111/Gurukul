package com.example.gurukul;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class StudentFragment extends Fragment implements StudentAdapter.OnStudentActionListener {

    private static final String TAG = "StudentFragment";
    private RecyclerView recyclerStudents;
    private StudentAdapter adapter;
    private List<StudentModel> studentList;
    private String courseId;

    public StudentFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_student, container, false);

        // Get courseId from arguments
        if (getArguments() != null) {
            courseId = getArguments().getString("courseId");
            Log.d(TAG, "CourseId from arguments: " + courseId);
        }

        recyclerStudents = view.findViewById(R.id.recyclerStudents);
        recyclerStudents.setLayoutManager(new LinearLayoutManager(getContext()));

        studentList = new ArrayList<>();
        adapter = new StudentAdapter(getContext(), studentList, this);
        recyclerStudents.setAdapter(adapter);

        if (courseId != null && !courseId.isEmpty()) {
            fetchEnrolledStudents();
        } else {
            Log.e(TAG, "CourseId is null or empty");
            Toast.makeText(getContext(), "Course ID not available", Toast.LENGTH_SHORT).show();
        }

        return view;
    }

    private void fetchEnrolledStudents() {
        Log.d(TAG, "Fetching enrolled students for course: " + courseId);
        
        FirebaseFirestore.getInstance()
                .collection("enrollments")
                .whereEqualTo("courseId", courseId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Successfully fetched enrollments. Count: " + queryDocumentSnapshots.size());
                    
                    if (queryDocumentSnapshots.isEmpty()) {
                        Log.d(TAG, "No enrollments found for this course");
                        Toast.makeText(getContext(), "No students enrolled in this course", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Clear existing data
                    studentList.clear();
                    adapter.notifyDataSetChanged();

                    // Fetch each student's details
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String userId = document.getString("userId");
                        if (userId != null && !userId.isEmpty()) {
                            Log.d(TAG, "Found enrollment for userId: " + userId);
                            fetchStudentDetails(userId);
                        } else {
                            Log.e(TAG, "Found enrollment with null or empty userId");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching enrollments: ", e);
                    Toast.makeText(getContext(), "Error fetching enrolled students", Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchStudentDetails(String userId) {
        Log.d(TAG, "Fetching details for userId: " + userId);
        
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        String email = documentSnapshot.getString("email");
                        
                        if (name != null && email != null) {
                            Log.d(TAG, "Found student: " + name + " (" + email + ")");
                            
                            // Check if student already exists in the list
                            boolean studentExists = false;
                            for (StudentModel existingStudent : studentList) {
                                if (existingStudent.getUserId().equals(userId)) {
                                    studentExists = true;
                                    break;
                                }
                            }
                            
                            if (!studentExists) {
                                StudentModel student = new StudentModel(name, email, userId);
                                studentList.add(student);
                                adapter.notifyDataSetChanged();
                                Log.d(TAG, "Added student to list. Total students: " + studentList.size());
                            }
                        } else {
                            Log.e(TAG, "Name or email is null for userId: " + userId);
                        }
                    } else {
                        Log.e(TAG, "No user document found for userId: " + userId);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching student details for userId " + userId + ": ", e);
                });
    }

    @Override
    public void onDeleteStudent(int position) {
        StudentModel student = studentList.get(position);
        Log.d(TAG, "Delete student requested: " + student.getName());
        // Add your deletion logic here
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called");
        // Refresh the data when the fragment resumes
        if (courseId != null && !courseId.isEmpty()) {
            Log.d(TAG, "Refreshing data for course: " + courseId);
            fetchEnrolledStudents();
        }
    }
}