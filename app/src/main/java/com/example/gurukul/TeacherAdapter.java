package com.example.gurukul;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class TeacherAdapter extends RecyclerView.Adapter<TeacherAdapter.TeacherViewHolder> {

    private final Context context;
    private final List<TeacherModel> teachers;

    public TeacherAdapter(Context context, List<TeacherModel> teachers) {
        this.context = context;
        this.teachers = teachers;
    }

    @NonNull
    @Override
    public TeacherViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_teacher, parent, false);
        return new TeacherViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TeacherViewHolder holder, int position) {
        TeacherModel teacher = teachers.get(position);
        holder.bind(teacher);
    }

    @Override
    public int getItemCount() {
        return teachers.size();
    }

    static class TeacherViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imgTeacherProfile;
        private final TextView tvTeacherName;
        private final TextView tvTeacherEmail;

        public TeacherViewHolder(@NonNull View itemView) {
            super(itemView);
            imgTeacherProfile = itemView.findViewById(R.id.imgTeacherProfile);
            tvTeacherName = itemView.findViewById(R.id.tvTeacherName);
            tvTeacherEmail = itemView.findViewById(R.id.tvTeacherEmail);
        }

        public void bind(TeacherModel teacher) {
            tvTeacherName.setText(teacher.getName());
            tvTeacherEmail.setText(teacher.getEmail());

            if (teacher.getProfileImageUrl() != null && !teacher.getProfileImageUrl().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(teacher.getProfileImageUrl())
                        .placeholder(R.drawable.profile_empty)
                        .error(R.drawable.profile_empty)
                        .into(imgTeacherProfile);
            } else {
                imgTeacherProfile.setImageResource(R.drawable.profile_empty);
            }
        }
    }
} 