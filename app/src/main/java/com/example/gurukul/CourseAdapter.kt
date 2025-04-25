package com.example.gurukul

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions

class CourseAdapter(
    private val context: Context,
    private val courses: List<Course>,
    private val listener: OnCourseActionListener
) : RecyclerView.Adapter<CourseAdapter.CourseViewHolder>() {

    interface OnCourseActionListener {
        fun onCourseClicked(course: Course)
        fun onDeleteCourse(course: Course, position: Int)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CourseViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_course, parent, false)
        return CourseViewHolder(view)
    }

    override fun onBindViewHolder(holder: CourseViewHolder, position: Int) {
        val course = courses[position]
        holder.bind(course, position)

        holder.itemView.setOnClickListener {
            val intent = Intent(context, CourseDetails::class.java)
            intent.putExtra("courseId", course.courseId)
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = courses.size

    inner class CourseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val courseImage: ImageView = itemView.findViewById(R.id.courseImage)
        private val courseTitle: TextView = itemView.findViewById(R.id.courseTitle)
        private val courseDescription: TextView = itemView.findViewById(R.id.courseDescription)
        private val instructorName: TextView = itemView.findViewById(R.id.instructorName)
        private val courseRating: RatingBar = itemView.findViewById(R.id.courseRating)
        private val menuIcon: ImageView = itemView.findViewById(R.id.menuIcon)

        fun bind(course: Course, position: Int) {
            Log.d("CourseAdapter", "Course Name: ${course.courseName}")
            Log.d("CourseAdapter", "Image URL: ${course.imageUrl}")

            courseTitle.text = course.courseName
            courseDescription.text = course.description
            instructorName.text = "Instructor: ${course.instructor}"

            courseRating.rating = course.rating?.toFloatOrNull() ?: 0f

            Glide.with(context)
                .load(course.imageUrl)
                .transition(DrawableTransitionOptions.withCrossFade())
                .placeholder(R.drawable.profile_empty)
                .error(R.drawable.profile_empty)
                .into(courseImage)

            menuIcon.setOnClickListener {
                showPopupMenu(it, course, position)
            }
        }

        private fun showPopupMenu(view: View, course: Course, position: Int) {
            val popupMenu = PopupMenu(context, view)
            popupMenu.menuInflater.inflate(R.menu.menu_organization_options, popupMenu.menu)
            popupMenu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_delete_course -> {
                        listener.onDeleteCourse(course, position)
                        true
                    }
                    else -> false
                }
            }
            popupMenu.show()
        }
    }
}
