package com.example.gurukul

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class StudentTabAdapter(
    fragmentActivity: FragmentActivity,
    private val enrolledCourses: List<EnrolledCourse>
) : FragmentStateAdapter(fragmentActivity) {

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> EnrolledFragment.newInstance(enrolledCourses)
            1 -> CompleteFragment()
            2 -> AlertFragment()
            else -> EnrolledFragment.newInstance(enrolledCourses)
        }
    }

    override fun getItemCount(): Int = 3 // Three tabs: Enrolled, Completed, Alerts
}
