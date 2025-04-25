package com.example.gurukul

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView

class CourseAdapter1(
    private val context: Context,
    private val courseList: List<Course1>
) : RecyclerView.Adapter<CourseAdapter1.CourseViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CourseViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_course, parent, false)
        return CourseViewHolder(view)
    }

    override fun onBindViewHolder(holder: CourseViewHolder, position: Int) {
        val course = courseList[position]
        holder.tvCourseName.text = course.courseName
        holder.tvInstructorName.text = "Instructor: ${course.instructorName}"
        holder.tvCourseDuration.text = "Duration: ${course.duration}"
        holder.tvProgressText.text = "Progress: ${course.progress}%"
        holder.progressBar.progress = course.progress
        holder.imgThumbnail.setImageResource(course.imageResId)
    }

    override fun getItemCount(): Int = courseList.size

    class CourseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCourseName: TextView = itemView.findViewById(R.id.tvCourseName)
        val tvInstructorName: TextView = itemView.findViewById(R.id.tvInstructorName)
        val tvCourseDuration: TextView = itemView.findViewById(R.id.tvCourseDuration)
        val tvProgressText: TextView = itemView.findViewById(R.id.tvProgressText)
        val imgThumbnail: ImageView = itemView.findViewById(R.id.imgThumbnail)
        val progressBar: ProgressBar = itemView.findViewById(R.id.progressBar)
    }
}
