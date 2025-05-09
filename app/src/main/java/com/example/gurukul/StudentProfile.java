package com.example.gurukul;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class StudentProfile extends AppCompatActivity {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private StudentTabAdapter tabAdapter;
    private ImageView imgStudentProfile;
    private TextView tvStudentName, tvStudentEmail, tvStudentGender, tvStudentDob, tvStudentMobile, tvStudentCourses;

    // Add this to store fetched courses to pass to fragments
    private List<EnrolledCourse> enrolledCoursesList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_profile);

        // Link views
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
        imgStudentProfile = findViewById(R.id.imgStudentProfile);
        tvStudentName = findViewById(R.id.tvStudentName);
        tvStudentEmail = findViewById(R.id.tvStudentEmail);
        tvStudentGender = findViewById(R.id.tvStudentGender);
        tvStudentDob = findViewById(R.id.tvStudentDob);
        tvStudentMobile = findViewById(R.id.tvStudentMobile);
        tvStudentCourses = findViewById(R.id.tvStudentCourses);

        // Fetch student data first
        fetchStudentData();

        // We'll set up the tabs after data is loaded
    }

    private void setupTabs() {
        // Initialize the adapter for the tabs and pass the course data
        tabAdapter = new StudentTabAdapter(this, enrolledCoursesList);
        viewPager.setAdapter(tabAdapter);

        // Set up TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("Enrolled");
                    break;
                case 1:
                    tab.setText("Completed");
                    break;
                case 2:
                    tab.setText("Alerts");
                    break;
            }
        }).attach();
    }

    private void fetchStudentData() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String uid = currentUser.getUid();

            // Fetch student data from Firestore
            FirebaseFirestore.getInstance()
                    .collection("students")
                    .document(uid)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String name = documentSnapshot.getString("name");
                            String email = documentSnapshot.getString("email");
                            String gender = documentSnapshot.getString("gender");
                            String dob = documentSnapshot.getString("dob");
                            String mobile = documentSnapshot.getString("mobile");
                            String profileImageUrl = documentSnapshot.getString("profileImageUrl");

                            tvStudentName.setText(name != null ? name : "N/A");
                            tvStudentEmail.setText(email != null ? email : "N/A");
                            tvStudentGender.setText("Gender: " + (gender != null ? gender : "N/A"));
                            tvStudentDob.setText("DOB: " + (dob != null ? dob : "N/A"));
                            tvStudentMobile.setText("Mobile: " + (mobile != null ? mobile : "N/A"));

                            if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                                Glide.with(this).load(profileImageUrl).into(imgStudentProfile);
                            }

                            // Fetch enrolled courses data
                            fetchEnrolledCourses(uid);
                        } else {
                            Toast.makeText(this, "Student data not found", Toast.LENGTH_SHORT).show();
                            // Still set up tabs with empty data
                            setupTabs();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to load student data", Toast.LENGTH_SHORT).show();
                        // Still set up tabs with empty data
                        setupTabs();
                    });
        } else {
            // No user logged in
            Toast.makeText(this, "No user logged in", Toast.LENGTH_SHORT).show();
            setupTabs();
        }
    }

    private void fetchEnrolledCourses(String studentId) {
        FirebaseFirestore.getInstance()
                .collection("students")
                .document(studentId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        List<String> enrolledCoursesIds = (List<String>) documentSnapshot.get("enrolledCourses");
                        if (enrolledCoursesIds != null && !enrolledCoursesIds.isEmpty()) {
                            // Clear the list first
                            enrolledCoursesList.clear();

                            // Track completion to know when all courses are fetched
                            final int[] completedFetches = {0};
                            final int totalCourses = enrolledCoursesIds.size();

                            for (String courseId : enrolledCoursesIds) {
                                fetchCourseData(courseId, course -> {
                                    if (course != null) {
                                        enrolledCoursesList.add(course);
                                    }

                                    completedFetches[0]++;
                                    if (completedFetches[0] >= totalCourses) {
                                        // All courses fetched, now set up the tabs
                                        setupTabs();
                                    }
                                });
                            }
                        } else {
                            // No enrolled courses
                            setupTabs();
                        }
                    } else {
                        setupTabs();
                    }
                })
                .addOnFailureListener(e -> {
                    setupTabs();
                });
    }

    // Modified to use a callback to handle asynchronous operations
    private void fetchCourseData(String courseId, OnCourseDataFetchedListener listener) {
        FirebaseFirestore.getInstance()
                .collection("courses")
                .document(courseId)
                .get()
                .addOnSuccessListener(courseSnapshot -> {
                    if (courseSnapshot.exists()) {
                        String courseName = courseSnapshot.getString("courseName");
                        String instructorId = courseSnapshot.getString("instructorId");
                        String duration = courseSnapshot.getString("duration");

                        // Fetch instructor name from the instructors collection
                        fetchInstructorName(instructorId, courseName, duration, courseId, listener);
                    } else {
                        listener.onCourseFetched(null);
                    }
                })
                .addOnFailureListener(e -> {
                    listener.onCourseFetched(null);
                });
    }

    private void fetchInstructorName(String instructorId, String courseName, String duration, String courseId,
                                     OnCourseDataFetchedListener listener) {
        FirebaseFirestore.getInstance()
                .collection("instructors")
                .document(instructorId)
                .get()
                .addOnSuccessListener(instructorSnapshot -> {
                    if (instructorSnapshot.exists()) {
                        String instructorName = instructorSnapshot.getString("name");
                        // Using a default image resource for now
                        EnrolledCourse enrolledCourse = new EnrolledCourse(courseName, instructorName, duration, R.drawable.sampleimage);
                        enrolledCourse.setCourseId(courseId);
                        listener.onCourseFetched(enrolledCourse);
                    } else {
                        // Create course with unknown instructor
                        EnrolledCourse enrolledCourse = new EnrolledCourse(courseName, "Unknown Instructor",
                                duration, R.drawable.sampleimage);
                        enrolledCourse.setCourseId(courseId);
                        listener.onCourseFetched(enrolledCourse);
                    }
                })
                .addOnFailureListener(e -> {
                    // Create course with unknown instructor in case of failure
                    EnrolledCourse enrolledCourse = new EnrolledCourse(courseName, "Unknown Instructor",
                            duration, R.drawable.sampleimage);
                    enrolledCourse.setCourseId(courseId);
                    listener.onCourseFetched(enrolledCourse);
                });
    }

    // Interface for handling asynchronous course data fetching
    public interface OnCourseDataFetchedListener {
        void onCourseFetched(EnrolledCourse course);
    }
}