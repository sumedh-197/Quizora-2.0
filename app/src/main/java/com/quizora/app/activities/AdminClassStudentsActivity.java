package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.adapters.AdminStudentAdapter;
import com.quizora.app.databinding.ActivityAdminClassStudentsBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;

public class AdminClassStudentsActivity extends AppCompatActivity {

    public static final String EXTRA_CLASS_ID = "extra_class_id";
    public static final String EXTRA_CLASS_NAME = "extra_class_name";
    public static final String EXTRA_ACADEMIC_YEAR = "extra_academic_year";
    public static final String EXTRA_DEPARTMENT = "extra_department";
    public static final String EXTRA_STUDENT_COUNT = "extra_student_count";

    private ActivityAdminClassStudentsBinding binding;
    private AdminRepository adminRepository;
    private AdminStudentAdapter adapter;
    private int classId;
    private String className;
    private String academicYear;
    private String department;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminClassStudentsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        classId = getIntent().getIntExtra(EXTRA_CLASS_ID, 0);
        className = getIntent().getStringExtra(EXTRA_CLASS_NAME);
        academicYear = getIntent().getStringExtra(EXTRA_ACADEMIC_YEAR);
        department = getIntent().getStringExtra(EXTRA_DEPARTMENT);
        int studentCount = getIntent().getIntExtra(EXTRA_STUDENT_COUNT, 0);

        binding.toolbarClassStudents.setTitle(className != null ? className : "Class Students");
        binding.toolbarClassStudents.setNavigationOnClickListener(v -> finish());

        binding.tvHeaderClassName.setText(className != null ? className : "Academic Class");
        binding.tvHeaderAcademicYear.setText("Academic Year: " + (academicYear != null ? academicYear : "--"));
        binding.tvHeaderDepartment.setText("Department: " + (department != null && !department.isEmpty() ? department : "General"));
        binding.tvHeaderStudentCount.setText(studentCount + (studentCount == 1 ? " Student" : " Students"));

        adapter = new AdminStudentAdapter(new AdminStudentAdapter.OnStudentActionListener() {
            @Override
            public void onApprove(UserModel student) {
                // Not primary action in class roster
            }

            @Override
            public void onReject(UserModel student) {
                // Not primary action in class roster
            }

            @Override
            public void onStudentClick(UserModel student) {
                if (student != null && student.getId() > 0) {
                    Intent intent = new Intent(AdminClassStudentsActivity.this, StudentDetailsActivity.class);
                    intent.putExtra(StudentDetailsActivity.EXTRA_STUDENT_ID, student.getId());
                    startActivity(intent);
                }
            }
        });

        binding.rvClassStudents.setLayoutManager(new LinearLayoutManager(this));
        binding.rvClassStudents.setAdapter(adapter);

        binding.etClassStudentSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s != null ? s.toString().trim() : "";
                adapter.applyFilter(query, "ALL");
                updateEmptyState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnRetryClassStudents.setOnClickListener(v -> loadStudents());

        loadStudents();
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            binding.layoutEmptyClassStudents.setVisibility(View.VISIBLE);
            binding.rvClassStudents.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyClassStudents.setVisibility(View.GONE);
            binding.rvClassStudents.setVisibility(View.VISIBLE);
        }
    }

    private void loadStudents() {
        if (classId <= 0) {
            binding.layoutErrorClassStudents.setVisibility(View.VISIBLE);
            binding.tvClassStudentsError.setText("Invalid class ID.");
            return;
        }

        binding.pbClassStudentsLoading.setVisibility(View.VISIBLE);
        binding.layoutErrorClassStudents.setVisibility(View.GONE);
        binding.layoutEmptyClassStudents.setVisibility(View.GONE);

        adminRepository.getStudents("ALL", classId, new AdminRepository.ApiCallback<List<UserModel>>() {
            @Override
            public void onSuccess(List<UserModel> data, String message) {
                binding.pbClassStudentsLoading.setVisibility(View.GONE);
                if (data != null && !data.isEmpty()) {
                    binding.tvHeaderStudentCount.setText(data.size() + (data.size() == 1 ? " Student" : " Students"));
                    adapter.setData(data);
                    binding.layoutEmptyClassStudents.setVisibility(View.GONE);
                    binding.rvClassStudents.setVisibility(View.VISIBLE);
                } else {
                    binding.tvHeaderStudentCount.setText("0 Students");
                    adapter.setData(new ArrayList<>());
                    binding.layoutEmptyClassStudents.setVisibility(View.VISIBLE);
                    binding.rvClassStudents.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbClassStudentsLoading.setVisibility(View.GONE);
                binding.layoutErrorClassStudents.setVisibility(View.VISIBLE);
                binding.tvClassStudentsError.setText(message != null ? message : "Failed to load class roster.");
            }
        });
    }
}
