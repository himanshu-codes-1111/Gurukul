package com.example.gurukul

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class OrganizationAdapter(private val organizations: List<Organization>) :
    RecyclerView.Adapter<OrganizationAdapter.OrganizationViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrganizationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_organization, parent, false)
        return OrganizationViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrganizationViewHolder, position: Int) {
        val organization = organizations[position]
        holder.bind(organization)
    }

    override fun getItemCount(): Int = organizations.size

    inner class OrganizationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val organizationImage: ImageView = itemView.findViewById(R.id.organizationImage)
        private val organizationName: TextView = itemView.findViewById(R.id.organizationName)
        private val organizationDescription: TextView = itemView.findViewById(R.id.organizationDescription)
        private val menuIcon: ImageView = itemView.findViewById(R.id.menuIcon)

        init {
            // Handle item click to open OrganizationDetailsActivity
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val context: Context = itemView.context
                    val organization = organizations[position]

                    // Pause auto-scrolling when navigating away
                    TeacherDashboard.pauseAutoScroll()

                    // Start OrganizationDetails activity with all required data
                    val intent = Intent(context, OrganizationDetailsActivity::class.java).apply {
                        putExtra("organizationId", organization.uid)
                        putExtra("title", organization.title)
                        putExtra("description", organization.description)
                        putExtra("imageUrl", organization.imageUrl)
                        putExtra("ownerId", organization.ownerId)
                    }
                    context.startActivity(intent)
                }
            }

            // Handle 3-dot menu click
            menuIcon.setOnClickListener { view ->
                TeacherDashboard.pauseAutoScroll()

                val popupMenu = PopupMenu(view.context, menuIcon)
                popupMenu.inflate(R.menu.menu23)

                popupMenu.setOnMenuItemClickListener { item: MenuItem ->
                    when (item.itemId) {
                        R.id.action_add -> {
                            Toast.makeText(view.context, "delete org", Toast.LENGTH_SHORT).show()
                            true
                        }
                        R.id.action_edit -> {
                            // Show dialog to add teacher email
                            val builder = AlertDialog.Builder(view.context)
                            builder.setTitle("Add Teacher")

                            val input = EditText(view.context).apply {
                                hint = "Enter teacher email"
                            }
                            builder.setView(input)

                            builder.setPositiveButton("Add") { dialog, _ ->
                                val email = input.text.toString().trim()
                                if (email.isEmpty()) {
                                    Toast.makeText(view.context, "Email is required", Toast.LENGTH_SHORT).show()
                                    return@setPositiveButton
                                }

                                val position = adapterPosition
                                if (position != RecyclerView.NO_POSITION) {
                                    val organization = organizations[position]
                                    val organizationId = organization.uid

                                    val db = FirebaseFirestore.getInstance()
                                    db.collection("teachers")
                                        .whereEqualTo("email", email)
                                        .get()
                                        .addOnSuccessListener { queryDocumentSnapshots ->
                                            if (queryDocumentSnapshots.isEmpty) {
                                                Toast.makeText(
                                                    view.context,
                                                    "No teacher found with that email",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                val teacherUid = queryDocumentSnapshots.documents[0].id

                                                db.collection("organizations").document(organizationId)
                                                    .update("teachers", FieldValue.arrayUnion(teacherUid))
                                                    .addOnSuccessListener {
                                                        Toast.makeText(
                                                            view.context,
                                                            "Teacher added to organization",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    .addOnFailureListener {
                                                        Toast.makeText(
                                                            view.context,
                                                            "Failed to add teacher",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                            }
                                        }
                                        .addOnFailureListener {
                                            Toast.makeText(view.context, "Error fetching teacher", Toast.LENGTH_SHORT)
                                                .show()
                                        }
                                }
                            }

                            builder.setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }
                            builder.show()

                            true
                        }
                        else -> false
                    }
                }

                popupMenu.setOnDismissListener {
                    TeacherDashboard.resumeAutoScroll()
                }

                popupMenu.show()
            }
        }

        fun bind(organization: Organization) {
            organizationName.text = organization.title
            organizationDescription.text = organization.description

            Glide.with(itemView.context)
                .load(organization.imageUrl)
                .placeholder(R.drawable.profile_empty)
                .error(R.drawable.profile_empty)
                .into(organizationImage)
        }
    }
}
