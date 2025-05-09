package com.example.gurukul;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class EnrolledFragment extends Fragment {

    private RecyclerView recyclerView;
    private EnrolledCourseAdapter adapter;
    private List<EnrolledCourse> courseList = new ArrayList<>();
    private TextView tvNoCourses;

    private static final String ARG_COURSES = "enrolled_courses";

    // Factory method to create a new instance of the fragment with course data
    public static EnrolledFragment newInstance(List<EnrolledCourse> courses) {
        EnrolledFragment fragment = new EnrolledFragment();
        Bundle args = new Bundle();
        args.putParcelableArrayList(ARG_COURSES, new ArrayList<>(courses));
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_enrolled, container, false);

        recyclerView = view.findViewById(R.id.recyclerEnrolledCourses);
        tvNoCourses = view.findViewById(R.id.tvNoCourses); // Assuming you have this TextView for empty state

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // Get courses from arguments if available
        if (getArguments() != null) {
            ArrayList<EnrolledCourse> courses = getArguments().getParcelableArrayList(ARG_COURSES);
            if (courses != null && !courses.isEmpty()) {
                courseList.clear();
                courseList.addAll(courses);
                tvNoCourses.setVisibility(View.GONE);
            } else {
                tvNoCourses.setVisibility(View.VISIBLE);
            }
        } else {
            tvNoCourses.setVisibility(View.VISIBLE);
        }

        // Set up the adapter
        adapter = new EnrolledCourseAdapter(getContext(), courseList);
        recyclerView.setAdapter(adapter);

        return view;
    }
}