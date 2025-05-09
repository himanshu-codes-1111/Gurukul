package com.example.gurukul;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class StudentsFragment extends Fragment implements StudentAdapter.OnStudentActionListener {

    private static final String TAG = "StudentsFragment";
    private RecyclerView recyclerView;
    private StudentAdapter adapter;
    private List<StudentModel> studentList;
    private FirebaseFirestore db;
    private String courseId;

    public static StudentsFragment newInstance(String courseId) {
        StudentsFragment fragment = new StudentsFragment();
        Bundle args = new Bundle();
        args.putString("courseId", courseId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            courseId = getArguments().getString("courseId");
        }
        db = FirebaseFirestore.getInstance();
        studentList = new ArrayList<>();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_students, container, false);
        recyclerView = view.findViewById(R.id.recyclerViewStudents);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new StudentAdapter(getContext(), studentList, this, courseId);
        recyclerView.setAdapter(adapter);
        loadEnrolledStudents();
        return view;
    }

    private void loadEnrolledStudents() {
        db.collection("students")
                .whereArrayContains("enrolledCourses", courseId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    studentList.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        StudentModel student = new StudentModel(
                                document.getId(),
                                document.getString("name"),
                                document.getString("email")
                        );
                        studentList.add(student);
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error loading students: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onStudentUnenrolled(int position) {
        // The adapter has already removed the student from the list
        // We can add any additional cleanup here if needed
    }

    @Override
    public void onDeleteStudent(int position) {
        StudentModel student = studentList.get(position);
        Log.d(TAG, "Delete student requested: " + student.getName());
        // Add your deletion logic here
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
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called");
        // Refresh the data when the fragment resumes
        if (courseId != null && !courseId.isEmpty()) {
            Log.d(TAG, "Refreshing data for course: " + courseId);
            loadEnrolledStudents();
        }
    }
} 