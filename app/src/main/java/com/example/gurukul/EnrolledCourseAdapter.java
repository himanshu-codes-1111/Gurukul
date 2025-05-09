package com.example.gurukul;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class EnrolledCourseAdapter extends RecyclerView.Adapter<EnrolledCourseAdapter.ViewHolder> {

    private Context context;
    private List<EnrolledCourse> courseList;

    public EnrolledCourseAdapter(Context context, List<EnrolledCourse> courseList) {
        this.context = context;
        this.courseList = courseList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_enrolled_course, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EnrolledCourse course = courseList.get(position);

        holder.tvCourseName.setText(course.getCourseName());
        holder.tvInstructorName.setText("Instructor: " + course.getInstructorName());
        holder.tvDuration.setText("Duration: " + course.getDuration());
        holder.imgCourseThumbnail.setImageResource(course.getImageResourceId());
    }

    @Override
    public int getItemCount() {
        return courseList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCourseName, tvInstructorName, tvDuration;
        ImageView imgCourseThumbnail;

        public ViewHolder(View itemView) {
            super(itemView);
            tvCourseName = itemView.findViewById(R.id.tvCourseName);
            tvInstructorName = itemView.findViewById(R.id.tvInstructorName);
            tvDuration = itemView.findViewById(R.id.tvCourseDuration);
            imgCourseThumbnail = itemView.findViewById(R.id.imgCourseThumbnail);
        }
    }
}
