package com.quizora.app.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.activities.StudentDetailsActivity;
import com.quizora.app.adapters.AdminStudentAdapter;
import com.quizora.app.databinding.FragmentAdminStudentsBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;

import java.util.List;
import java.util.Map;

public class AdminStudentsFragment extends Fragment {

    private static final String ARG_INITIAL_FILTER = "arg_initial_filter";

    private FragmentAdminStudentsBinding binding;
    private AdminRepository adminRepository;
    private AdminStudentAdapter adapter;
    private String currentStatusFilter = "ALL";
    private String currentSearchQuery = "";

    private Integer currentClassFilterId = null;
    private final List<com.quizora.app.models.ClassModel> classList = new java.util.ArrayList<>();

    public static AdminStudentsFragment newInstance(String initialFilter) {
        AdminStudentsFragment fragment = new AdminStudentsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_INITIAL_FILTER, initialFilter);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminStudentsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adminRepository = new AdminRepository(requireContext());

        if (getArguments() != null && getArguments().containsKey(ARG_INITIAL_FILTER)) {
            currentStatusFilter = getArguments().getString(ARG_INITIAL_FILTER, "ALL");
        }

        adapter = new AdminStudentAdapter(new AdminStudentAdapter.OnStudentActionListener() {
            @Override
            public void onStudentClick(UserModel student) {
                Intent intent = new Intent(requireContext(), StudentDetailsActivity.class);
                intent.putExtra(StudentDetailsActivity.EXTRA_STUDENT_ID, student.getId());
                startActivity(intent);
            }

            @Override
            public void onApprove(UserModel student) {
                showApproveConfirmation(student);
            }

            @Override
            public void onReject(UserModel student) {
                showRejectConfirmation(student);
            }
        });

        binding.rvStudentsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvStudentsList.setAdapter(adapter);

        // Search text watcher
        binding.etStudentSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString();
                filterAndRender();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Filter button listeners
        binding.btnFilterAll.setOnClickListener(v -> setFilter("ALL"));
        binding.btnFilterActive.setOnClickListener(v -> setFilter("ACTIVE"));
        binding.btnFilterInactive.setOnClickListener(v -> setFilter("INACTIVE"));
        binding.btnFilterPending.setOnClickListener(v -> setFilter("PENDING"));

        binding.btnSortStudents.setOnClickListener(v -> showSortDialog());
        binding.btnRetryStudents.setOnClickListener(v -> {
            loadClassesForFilter();
            loadStudents();
        });

        updateFilterButtonsUI();
        loadClassesForFilter();
        loadStudents();
    }

    private void loadClassesForFilter() {
        adminRepository.getClasses(new AdminRepository.ApiCallback<List<com.quizora.app.models.ClassModel>>() {
            @Override
            public void onSuccess(List<com.quizora.app.models.ClassModel> data, String message) {
                if (!isAdded()) return;
                classList.clear();
                List<String> classNames = new java.util.ArrayList<>();
                classNames.add("All Classes");
                if (data != null && !data.isEmpty()) {
                    classList.addAll(data);
                    for (com.quizora.app.models.ClassModel c : classList) {
                        classNames.add(c.getClassName() + " (" + c.getAcademicYear() + ")");
                    }
                }
                android.widget.ArrayAdapter<String> spinnerAdapter = new android.widget.ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_dropdown_item,
                        classNames
                );
                binding.spinnerStudentClassFilter.setAdapter(spinnerAdapter);
                binding.spinnerStudentClassFilter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        if (position == 0) {
                            currentClassFilterId = null;
                        } else if (position - 1 < classList.size()) {
                            currentClassFilterId = classList.get(position - 1).getId();
                        }
                        filterAndRender();
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) {}
                });
            }

            @Override
            public void onError(String errorCode, String message) {
                // Non-fatal: if classes fail to load, default to All Classes
            }
        });
    }

    private void showSortDialog() {
        String[] options = {"Name (A to Z)", "Name (Z to A)", "Class", "Status"};
        int selectedIndex = 0;
        AdminStudentAdapter.SortOption current = adapter.getCurrentSort();
        if (current == AdminStudentAdapter.SortOption.NAME_DESC) selectedIndex = 1;
        else if (current == AdminStudentAdapter.SortOption.CLASS_NAME) selectedIndex = 2;
        else if (current == AdminStudentAdapter.SortOption.STATUS) selectedIndex = 3;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sort Students")
                .setSingleChoiceItems(options, selectedIndex, (dialog, which) -> {
                    dialog.dismiss();
                    switch (which) {
                        case 1:
                            adapter.setSortOption(AdminStudentAdapter.SortOption.NAME_DESC);
                            break;
                        case 2:
                            adapter.setSortOption(AdminStudentAdapter.SortOption.CLASS_NAME);
                            break;
                        case 3:
                            adapter.setSortOption(AdminStudentAdapter.SortOption.STATUS);
                            break;
                        case 0:
                        default:
                            adapter.setSortOption(AdminStudentAdapter.SortOption.NAME_ASC);
                            break;
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void setFilter(String filter) {
        currentStatusFilter = filter;
        updateFilterButtonsUI();
        filterAndRender();
    }

    private void updateFilterButtonsUI() {
        binding.btnFilterAll.setStrokeColorResource("ALL".equalsIgnoreCase(currentStatusFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnFilterActive.setStrokeColorResource("ACTIVE".equalsIgnoreCase(currentStatusFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnFilterInactive.setStrokeColorResource("INACTIVE".equalsIgnoreCase(currentStatusFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnFilterPending.setStrokeColorResource("PENDING".equalsIgnoreCase(currentStatusFilter) ? R.color.brand_primary : R.color.border_light);
    }

    private void loadStudents() {
        binding.pbStudentsLoading.setVisibility(View.VISIBLE);
        binding.errorViewStudents.setVisibility(View.GONE);
        binding.tvEmptyStudents.setVisibility(View.GONE);

        adminRepository.getStudents(null, null, new AdminRepository.ApiCallback<List<UserModel>>() {
            @Override
            public void onSuccess(List<UserModel> data, String message) {
                if (!isAdded()) return;

                binding.pbStudentsLoading.setVisibility(View.GONE);
                binding.errorViewStudents.setVisibility(View.GONE);

                adapter.setData(data);
                filterAndRender();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;

                binding.pbStudentsLoading.setVisibility(View.GONE);
                binding.errorViewStudents.setVisibility(View.VISIBLE);
                binding.tvStudentsError.setText(message != null ? message : "Failed to load students list.");
            }
        });
    }

    private void filterAndRender() {
        adapter.applyFilter(currentSearchQuery, currentStatusFilter, currentClassFilterId);
        if (adapter.getFilteredCount() == 0) {
            binding.tvEmptyStudents.setVisibility(View.VISIBLE);
            binding.rvStudentsList.setVisibility(View.GONE);
        } else {
            binding.tvEmptyStudents.setVisibility(View.GONE);
            binding.rvStudentsList.setVisibility(View.VISIBLE);
        }
    }

    private void showApproveConfirmation(UserModel student) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Approve Registration")
                .setMessage("Approve account for " + student.getFullName() + "?")
                .setPositiveButton("Approve", (dialog, which) -> {
                    binding.pbStudentsLoading.setVisibility(View.VISIBLE);
                    adminRepository.approveStudent(student.getId(), new AdminRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), message != null ? message : "Student approved.", Toast.LENGTH_SHORT).show();
                            loadStudents();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (!isAdded()) return;
                            binding.pbStudentsLoading.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Approval failed: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showRejectConfirmation(UserModel student) {
        final EditText etReason = new EditText(requireContext());
        etReason.setHint("Provide reason for rejection (min 3 chars)");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        int margin = (int) (16 * getResources().getDisplayMetrics().density);
        lp.setMargins(margin, margin, margin, margin);
        etReason.setLayoutParams(lp);

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.addView(etReason);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Reject Registration")
                .setMessage("Enter rejection reason for " + student.getFullName() + ":")
                .setView(container)
                .setPositiveButton("Reject Account", (dialog, which) -> {
                    String reason = etReason.getText().toString().trim();
                    if (reason.length() < 3) {
                        Toast.makeText(requireContext(), "Rejection reason must be at least 3 characters", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    binding.pbStudentsLoading.setVisibility(View.VISIBLE);
                    adminRepository.rejectStudent(student.getId(), reason, new AdminRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), message != null ? message : "Student rejected.", Toast.LENGTH_SHORT).show();
                            loadStudents();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (!isAdded()) return;
                            binding.pbStudentsLoading.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Rejection failed: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStudents();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
