package com.example.gurukul

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

class OrganizationDetailsActivity : AppCompatActivity() {

    private val TAG = "OrgDetails"
    private lateinit var titleTextView: TextView
    private lateinit var descriptionTextView: TextView
    private lateinit var ownerNameTextView: TextView
    private lateinit var organizationImageView: ImageView
    private lateinit var coursesRecyclerView: RecyclerView
    private lateinit var courseAdapter: CourseAdapter
    private var courseList = mutableListOf<Course>()
    private lateinit var imgMenuTop: ImageButton

    private val db = FirebaseFirestore.getInstance()

    private var title: String? = null
    private var description: String? = null
    private var imageUrl: String? = null
    private var ownerId: String? = null
    private var organizationId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_organization_details)

        // Init views
        titleTextView = findViewById(R.id.tvCourseTitle)
        descriptionTextView = findViewById(R.id.tvCourseDesc)
        ownerNameTextView = findViewById(R.id.tvTeacherName)
        organizationImageView = findViewById(R.id.imgCourseThumbnail)
        coursesRecyclerView = findViewById(R.id.recyclerCourses)
        imgMenuTop = findViewById(R.id.imgMenuTop)
        imgMenuTop.setOnClickListener { showTopMenu(it) }

        // Get data from intent
        intent?.let {
            title = it.getStringExtra("title")
            description = it.getStringExtra("description")
            imageUrl = it.getStringExtra("imageUrl")
            ownerId = it.getStringExtra("ownerId")
            organizationId = it.getStringExtra("organizationId")
        }

        // Set default values if data is missing
        title = title ?: "Organization"
        description = description ?: "No description available"

        // Set data
        titleTextView.text = title
        descriptionTextView.text = description

        // Load image only if URL is available
        if (!imageUrl.isNullOrEmpty()) {
            Glide.with(this).load(imageUrl).placeholder(R.drawable.profile_empty).into(organizationImageView)
        } else {
            organizationImageView.setImageResource(R.drawable.profile_empty)
        }

        // Load owner's name
        loadOwnerName()

        // Set up RecyclerView
        courseAdapter = CourseAdapter(this, courseList, object : CourseAdapter.OnCourseActionListener {

            override fun onCourseClicked(course: Course) {
                course?.courseId?.let {
                    val intent = Intent(this@OrganizationDetailsActivity, CourseDetails::class.java)
                    intent.putExtra("courseId", it)
                    startActivity(intent)
                } ?: run {
                    Toast.makeText(this@OrganizationDetailsActivity, "Course details not available", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onDeleteCourse(course: Course, position: Int) {
                // Optional: handle delete logic
            }
        })

        coursesRecyclerView.layoutManager = LinearLayoutManager(this)
        coursesRecyclerView.adapter = courseAdapter

        // Load courses for this organization
        loadCoursesForOrganization()
    }

    private fun loadOwnerName() {
        // Check if ownerId is valid before attempting to load the owner
        if (ownerId.isNullOrEmpty()) {
            ownerNameTextView.text = "Owner: Unknown"
            Log.w(TAG, "Owner ID is missing or empty")
            return
        }

        db.collection("teachers").document(ownerId!!)
            .get()
            .addOnSuccessListener { documentSnapshot ->
                if (documentSnapshot.exists()) {
                    val ownerName = documentSnapshot.getString("name")
                    ownerNameTextView.text = "Owner: ${ownerName ?: "Unknown"}"
                } else {
                    ownerNameTextView.text = "Owner: Unknown"
                    Log.w(TAG, "Owner document does not exist")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to load owner", e)
                ownerNameTextView.text = "Owner: Unknown"
            }
    }

    private fun loadCoursesForOrganization() {
        // Check if organizationId is valid
        if (organizationId.isNullOrEmpty()) {
            Toast.makeText(this, "Organization ID is missing", Toast.LENGTH_SHORT).show()
            Log.w(TAG, "Organization ID is missing or empty")
            return
        }

        db.collection("courses")
            .whereEqualTo("organizationId", organizationId)  // Filter courses by organization ID
            .get()
            .addOnSuccessListener { queryDocumentSnapshots ->
                courseList.clear()
                if (queryDocumentSnapshots.isEmpty) {
                    Toast.makeText(this, "No courses found for this organization", Toast.LENGTH_SHORT).show()
                } else {
                    for (doc in queryDocumentSnapshots) {
                        doc?.let {
                            val courseId = it.id
                            val courseName = it.getString("courseName") ?: "Unnamed Course"
                            val courseDescription = it.getString("description") ?: "No description available"
                            val imageURL = it.getString("imageUrl")
                            val duration = it.getString("duration") ?: "Unknown duration"
                            val rating = it.getString("rating") ?: "Not rated"
                            val teacherId = it.getString("teacherId")

                            val course = Course(courseId, courseName, courseDescription, imageURL, duration, rating).apply {
                                this.courseId = courseId
                                this.instructor = "Loading..."
                            }

                            courseList.add(course)

                            val index = courseList.size - 1
                            loadInstructorName(teacherId, index)
                        }
                    }
                }
                courseAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load courses", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Course fetch error", e)
            }
    }

    private fun loadInstructorName(teacherId: String?, index: Int) {
        if (index < 0 || index >= courseList.size) {
            Log.w(TAG, "Invalid index for instructor name update: $index")
            return
        }

        if (teacherId.isNullOrEmpty()) {
            courseList[index].instructor = "Unknown"
            courseAdapter.notifyItemChanged(index)
            return
        }

        db.collection("teachers").document(teacherId!!)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val instructorName = doc.getString("name")
                    courseList[index].instructor = instructorName ?: "Unknown"
                } else {
                    courseList[index].instructor = "Unknown"
                    Log.w(TAG, "Teacher document does not exist: $teacherId")
                }
                courseAdapter.notifyItemChanged(index)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to load instructor: $teacherId", e)
                courseList[index].instructor = "Unknown"
                courseAdapter.notifyItemChanged(index)
            }
    }

    private fun showTopMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        val inflater: MenuInflater = popup.menuInflater
        inflater.inflate(R.menu.menu_organization_options, popup.menu)

        popup.setOnMenuItemClickListener { onMenuItemClick(it) }
        popup.show()
    }

    private fun onMenuItemClick(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_add_course -> {
                Toast.makeText(this, "Add Course selected", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, AddCourseActivity::class.java)
                startActivity(intent)
                true
            }
            R.id.action_edit_organization -> {
                Toast.makeText(this, "Edit Organization selected", Toast.LENGTH_SHORT).show()
                true
            }
            else -> false
        }
    }
}
