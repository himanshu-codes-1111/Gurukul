package com.example.gurukul

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.example.gurukul.R

class CourseDetails : AppCompatActivity() {

    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2
    private lateinit var adapter: CoursePagerAdapter

    private lateinit var imgCourseMenu: ImageView
    private lateinit var imgCourseThumbnail: ImageView
    private lateinit var tvCourseTitle: TextView
    private lateinit var tvCourseDesc: TextView
    private lateinit var tvInstructor: TextView
    private lateinit var courseRating: RatingBar

    private var courseId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_course_details)

        courseId = intent.getStringExtra("courseId")
        if (courseId == null) {
            Toast.makeText(this, "Course ID not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        tabLayout = findViewById(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)
        imgCourseMenu = findViewById(R.id.imgCourseMenu)
        imgCourseThumbnail = findViewById(R.id.imgCourseThumbnail)
        tvCourseTitle = findViewById(R.id.tvCourseTitle)
        tvCourseDesc = findViewById(R.id.tvCourseDesc)
        tvInstructor = findViewById(R.id.tvTeacherName)
        courseRating = findViewById(R.id.courseRating)

        adapter = CoursePagerAdapter(this)
        adapter.setCourseId(courseId!!)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Videos"
                1 -> "Students"
                2 -> "Alerts"
                3 -> "Notes"
                else -> null
            }
        }.attach()

        fetchCourseDetails()
        setupCourseMenu()
    }

    private fun fetchCourseDetails() {
        val db = FirebaseFirestore.getInstance()
        db.collection("courses").document(courseId!!)
            .get()
            .addOnSuccessListener { documentSnapshot ->
                if (documentSnapshot.exists()) {
                    val title = documentSnapshot.getString("courseName")
                    val desc = documentSnapshot.getString("description")
                    val imageUrl = documentSnapshot.getString("imageUrl")
                    val teacherId = documentSnapshot.getString("teacherId")
                    val rating = "0"

                    tvCourseTitle.text = title
                    tvCourseDesc.text = desc

                    courseRating.rating = rating.toFloatOrNull() ?: 0f

                    Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.profile_empty)
                        .error(R.drawable.profile_empty)
                        .into(imgCourseThumbnail)

                    fetchTeacherName(teacherId)

                } else {
                    Toast.makeText(this, "Course not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load course", Toast.LENGTH_SHORT).show()
                Log.e("CourseDetails", "Error fetching course: ", e)
            }
    }

    private fun fetchTeacherName(teacherId: String?) {
        val db = FirebaseFirestore.getInstance()
        db.collection("teachers").document(teacherId ?: "")
            .get()
            .addOnSuccessListener { documentSnapshot ->
                tvInstructor.text = "Instructor: ${documentSnapshot.getString("name") ?: "Unknown"}"
            }
            .addOnFailureListener { e ->
                tvInstructor.text = "Instructor: Unknown"
                Log.e("CourseDetails", "Error fetching teacher name: ", e)
            }
    }

    private fun setupCourseMenu() {
        imgCourseMenu.setOnClickListener { v ->
            val popupMenu = PopupMenu(this@CourseDetails, v)
            popupMenu.menuInflater.inflate(R.menu.menu_course_options1, popupMenu.menu)

            popupMenu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_edit_course -> {
                        Toast.makeText(this, "Edit Course clicked", Toast.LENGTH_SHORT).show()
                        true
                    }
                    R.id.action_add_video -> {
                        val intent = Intent(this, AddVideoActivity::class.java)
                        intent.putExtra("courseId", courseId)
                        startActivity(intent)
                        true
                    }
                    R.id.action_add_student -> {
                        showAddStudentDialog()
                        true
                    }
                    else -> false
                }
            }
            popupMenu.show()
        }
    }

    private fun showAddStudentDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Add Student")

        val input = EditText(this)
        input.hint = "Enter student email"
        builder.setView(input)

        builder.setPositiveButton("Add") { dialog, _ ->
            val email = input.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Email cannot be empty", Toast.LENGTH_SHORT).show()
            } else {
                enrollStudentByEmail(email)
            }
        }

        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }

        builder.show()
    }

    private fun enrollStudentByEmail(email: String) {
        val progressDialog = ProgressDialog(this)
        progressDialog.setMessage("Enrolling student...")
        progressDialog.setCancelable(false)
        progressDialog.show()

        val db = FirebaseFirestore.getInstance()

        db.collection("students")
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnSuccessListener { queryDocumentSnapshots ->
                if (!queryDocumentSnapshots.isEmpty) {
                    val studentDoc = queryDocumentSnapshots.documents[0]
                    val studentId = studentDoc.id

                    db.collection("students").document(studentId)
                        .update("enrolledCourses", FieldValue.arrayUnion(courseId))
                        .addOnSuccessListener {
                            progressDialog.dismiss()
                            Toast.makeText(this, "Student enrolled successfully", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            progressDialog.dismiss()
                            Toast.makeText(this, "Failed to enroll student", Toast.LENGTH_SHORT).show()
                            Log.e("EnrollStudent", "Update failed: ", e)
                        }
                } else {
                    progressDialog.dismiss()
                    Toast.makeText(this, "Student not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error fetching student", Toast.LENGTH_SHORT).show()
                Log.e("EnrollStudent", "Fetch failed: ", e)
            }
    }
}
