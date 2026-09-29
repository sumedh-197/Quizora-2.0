package com.quizora.app.fragments.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.adapters.AdminClassAdapter;
import com.quizora.app.databinding.DialogCreateClassBinding;
import com.quizora.app.databinding.FragmentAdminClassesBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.repository.AdminRepository;

import java.util.List;
import java.util.Map;

public class AdminClassesFragment extends Fragment {

    private FragmentAdminClassesBinding binding;
    private AdminRepository adminRepository;
    private AdminClassAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminClassesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adminRepository = new AdminRepository(requireContext());

        adapter = new AdminClassAdapter(classModel -> {
            Toast.makeText(requireContext(), classModel.getClassName() + " (" + classModel.getAcademicYear() + ") - " + classModel.getStudentCount() + " students enrolled", Toast.LENGTH_SHORT).show();
        });

        binding.rvClassesList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvClassesList.setAdapter(adapter);

        binding.btnAddNewClass.setOnClickListener(v -> showCreateClassDialog());
        binding.btnRetryClasses.setOnClickListener(v -> loadClasses());

        loadClasses();
    }

    private void loadClasses() {
        binding.pbClassesLoading.setVisibility(View.VISIBLE);
        binding.errorViewClasses.setVisibility(View.GONE);
        binding.tvEmptyClasses.setVisibility(View.GONE);

        adminRepository.getClasses(new AdminRepository.ApiCallback<List<ClassModel>>() {
            @Override
            public void onSuccess(List<ClassModel> data, String message) {
                if (!isAdded()) return;

                binding.pbClassesLoading.setVisibility(View.GONE);
                binding.errorViewClasses.setVisibility(View.GONE);

                if (data != null && !data.isEmpty()) {
                    adapter.setItems(data);
                    binding.tvEmptyClasses.setVisibility(View.GONE);
                    binding.rvClassesList.setVisibility(View.VISIBLE);
                } else {
                    binding.tvEmptyClasses.setVisibility(View.VISIBLE);
                    binding.rvClassesList.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;

                binding.pbClassesLoading.setVisibility(View.GONE);
                binding.rvClassesList.setVisibility(View.GONE);
                binding.errorViewClasses.setVisibility(View.VISIBLE);
                binding.tvClassesError.setText(message != null ? message : "Failed to load classes.");
            }
        });
    }

    private void showCreateClassDialog() {
        DialogCreateClassBinding dialogBinding = DialogCreateClassBinding.inflate(getLayoutInflater());

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogBinding.getRoot())
                .setPositiveButton("Create Class", null) // Overridden below to prevent auto-dismiss on validation error
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(di -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String className = dialogBinding.etNewClassName.getText().toString().trim();
                String academicYear = dialogBinding.etNewAcademicYear.getText().toString().trim();
                String dept = dialogBinding.etNewDepartment.getText().toString().trim();

                boolean valid = true;
                if (className.isEmpty()) {
                    dialogBinding.tilNewClassName.setError("Class name is required");
                    valid = false;
                } else {
                    dialogBinding.tilNewClassName.setError(null);
                }

                if (academicYear.isEmpty()) {
                    dialogBinding.tilNewAcademicYear.setError("Academic year is required (e.g. 2026-2027)");
                    valid = false;
                } else {
                    dialogBinding.tilNewAcademicYear.setError(null);
                }

                if (!valid) return;

                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                adminRepository.createClass(className, academicYear, dept, true, new AdminRepository.ApiCallback<Map<String, Object>>() {
                    @Override
                    public void onSuccess(Map<String, Object> data, String message) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), message != null ? message : "Class created successfully.", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadClasses();
                    }

                    @Override
                    public void onError(String errorCode, String message) {
                        if (!isAdded()) return;
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                        Toast.makeText(requireContext(), "Creation failed: " + message, Toast.LENGTH_LONG).show();
                    }
                });
            });
        });

        dialog.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadClasses();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
