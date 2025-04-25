package com.example.gurukul

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class CoursePagerAdapter(fragmentActivity: FragmentActivity) : FragmentStateAdapter(fragmentActivity) {

    private var courseId: String? = null

    fun setCourseId(courseId: String) {
        this.courseId = courseId
    }

    override fun createFragment(position: Int): Fragment {
        val fragment: Fragment = when (position) {
            0 -> VideoFragment()
            1 -> StudentFragment()
            2 -> AlertFragment()
            3 -> CourseFragment()
            else -> VideoFragment()
        }

        courseId?.let {
            fragment.arguments = Bundle().apply {
                putString("courseId", it)
            }
        }

        return fragment
    }

    override fun getItemCount(): Int = 4
}
