package com.example.gurukul;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {

    private Context context;
    private List<StudentModel> studentList;
    private OnStudentActionListener listener;
    private String courseId;
    private FirebaseFirestore db;

    public interface OnStudentActionListener {
        void onStudentUnenrolled(int position);
    }

    public StudentAdapter(Context context, List<StudentModel> studentList, OnStudentActionListener listener, String courseId) {
        this.context = context;
        this.studentList = studentList;
        this.listener = listener;
        this.courseId = courseId;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.student_item, parent, false);
        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        StudentModel student = studentList.get(position);
        holder.tvStudentName.setText(student.getName());
        holder.tvStudentEmail.setText(student.getEmail());

        // Set long click listener
        holder.itemView.setOnLongClickListener(v -> {
            showUnenrollDialog(student, position);
            return true;
        });
    }

    private void showUnenrollDialog(StudentModel student, int position) {
        new AlertDialog.Builder(context)
                .setTitle("Unenroll Student")
                .setMessage("Are you sure you want to unenroll " + student.getName() + " from this course?")
                .setPositiveButton("Unenroll", (dialog, which) -> {
                    unenrollStudent(student, position);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void unenrollStudent(StudentModel student, int position) {
        db.collection("students")
                .document(student.getUserId())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        List<String> enrolledCourses = (List<String>) documentSnapshot.get("enrolledCourses");
                        if (enrolledCourses != null) {
                            enrolledCourses.remove(courseId);
                            
                            // Update the student's enrolled courses
                            db.collection("students")
                                    .document(student.getUserId())
                                    .update("enrolledCourses", enrolledCourses)
                                    .addOnSuccessListener(aVoid -> {
                                        // Remove from local list and notify adapter
                                        studentList.remove(position);
                                        notifyItemRemoved(position);
                                        Toast.makeText(context, "Student unenrolled successfully", Toast.LENGTH_SHORT).show();
                                        
                                        // Notify fragment
                                        if (listener != null) {
                                            listener.onStudentUnenrolled(position);
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(context, "Failed to unenroll student: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    });
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Error finding student: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    public static class StudentViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvStudentEmail;

        public StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvStudentEmail = itemView.findViewById(R.id.tvStudentEmail);
        }
    }
}