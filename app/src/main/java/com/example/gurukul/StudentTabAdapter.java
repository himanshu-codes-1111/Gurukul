package com.example.gurukul;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import java.util.List;

public class StudentTabAdapter extends FragmentStateAdapter {

    private List<EnrolledCourse> enrolledCourses;

    public StudentTabAdapter(@NonNull FragmentActivity fragmentActivity, List<EnrolledCourse> enrolledCourses) {
        super(fragmentActivity);
        this.enrolledCourses = enrolledCourses;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return EnrolledFragment.newInstance(enrolledCourses);
            case 1:
                return new CompleteFragment();
            case 2:
                return new AlertFragment();
            default:
                return EnrolledFragment.newInstance(enrolledCourses);
        }
    }

    @Override
    public int getItemCount() {
        return 3; // Three tabs: Enrolled, Completed, Alerts
    }
}