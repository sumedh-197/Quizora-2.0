package com.quizora.app.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.chip.Chip;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminAssignStudentsBinding;
import com.quizora.app.models.AdminAssignmentModel;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AdminAssignStudentsActivity extends AppCompatActivity {
    public static final String EXTRA_TEST_ID = "extra_test_id";
    public static final String EXTRA_TEST_TITLE = "extra_test_title";

    private ActivityAdminAssignStudentsBinding binding;
    private AdminRepository adminRepository;
    private int testId;
    private String testTitle;

    private AssignAdapter adapter;
    private final List<UserModel> allStudents = new ArrayList<>();
    private final List<UserModel> displayedStudents = new ArrayList<>();
    private final Set<Integer> selectedStudentIds = new HashSet<>();
    private final Set<Integer> alreadyAssignedStudentIds = new HashSet<>();
    private final List<ClassModel> availableClasses = new ArrayList<>();
    private String selectedClassFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminAssignStudentsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.adminRepository = new AdminRepository(this);
        this.testId = getIntent().getIntExtra(EXTRA_TEST_ID, 0);
        this.testTitle = getIntent().getStringExtra(EXTRA_TEST_TITLE);

        if (this.testTitle != null && !this.testTitle.trim().isEmpty()) {
            this.binding.toolbarAssignStudents.setTitle("Assign: " + this.testTitle);
        } else {
            this.binding.toolbarAssignStudents.setTitle("Assign Students to Test");
        }

        this.binding.toolbarAssignStudents.setNavigationOnClickListener(v -> finish());
        this.binding.btnCancelAssign.setOnClickListener(v -> finish());
        this.binding.btnSubmitAssignSelected.setOnClickListener(v -> submitAssignment());

        this.adapter = new AssignAdapter();
        this.binding.rvAssignStudents.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvAssignStudents.setAdapter(this.adapter);

        this.binding.btnToggleSelectAll.setOnClickListener(v -> toggleSelectAll());

        this.binding.etSearchAssign.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        setupClassFilterChips();
        loadData();
    }

    private void setupClassFilterChips() {
        this.binding.chipGroupAssignClassFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipAssignClassAll || checkedId == View.NO_ID) {
                selectedClassFilter = "ALL";
            } else {
                Chip chip = group.findViewById(checkedId);
                if (chip != null && chip.getTag() != null) {
                    selectedClassFilter = String.valueOf(chip.getTag());
                } else {
                    selectedClassFilter = "ALL";
                }
            }
            applyFilters();
        });

        // Load classes to dynamically populate chips
        this.adminRepository.getClasses(new AdminRepository.ApiCallback<List<ClassModel>>() {
            @Override
            public void onSuccess(List<ClassModel> data, String message) {
                if (isFinishing()) return;
                availableClasses.clear();
                if (data != null) {
                    availableClasses.addAll(data);
                    for (ClassModel c : availableClasses) {
                        Chip chip = new Chip(AdminAssignStudentsActivity.this);
                        chip.setText(c.getName() + " (" + c.getAcademicYear() + ")");
                        chip.setTag(String.valueOf(c.getId()));
                        chip.setCheckable(true);
                        chip.setClickable(true);
                        chip.setTextSize(12);
                        binding.chipGroupAssignClassFilter.addView(chip);
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                // Classes filter optional fallback
            }
        });
    }

    private void loadData() {
        this.binding.pbAssignStudentsLoading.setVisibility(View.VISIBLE);
        this.binding.tvEmptyAssignStudents.setVisibility(View.GONE);
        this.binding.btnSubmitAssignSelected.setEnabled(false);

        // First load existing assignments to identify already assigned students
        this.adminRepository.getTestAssignments(this.testId, new AdminRepository.ApiCallback<List<AdminAssignmentModel>>() {
            @Override
            public void onSuccess(List<AdminAssignmentModel> assignments, String message) {
                alreadyAssignedStudentIds.clear();
                selectedStudentIds.clear();
                if (assignments != null) {
                    for (AdminAssignmentModel a : assignments) {
                        alreadyAssignedStudentIds.add(a.getStudentId());
                    }
                }
                loadApprovedStudents();
            }

            @Override
            public void onError(String errorCode, String message) {
                loadApprovedStudents();
            }
        });
    }

    private void loadApprovedStudents() {
        this.adminRepository.getStudents("APPROVED", null, new AdminRepository.ApiCallback<List<UserModel>>() {
            @Override
            public void onSuccess(List<UserModel> data, String message) {
                if (isFinishing()) return;
                binding.pbAssignStudentsLoading.setVisibility(View.GONE);
                allStudents.clear();
                if (data != null) {
                    for (UserModel u : data) {
                        if (u != null && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                            allStudents.add(u);
                        }
                    }
                }
                applyFilters();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbAssignStudentsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminAssignStudentsActivity.this, "Failed to load students: " + message, Toast.LENGTH_LONG).show();
                applyFilters();
            }
        });
    }

    private void applyFilters() {
        String query = binding.etSearchAssign.getText() != null
                ? binding.etSearchAssign.getText().toString().trim().toLowerCase(Locale.getDefault())
                : "";

        displayedStudents.clear();
        for (UserModel s : allStudents) {
            boolean matchesClass = true;
            if (!"ALL".equalsIgnoreCase(selectedClassFilter)) {
                try {
                    int targetClassId = Integer.parseInt(selectedClassFilter);
                    matchesClass = (s.getClassId() == targetClassId);
                } catch (NumberFormatException ignored) {}
            }

            boolean matchesSearch = true;
            if (!query.isEmpty()) {
                String fullName = s.getFullName().toLowerCase(Locale.getDefault());
                String email = s.getEmail().toLowerCase(Locale.getDefault());
                String className = s.getClassName() != null ? s.getClassName().toLowerCase(Locale.getDefault()) : "";
                matchesSearch = fullName.contains(query) || email.contains(query) || className.contains(query);
            }

            if (matchesClass && matchesSearch) {
                displayedStudents.add(s);
            }
        }

        adapter.notifyDataSetChanged();
        updateSelectionCounter();

        if (displayedStudents.isEmpty()) {
            binding.tvEmptyAssignStudents.setVisibility(View.VISIBLE);
            binding.tvEmptyAssignStudents.setText("No students match the selected filter/search.");
        } else {
            binding.tvEmptyAssignStudents.setVisibility(View.GONE);
        }

        binding.tvFilterSummary.setText("Showing " + displayedStudents.size() + " of " + allStudents.size() + " student(s)");
        updateToggleAllButtonText();
    }

    private void updateToggleAllButtonText() {
        int unassignedCount = 0;
        int selectedUnassignedCount = 0;
        for (UserModel s : displayedStudents) {
            if (!alreadyAssignedStudentIds.contains(s.getId())) {
                unassignedCount++;
                if (selectedStudentIds.contains(s.getId())) {
                    selectedUnassignedCount++;
                }
            }
        }
        if (unassignedCount == 0) {
            binding.btnToggleSelectAll.setText("All Assigned");
            binding.btnToggleSelectAll.setEnabled(false);
        } else {
            binding.btnToggleSelectAll.setEnabled(true);
            binding.btnToggleSelectAll.setText(selectedUnassignedCount == unassignedCount ? "Deselect All" : "Select All");
        }
    }

    private void toggleSelectAll() {
        int unassignedCount = 0;
        int selectedUnassignedCount = 0;
        for (UserModel s : displayedStudents) {
            if (!alreadyAssignedStudentIds.contains(s.getId())) {
                unassignedCount++;
                if (selectedStudentIds.contains(s.getId())) {
                    selectedUnassignedCount++;
                }
            }
        }

        boolean allSelected = (unassignedCount > 0 && selectedUnassignedCount == unassignedCount);
        if (allSelected) {
            for (UserModel s : displayedStudents) {
                if (!alreadyAssignedStudentIds.contains(s.getId())) {
                    selectedStudentIds.remove(s.getId());
                }
            }
        } else {
            for (UserModel s : displayedStudents) {
                if (!alreadyAssignedStudentIds.contains(s.getId())) {
                    selectedStudentIds.add(s.getId());
                }
            }
        }

        adapter.notifyDataSetChanged();
        updateSelectionCounter();
        updateToggleAllButtonText();
    }

    private void updateSelectionCounter() {
        int count = selectedStudentIds.size();
        binding.tvAssignSelectedCount.setText(count + " student(s) selected to assign");
        binding.btnSubmitAssignSelected.setEnabled(count > 0);
    }

    private void submitAssignment() {
        List<Integer> ids = new ArrayList<>();
        for (Integer id : selectedStudentIds) {
            if (!alreadyAssignedStudentIds.contains(id)) {
                ids.add(id);
            }
        }

        if (ids.isEmpty()) {
            Toast.makeText(this, "Please select at least one student to assign.", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.pbAssignStudentsLoading.setVisibility(View.VISIBLE);
        binding.btnSubmitAssignSelected.setEnabled(false);

        this.adminRepository.assignTestStudents(this.testId, ids, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                binding.pbAssignStudentsLoading.setVisibility(View.GONE);
                binding.btnSubmitAssignSelected.setEnabled(true);
                Toast.makeText(AdminAssignStudentsActivity.this, message != null ? message : "Students assigned successfully!", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbAssignStudentsLoading.setVisibility(View.GONE);
                binding.btnSubmitAssignSelected.setEnabled(true);
                Toast.makeText(AdminAssignStudentsActivity.this, "Assignment failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class AssignAdapter extends RecyclerView.Adapter<AssignAdapter.ViewHolder> {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_select_student, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            UserModel s = displayedStudents.get(position);
            holder.tvName.setText(s.getFullName());
            holder.tvEmail.setText(s.getEmail());

            String cName = s.getClassName() != null && !s.getClassName().isEmpty() ? s.getClassName() : "Not Enrolled";
            boolean isAssigned = alreadyAssignedStudentIds.contains(s.getId());

            holder.checkBox.setOnCheckedChangeListener(null);
            if (isAssigned) {
                holder.tvClass.setText(cName + " • Already Assigned");
                holder.tvClass.setTextColor(getResources().getColor(R.color.status_success));
                holder.checkBox.setChecked(true);
                holder.checkBox.setEnabled(false);
                holder.itemView.setOnClickListener(null);
            } else {
                holder.tvClass.setText(cName);
                holder.tvClass.setTextColor(getResources().getColor(R.color.brand_primary));
                holder.checkBox.setEnabled(true);
                holder.checkBox.setChecked(selectedStudentIds.contains(s.getId()));

                CompoundButton.OnCheckedChangeListener checkListener = (buttonView, isChecked) -> {
                    if (isChecked) {
                        selectedStudentIds.add(s.getId());
                    } else {
                        selectedStudentIds.remove(s.getId());
                    }
                    updateSelectionCounter();
                    updateToggleAllButtonText();
                };

                holder.checkBox.setOnCheckedChangeListener(checkListener);
                holder.itemView.setOnClickListener(v -> holder.checkBox.toggle());
            }
        }

        @Override
        public int getItemCount() {
            return displayedStudents.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvEmail, tvClass;
            MaterialCheckBox checkBox;

            ViewHolder(View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvSelectStudentName);
                tvEmail = itemView.findViewById(R.id.tvSelectStudentEmail);
                tvClass = itemView.findViewById(R.id.tvSelectStudentClass);
                checkBox = itemView.findViewById(R.id.cbSelectStudent);
            }
        }
    }
}
