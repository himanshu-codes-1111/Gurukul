package com.example.gurukul

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class EnrolledCourseAdapter(
    private val context: Context,
    private val courseList: List<EnrolledCourse>
) : RecyclerView.Adapter<EnrolledCourseAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_enrolled_course, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val course = courseList[position]
        holder.tvCourseName.text = course.courseName
        holder.tvInstructorName.text = "Instructor: ${course.instructorName}"
        holder.tvDuration.text = "Duration: ${course.duration}"
        holder.imgCourseThumbnail.setImageResource(course.imageResourceId)
    }

    override fun getItemCount(): Int = courseList.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCourseName: TextView = itemView.findViewById(R.id.tvCourseName)
        val tvInstructorName: TextView = itemView.findViewById(R.id.tvInstructorName)
        val tvDuration: TextView = itemView.findViewById(R.id.tvCourseDuration)
        val imgCourseThumbnail: ImageView = itemView.findViewById(R.id.imgCourseThumbnail)
    }
}
