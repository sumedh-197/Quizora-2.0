package com.quizora.app.fragments.admin;

import android.content.Intent;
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

        adapter = new AdminClassAdapter(new AdminClassAdapter.OnClassClickListener() {
            @Override
            public void onClassClick(ClassModel classModel) {
                if (classModel != null) {
                    Intent intent = new Intent(requireContext(), com.quizora.app.activities.AdminClassStudentsActivity.class);
                    intent.putExtra(com.quizora.app.activities.AdminClassStudentsActivity.EXTRA_CLASS_ID, classModel.getId());
                    intent.putExtra(com.quizora.app.activities.AdminClassStudentsActivity.EXTRA_CLASS_NAME, classModel.getClassName());
                    intent.putExtra(com.quizora.app.activities.AdminClassStudentsActivity.EXTRA_ACADEMIC_YEAR, classModel.getAcademicYear());
                    intent.putExtra(com.quizora.app.activities.AdminClassStudentsActivity.EXTRA_DEPARTMENT, classModel.getDepartment());
                    intent.putExtra(com.quizora.app.activities.AdminClassStudentsActivity.EXTRA_STUDENT_COUNT, classModel.getStudentCount() != null ? classModel.getStudentCount().intValue() : 0);
                    startActivity(intent);
                }
            }

            @Override
            public void onDeleteClick(ClassModel classModel) {
                confirmDeleteClass(classModel);
            }
        });

        binding.rvClassesList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvClassesList.setAdapter(adapter);

        binding.btnAddNewClass.setOnClickListener(v -> showCreateClassDialog());
        binding.btnRetryClasses.setOnClickListener(v -> loadClasses());

        loadClasses();
    }

    private void confirmDeleteClass(ClassModel classModel) {
        if (classModel == null) return;

        int count = classModel.getStudentCount() != null ? classModel.getStudentCount().intValue() : 0;
        String warningMsg = "Are you sure you want to delete class \"" + classModel.getClassName() + "\" (" + classModel.getAcademicYear() + ")?";
        if (count > 0) {
            warningMsg += "\n\nWarning: This class has " + count + " enrolled student(s). Deleting will only be allowed if there are no student, attempt, or promotion dependencies.";
        }
        warningMsg += "\n\nThis action requires your 4-digit Security PIN.";

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Class")
                .setMessage(warningMsg)
                .setPositiveButton("Proceed with PIN", (dialog, which) -> {
                    com.quizora.app.utils.PinAuthDialog.show(
                            requireContext(),
                            "Delete Academic Class",
                            "Class: " + classModel.getClassName() + " (" + classModel.getAcademicYear() + ")",
                            pin -> executeDeleteClass(classModel.getId(), pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executeDeleteClass(int classId, String pin) {
        binding.pbClassesLoading.setVisibility(View.VISIBLE);
        adminRepository.deleteClass(classId, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded()) return;
                binding.pbClassesLoading.setVisibility(View.GONE);
                Toast.makeText(requireContext(), message != null ? message : "Class deleted successfully.", Toast.LENGTH_SHORT).show();
                loadClasses();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                binding.pbClassesLoading.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Delete failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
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
                String pin = dialogBinding.etNewClassPin.getText().toString().trim();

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

                if (pin.length() != 4) {
                    dialogBinding.tilNewClassPin.setError("4-digit security PIN is required");
                    valid = false;
                } else {
                    dialogBinding.tilNewClassPin.setError(null);
                }

                if (!valid) return;

                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                adminRepository.createClass(className, academicYear, dept, true, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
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
