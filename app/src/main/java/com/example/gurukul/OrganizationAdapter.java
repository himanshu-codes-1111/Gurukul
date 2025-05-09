package com.example.gurukul;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class OrganizationAdapter extends RecyclerView.Adapter<OrganizationAdapter.OrganizationViewHolder> {

    private List<Organization> organizations;

    public OrganizationAdapter(List<Organization> organizations) {
        this.organizations = organizations;
    }

    @NonNull
    @Override
    public OrganizationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_organization, parent, false);
        return new OrganizationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrganizationViewHolder holder, int position) {
        Organization organization = organizations.get(position);
        holder.bind(organization);
    }

    @Override
    public int getItemCount() {
        return organizations.size();
    }

    class OrganizationViewHolder extends RecyclerView.ViewHolder {
        ImageView organizationImage, menuIcon;
        TextView organizationName, organizationDescription;

        public OrganizationViewHolder(@NonNull View itemView) {
            super(itemView);
            organizationImage = itemView.findViewById(R.id.organizationImage);
            organizationName = itemView.findViewById(R.id.organizationName);
            organizationDescription = itemView.findViewById(R.id.organizationDescription);
            menuIcon = itemView.findViewById(R.id.menuIcon);

            // Handle item click to open OrganizationDetailsActivity
            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Context context = itemView.getContext();
                    Organization organization = organizations.get(position);

                    // Pause auto-scrolling when navigating away
                    TeacherDashboard.pauseAutoScroll();

                    // Start OrganizationDetails activity with all required data
                    Intent intent = new Intent(context, OrganizationDetailsActivity.class);
                    intent.putExtra("organizationId", organization.getUid());
                    intent.putExtra("title", organization.getTitle());
                    intent.putExtra("description", organization.getDescription());
                    intent.putExtra("imageUrl", organization.getImageUrl());
                    intent.putExtra("ownerId", organization.getOwnerId());
                    context.startActivity(intent);
                }
            });

            // Handle 3-dot menu click
            menuIcon.setOnClickListener(view -> {
                TeacherDashboard.pauseAutoScroll();

                PopupMenu popupMenu = new PopupMenu(view.getContext(), menuIcon);
                popupMenu.inflate(R.menu.menu23);

                popupMenu.setOnMenuItemClickListener(item -> {
                    int itemId = item.getItemId();
                    if (itemId == R.id.action_delete) {
                        int position = getAdapterPosition();
                        if (position != RecyclerView.NO_POSITION) {
                            Organization currentOrg = organizations.get(position);
                            // Show confirmation dialog
                            new AlertDialog.Builder(view.getContext())
                                .setTitle("Delete Organization")
                                .setMessage("Are you sure you want to delete this organization? This will also delete all courses and videos associated with it.")
                                .setPositiveButton("Delete", (dialog, which) -> {
                                    deleteOrganizationAndRelatedData(currentOrg, view.getContext());
                                })
                                .setNegativeButton("Cancel", null)
                                .show();
                        }
                        return true;
                    } else if (itemId == R.id.action_edit) {
                        // Show dialog to add teacher email
                        AlertDialog.Builder builder = new AlertDialog.Builder(view.getContext());
                        builder.setTitle("Add Teacher");

                        final EditText input = new EditText(view.getContext());
                        input.setHint("Enter teacher email");
                        builder.setView(input);

                        builder.setPositiveButton("Add", (dialog, which) -> {
                            String email = input.getText().toString().trim();
                            if (email.isEmpty()) {
                                Toast.makeText(view.getContext(), "Email is required", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            int position = getAdapterPosition();
                            if (position != RecyclerView.NO_POSITION) {
                                Organization organization = organizations.get(position);
                                String organizationId = organization.getUid();

                                FirebaseFirestore db = FirebaseFirestore.getInstance();
                                db.collection("teachers")
                                        .whereEqualTo("email", email)
                                        .get()
                                        .addOnSuccessListener(queryDocumentSnapshots -> {
                                            if (!queryDocumentSnapshots.isEmpty()) {
                                                String teacherUid = queryDocumentSnapshots.getDocuments().get(0).getId();

                                                db.collection("organizations").document(organizationId)
                                                        .update("teachers", FieldValue.arrayUnion(teacherUid))
                                                        .addOnSuccessListener(aVoid -> {
                                                            Toast.makeText(view.getContext(), "Teacher added to organization", Toast.LENGTH_SHORT).show();
                                                        })
                                                        .addOnFailureListener(e -> {
                                                            Toast.makeText(view.getContext(), "Failed to add teacher", Toast.LENGTH_SHORT).show();
                                                        });
                                            } else {
                                                Toast.makeText(view.getContext(), "No teacher found with that email", Toast.LENGTH_SHORT).show();
                                            }
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(view.getContext(), "Error fetching teacher", Toast.LENGTH_SHORT).show();
                                        });
                            }
                        });

                        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
                        builder.show();

                        return true;
                    }
                    return false;
                });

                popupMenu.setOnDismissListener(menu -> {
                    TeacherDashboard.resumeAutoScroll();
                });

                popupMenu.show();
            });
        }

        public void bind(Organization organization) {
            organizationName.setText(organization.getTitle());
            organizationDescription.setText(organization.getDescription());

            Glide.with(itemView.getContext())
                    .load(organization.getImageUrl())
                    .placeholder(R.drawable.profile_empty)
                    .error(R.drawable.profile_empty)
                    .into(organizationImage);
        }
    }

    private void deleteOrganizationAndRelatedData(Organization organization, Context context) {
        String organizationId = organization.getUid();
        if (organizationId == null) {
            Toast.makeText(context, "Organization ID not found", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // First, get all courses associated with this organization
        db.collection("courses")
            .whereEqualTo("organizationId", organizationId)
            .get()
            .addOnSuccessListener(coursesQuery -> {
                // Delete all videos for each course
                for (DocumentSnapshot courseDoc : coursesQuery.getDocuments()) {
                    String courseId = courseDoc.getId();
                    
                    // Delete all videos for this course
                    db.collection("videos")
                        .whereEqualTo("courseId", courseId)
                        .get()
                        .addOnSuccessListener(videosQuery -> {
                            for (DocumentSnapshot videoDoc : videosQuery.getDocuments()) {
                                videoDoc.getReference().delete();
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e("OrganizationAdapter", "Error deleting videos: " + e.getMessage());
                        });

                    // Delete the course
                    courseDoc.getReference().delete();
                }

                // Finally, delete the organization
                db.collection("organizations")
                    .document(organizationId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        // Remove from local list and update UI
                        int position = organizations.indexOf(organization);
                        if (position != -1) {
                            organizations.remove(position);
                            notifyItemRemoved(position);
                            Toast.makeText(context, "Organization deleted successfully", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Failed to delete organization: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        Log.e("OrganizationAdapter", "Error deleting organization: " + e.getMessage());
                    });
            })
            .addOnFailureListener(e -> {
                Toast.makeText(context, "Failed to fetch courses: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("OrganizationAdapter", "Error fetching courses: " + e.getMessage());
            });
    }
}
