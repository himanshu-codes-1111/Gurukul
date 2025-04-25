package com.example.gurukul

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class StudentProfile : AppCompatActivity() {

    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2
    private lateinit var tabAdapter: StudentTabAdapter
    private lateinit var imgStudentProfile: ImageView
    private lateinit var tvStudentName: TextView
    private lateinit var tvStudentEmail: TextView
    private lateinit var tvStudentGender: TextView
    private lateinit var tvStudentDob: TextView
    private lateinit var tvStudentMobile: TextView
    private lateinit var tvStudentCourses: TextView

    // Add this to store fetched courses to pass to fragments
    private val enrolledCoursesList = mutableListOf<EnrolledCourse>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_profile)

        // Link views
        tabLayout = findViewById(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)
        imgStudentProfile = findViewById(R.id.imgStudentProfile)
        tvStudentName = findViewById(R.id.tvStudentName)
        tvStudentEmail = findViewById(R.id.tvStudentEmail)
        tvStudentGender = findViewById(R.id.tvStudentGender)
        tvStudentDob = findViewById(R.id.tvStudentDob)
        tvStudentMobile = findViewById(R.id.tvStudentMobile)
        tvStudentCourses = findViewById(R.id.tvStudentCourses)

        // Fetch student data first
        fetchStudentData()

        // We'll set up the tabs after data is loaded
    }

    private fun setupTabs() {
        // Initialize the adapter for the tabs and pass the course data
        tabAdapter = StudentTabAdapter(this, enrolledCoursesList)
        viewPager.adapter = tabAdapter

        // Set up TabLayout with ViewPager2
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            when (position) {
                0 -> tab.text = "Enrolled"
                1 -> tab.text = "Completed"
                2 -> tab.text = "Alerts"
            }
        }.attach()
    }

    private fun fetchStudentData() {
        val currentUser: FirebaseUser? = FirebaseAuth.getInstance().currentUser
        currentUser?.let { user ->
            val uid = user.uid

            // Fetch student data from Firestore
            FirebaseFirestore.getInstance()
                .collection("students")
                .document(uid)
                .get()
                .addOnSuccessListener { documentSnapshot ->
                    if (documentSnapshot.exists()) {
                        val name = documentSnapshot.getString("name")
                        val email = documentSnapshot.getString("email")
                        val gender = documentSnapshot.getString("gender")
                        val dob = documentSnapshot.getString("dob")
                        val mobile = documentSnapshot.getString("mobile")
                        val profileImageUrl = documentSnapshot.getString("profileImageUrl")

                        tvStudentName.text = name ?: "N/A"
                        tvStudentEmail.text = email ?: "N/A"
                        tvStudentGender.text = "Gender: ${gender ?: "N/A"}"
                        tvStudentDob.text = "DOB: ${dob ?: "N/A"}"
                        tvStudentMobile.text = "Mobile: ${mobile ?: "N/A"}"

                        if (!profileImageUrl.isNullOrEmpty()) {
                            Glide.with(this).load(profileImageUrl).into(imgStudentProfile)
                        }

                        // Fetch enrolled courses data
                        fetchEnrolledCourses(uid)
                    } else {
                        Toast.makeText(this, "Student data not found", Toast.LENGTH_SHORT).show()
                        // Still set up tabs with empty data
                        setupTabs()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to load student data", Toast.LENGTH_SHORT).show()
                    // Still set up tabs with empty data
                    setupTabs()
                }
        } ?: run {
            // No user logged in
            Toast.makeText(this, "No user logged in", Toast.LENGTH_SHORT).show()
            setupTabs()
        }
    }

    private fun fetchEnrolledCourses(studentId: String) {
        FirebaseFirestore.getInstance()
            .collection("students")
            .document(studentId)
            .get()
            .addOnSuccessListener { documentSnapshot ->
                if (documentSnapshot.exists()) {
                    val enrolledCoursesIds = documentSnapshot.get("enrolledCourses") as? List<String>
                    if (enrolledCoursesIds != null && enrolledCoursesIds.isNotEmpty()) {
                        // Clear the list first
                        enrolledCoursesList.clear()

                        // Track completion to know when all courses are fetched
                        var completedFetches = 0
                        val totalCourses = enrolledCoursesIds.size

                        for (courseId in enrolledCoursesIds) {
                            fetchCourseData(courseId) { course ->
                                course?.let { enrolledCoursesList.add(it) }
                                completedFetches++
                                if (completedFetches >= totalCourses) {
                                    // All courses fetched, now set up the tabs
                                    setupTabs()
                                }
                            }
                        }
                    } else {
                        // No enrolled courses
                        setupTabs()
                    }
                } else {
                    setupTabs()
                }
            }
            .addOnFailureListener {
                setupTabs()
            }
    }

    // Modified to use a callback to handle asynchronous operations
    private fun fetchCourseData(courseId: String, listener: (EnrolledCourse?) -> Unit) {
        FirebaseFirestore.getInstance()
            .collection("courses")
            .document(courseId)
            .get()
            .addOnSuccessListener { courseSnapshot ->
                if (courseSnapshot.exists()) {
                    val courseName = courseSnapshot.getString("courseName")
                    val instructorId = courseSnapshot.getString("instructorId")
                    val duration = courseSnapshot.getString("duration")

                    // Fetch instructor name from the instructors collection
                    fetchInstructorName(instructorId, courseName, duration, courseId, listener)
                } else {
                    listener(null)
                }
            }
            .addOnFailureListener {
                listener(null)
            }
    }

    private fun fetchInstructorName(instructorId: String?, courseName: String?, duration: String?, courseId: String,
                                    listener: (EnrolledCourse?) -> Unit) {
        FirebaseFirestore.getInstance()
            .collection("instructors")
            .document(instructorId ?: "")
            .get()
            .addOnSuccessListener { instructorSnapshot ->
                if (instructorSnapshot.exists()) {
                    val instructorName = instructorSnapshot.getString("name")
                    val enrolledCourse = EnrolledCourse(courseName ?: "", instructorName ?: "Unknown Instructor", duration ?: "", R.drawable.sampleimage)
                    enrolledCourse.courseId = courseId
                    listener(enrolledCourse)
                } else {
                    val enrolledCourse = EnrolledCourse(courseName ?: "", "Unknown Instructor", duration ?: "", R.drawable.sampleimage)
                    enrolledCourse.courseId = courseId
                    listener(enrolledCourse)
                }
            }
            .addOnFailureListener {
                val enrolledCourse = EnrolledCourse(courseName ?: "", "Unknown Instructor", duration ?: "", R.drawable.sampleimage)
                enrolledCourse.courseId = courseId
                listener(enrolledCourse)
            }
    }

    // Interface for handling asynchronous course data fetching
    interface OnCourseDataFetchedListener {
        fun onCourseFetched(course: EnrolledCourse?)
    }
}
