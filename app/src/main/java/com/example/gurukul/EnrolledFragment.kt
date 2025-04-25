package com.example.gurukul

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class EnrolledFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: EnrolledCourseAdapter
    private val courseList = mutableListOf<EnrolledCourse>()
    private lateinit var tvNoCourses: TextView

    companion object {
        private const val ARG_COURSES = "enrolled_courses"

        // Factory method to create a new instance of the fragment with course data
        @JvmStatic
        fun newInstance(courses: List<EnrolledCourse>): EnrolledFragment {
            val fragment = EnrolledFragment()
            val args = Bundle()
            args.putParcelableArrayList(ARG_COURSES, ArrayList(courses))
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_enrolled, container, false)

        recyclerView = view.findViewById(R.id.recyclerEnrolledCourses)
        tvNoCourses = view.findViewById(R.id.tvNoCourses) // Assuming you have this TextView for empty state

        recyclerView.layoutManager = LinearLayoutManager(context)

        // Get courses from arguments if available
        arguments?.getParcelableArrayList<EnrolledCourse>(ARG_COURSES)?.let { courses ->
            if (courses.isNotEmpty()) {
                courseList.clear()
                courseList.addAll(courses)
                tvNoCourses.visibility = View.GONE
            } else {
                tvNoCourses.visibility = View.VISIBLE
            }
        } ?: run {
            tvNoCourses.visibility = View.VISIBLE
        }

        // Set up the adapter
        adapter = EnrolledCourseAdapter(requireContext(), courseList)
        recyclerView.adapter = adapter

        return view
    }
}
