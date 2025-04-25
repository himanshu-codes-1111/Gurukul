package com.example.gurukul

import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

class StudentFragment : Fragment(), StudentAdapter.OnStudentActionListener {

    private lateinit var recyclerStudents: RecyclerView
    private lateinit var adapter: StudentAdapter
    private val studentList = mutableListOf<StudentModel>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_student, container, false)

        recyclerStudents = view.findViewById(R.id.recyclerStudents)
        recyclerStudents.layoutManager = LinearLayoutManager(context)

        loadSampleStudents()

        adapter = StudentAdapter(requireContext(), studentList, this)
        recyclerStudents.adapter = adapter

        return view
    }

    private fun loadSampleStudents() {
        studentList.add(StudentModel("Aarav Mehta", "aarav.mehta@example.com"))
        studentList.add(StudentModel("Diya Sharma", "diya.sharma@example.com"))
        studentList.add(StudentModel("Kunal Verma", "kunal.verma@example.com"))
        studentList.add(StudentModel("Riya Kapoor", "riya.kapoor@example.com"))
        studentList.add(StudentModel("Ishaan Singh", "ishaan.singh@example.com"))
        studentList.add(StudentModel("Sneha Nair", "sneha.nair@example.com"))
        studentList.add(StudentModel("Vivaan Joshi", "vivaan.joshi@example.com"))
        studentList.add(StudentModel("Anika Reddy", "anika.reddy@example.com"))
        studentList.add(StudentModel("Tanishq Roy", "tanishq.roy@example.com"))
        studentList.add(StudentModel("Meher Khan", "meher.khan@example.com"))
    }

    override fun onDeleteStudent(position: Int) {
        studentList.removeAt(position)
        adapter.notifyItemRemoved(position)
        Toast.makeText(context, "Student deleted", Toast.LENGTH_SHORT).show()
    }
}
