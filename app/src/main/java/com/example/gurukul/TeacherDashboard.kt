package com.example.gurukul

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

class TeacherDashboard : AppCompatActivity() {

    private lateinit var organizationsRecyclerView: RecyclerView
    private lateinit var organizationAdapter: OrganizationAdapter
    private lateinit var layoutManager: LinearLayoutManager

    private var autoScrollHandler: Handler? = null
    private var autoScrollRunnable: Runnable? = null

    private var currentPosition = 0

    private lateinit var pageIndicatorsLayout: LinearLayout
    private lateinit var indicators: Array<ImageView>
    private val scrollSpeed = 1500

    private lateinit var btnAddOrg: Button
    private lateinit var btnEdit: Button
    private lateinit var btnLogout: Button

    private lateinit var imgProfile: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvQualification: TextView
    private lateinit var tvExperience: TextView
    private lateinit var tvExpertise: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_teacher_dashboard)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        imgProfile = findViewById(R.id.imgProfile)
        tvName = findViewById(R.id.tvName)
        tvQualification = findViewById(R.id.tvQualification)
        tvExperience = findViewById(R.id.tvExperience)
        tvExpertise = findViewById(R.id.tvExpertise)
        btnEdit = findViewById(R.id.btnEdit)
        btnLogout = findViewById(R.id.btnLogout)
        btnAddOrg = findViewById(R.id.btnAddOrg)

        pageIndicatorsLayout = findViewById(R.id.pageIndicatorsLayout)
        organizationsRecyclerView = findViewById(R.id.organizationsRecyclerView)

        layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        organizationsRecyclerView.layoutManager = layoutManager

        val snapHelper: SnapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(organizationsRecyclerView)

        fetchTeacherProfile()
        fetchOrganizationsFromFirestore()
        setupAutoScroll()

        btnAddOrg.setOnClickListener {
            startActivity(Intent(this, AddOrganizationActivity::class.java))
        }

        btnEdit.setOnClickListener {
            startActivity(Intent(this, EditTeacherProfileActivity::class.java))
        }

        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun fetchTeacherProfile() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        FirebaseFirestore.getInstance()
            .collection("teachers")
            .document(uid)
            .get()
            .addOnSuccessListener { documentSnapshot ->
                if (documentSnapshot.exists()) {
                    val name = documentSnapshot.getString("name")
                    val qualification = documentSnapshot.getString("qualification")
                    val experience = documentSnapshot.getString("experience")
                    val expertise = documentSnapshot.getString("expertise")
                    val profileImageUrl = documentSnapshot.getString("profileImageUrl")

                    tvName.text = "Name: $name"
                    tvQualification.text = "Qualification: $qualification"
                    tvExperience.text = "Experience: $experience"
                    tvExpertise.text = "Expertise: $expertise"

                    if (!profileImageUrl.isNullOrEmpty()) {
                        Glide.with(this)
                            .load(profileImageUrl)
                            .placeholder(R.drawable.profile_empty)
                            .error(R.drawable.profile_empty)
                            .into(imgProfile)
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun fetchOrganizationsFromFirestore() {
        val db = FirebaseFirestore.getInstance()
        val currentTeacherId = FirebaseAuth.getInstance().currentUser?.uid

        if (currentTeacherId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("organizations")
            .whereArrayContains("teachers", currentTeacherId)
            .get()
            .addOnSuccessListener { teachersQuery ->
                val organizations = mutableListOf<Organization>()

                for (doc in teachersQuery.documents) {
                    organizations.add(docToOrganization(doc))
                }

                db.collection("organizations")
                    .whereEqualTo("ownerId", currentTeacherId)
                    .get()
                    .addOnSuccessListener { ownerQuery ->
                        for (doc in ownerQuery.documents) {
                            val id = doc.id
                            if (organizations.none { it.uid == id }) {
                                organizations.add(docToOrganization(doc))
                            }
                        }

                        organizationAdapter = OrganizationAdapter(organizations)
                        organizationsRecyclerView.adapter = organizationAdapter
                        setupPageIndicators(organizations.size)

                        organizationsRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                                super.onScrollStateChanged(recyclerView, newState)
                                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                                    currentPosition = layoutManager.findFirstVisibleItemPosition()
                                    updatePageIndicators(currentPosition)
                                }
                            }
                        })
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to fetch owned organizations: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to fetch organizations: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun docToOrganization(doc: DocumentSnapshot): Organization {
        val id = doc.id
        val title = doc.getString("title") ?: "Untitled"
        val description = doc.getString("description") ?: "No description"
        val imageUrl = doc.getString("imageUrl") ?: ""
        val ownerId = doc.getString("ownerId") ?: ""
        return Organization(id, title, description, imageUrl, ownerId)
    }

    private fun setupPageIndicators(count: Int) {
        indicators = Array(count) { ImageView(this) }
        pageIndicatorsLayout.removeAllViews()

        for (i in 0 until count) {
            indicators[i] = ImageView(this)
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(8, 0, 8, 0)
            indicators[i].layoutParams = params
            indicators[i].setImageDrawable(ContextCompat.getDrawable(this, R.drawable.indicator_inactive))
            pageIndicatorsLayout.addView(indicators[i])
        }

        if (count > 0) {
            indicators[0].setImageDrawable(ContextCompat.getDrawable(this, R.drawable.indicator_active))
        }
    }

    private fun updatePageIndicators(position: Int) {
        for (i in indicators.indices) {
            indicators[i].setImageDrawable(ContextCompat.getDrawable(this, R.drawable.indicator_inactive))
        }
        if (position in indicators.indices) {
            indicators[position].setImageDrawable(ContextCompat.getDrawable(this, R.drawable.indicator_active))
        }
    }

    private fun smoothScrollToPositionWithSpeed(position: Int, durationMs: Int) {
        val smoothScroller = object : LinearSmoothScroller(this) {
            override fun calculateTimeForScrolling(dx: Int): Int {
                return Math.min(durationMs, super.calculateTimeForScrolling(dx))
            }
        }
        smoothScroller.targetPosition = position
        layoutManager.startSmoothScroll(smoothScroller)
    }

    private fun setupAutoScroll() {
        autoScrollHandler = Handler(Looper.getMainLooper())
        autoScrollRunnable = object : Runnable {
            override fun run() {
                organizationAdapter?.let {
                    if (it.itemCount > 0) {
                        currentPosition = (currentPosition + 1) % it.itemCount
                        smoothScrollToPositionWithSpeed(currentPosition, 1000)
                        autoScrollHandler?.postDelayed({ updatePageIndicators(currentPosition) }, 700)
                        autoScrollHandler?.postDelayed(this, 2000)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        autoScrollHandler?.postDelayed(autoScrollRunnable!!, scrollSpeed.toLong())
    }

    override fun onPause() {
        super.onPause()
        autoScrollHandler?.removeCallbacks(autoScrollRunnable!!)
    }

    companion object {
        private var autoScrollHandler: Handler? = null
        private var autoScrollRunnable: Runnable? = null

        fun pauseAutoScroll() {
            autoScrollHandler?.removeCallbacks(autoScrollRunnable!!)
        }

        fun resumeAutoScroll() {
            autoScrollHandler?.postDelayed(autoScrollRunnable!!, 2000)
        }
    }
}
