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
import com.quizora.app.databinding.ActivityAdminGroupStudentSelectionBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AdminGroupStudentSelectionActivity extends AppCompatActivity {
    public static final String EXTRA_GROUP_ID = "extra_group_id";
    public static final String EXTRA_GROUP_NAME = "extra_group_name";

    private SelectionAdapter adapter;
    private AdminRepository adminRepository;
    private ActivityAdminGroupStudentSelectionBinding binding;
    private int groupId;
    private String groupName;

    private final List<UserModel> allStudents = new ArrayList<>();
    private final List<UserModel> displayedStudents = new ArrayList<>();
    private final Set<Integer> selectedStudentIds = new HashSet<>();
    private final List<ClassModel> availableClasses = new ArrayList<>();
    private String selectedClassFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminGroupStudentSelectionBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);

        this.groupId = getIntent().getIntExtra(EXTRA_GROUP_ID, 0);
        this.groupName = getIntent().getStringExtra(EXTRA_GROUP_NAME);
        if (this.groupName != null && !this.groupName.trim().isEmpty()) {
            this.binding.toolbarGroupSelection.setTitle("Select Members: " + this.groupName);
        } else {
            this.binding.toolbarGroupSelection.setTitle("Select Group Members");
        }

        this.binding.toolbarGroupSelection.setNavigationOnClickListener(v -> finish());
        this.binding.btnCancelGroupSelection.setOnClickListener(v -> finish());
        this.binding.btnSaveGroupSelection.setOnClickListener(v -> saveGroupMembers());

        this.adapter = new SelectionAdapter();
        this.binding.rvSelectStudents.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvSelectStudents.setAdapter(this.adapter);

        this.binding.etSearchSelection.addTextChangedListener(new TextWatcher() {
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
        this.binding.chipGroupClassFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipClassAll || checkedId == View.NO_ID) {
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
                if (isFinishing() || data == null) return;
                availableClasses.clear();
                availableClasses.addAll(data);
                populateClassChips();
            }

            @Override
            public void onError(String errorCode, String message) {
                // Keep default "All Classes" chip
            }
        });
    }

    private void populateClassChips() {
        // Keep the first chip (All Classes)
        View allChip = binding.chipGroupClassFilter.findViewById(R.id.chipClassAll);
        binding.chipGroupClassFilter.removeAllViews();
        if (allChip != null) {
            binding.chipGroupClassFilter.addView(allChip);
        } else {
            Chip chipAll = new Chip(this);
            chipAll.setId(R.id.chipClassAll);
            chipAll.setText("All Classes");
            chipAll.setCheckable(true);
            chipAll.setChecked(true);
            binding.chipGroupClassFilter.addView(chipAll);
        }

        for (ClassModel cm : availableClasses) {
            if (cm == null || cm.getClassName() == null) continue;
            Chip chip = new Chip(this);
            chip.setText(cm.getClassName());
            chip.setTag(cm.getClassName());
            chip.setCheckable(true);
            binding.chipGroupClassFilter.addView(chip);
        }
    }

    private void loadData() {
        this.binding.pbSelectionLoading.setVisibility(View.VISIBLE);
        this.adminRepository.getGroupMembers(this.groupId, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                selectedStudentIds.clear();
                if (data != null && data.containsKey("members")) {
                    Object membersObj = data.get("members");
                    if (membersObj instanceof List) {
                        for (Object item : (List<?>) membersObj) {
                            if (item instanceof Map) {
                                Map<?, ?> memberMap = (Map<?, ?>) item;
                                int sid = 0;
                                if (memberMap.get("student_id") instanceof Number) {
                                    sid = ((Number) memberMap.get("student_id")).intValue();
                                } else if (memberMap.get("id") instanceof Number) {
                                    sid = ((Number) memberMap.get("id")).intValue();
                                }
                                if (sid > 0) {
                                    selectedStudentIds.add(sid);
                                }
                            }
                        }
                    }
                }
                updateCountLabel();
                loadAllStudents();
            }

            @Override
            public void onError(String errorCode, String message) {
                loadAllStudents();
            }
        });
    }

    private void loadAllStudents() {
        this.adminRepository.getStudents("APPROVED", null, new AdminRepository.ApiCallback<List<UserModel>>() {
            @Override
            public void onSuccess(List<UserModel> data, String message) {
                if (isFinishing()) return;
                binding.pbSelectionLoading.setVisibility(View.GONE);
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
                binding.pbSelectionLoading.setVisibility(View.GONE);
                binding.tvEmptySelection.setText(message != null ? message : "Failed to load students.");
                binding.tvEmptySelection.setVisibility(View.VISIBLE);
            }
        });
    }

    private void applyFilters() {
        String query = binding.etSearchSelection.getText() != null
                ? binding.etSearchSelection.getText().toString().trim().toLowerCase(Locale.getDefault())
                : "";

        displayedStudents.clear();
        for (UserModel student : allStudents) {
            if (student == null) continue;

            // Class filter check
            if (!"ALL".equalsIgnoreCase(selectedClassFilter)) {
                String studentClass = student.getClassName();
                if (studentClass == null || !studentClass.equalsIgnoreCase(selectedClassFilter)) {
                    continue;
                }
            }

            // Text search query check
            if (!query.isEmpty()) {
                String name = student.getFullName() != null ? student.getFullName().toLowerCase(Locale.getDefault()) : "";
                String email = student.getEmail() != null ? student.getEmail().toLowerCase(Locale.getDefault()) : "";
                String cName = student.getClassName() != null ? student.getClassName().toLowerCase(Locale.getDefault()) : "";
                if (!name.contains(query) && !email.contains(query) && !cName.contains(query)) {
                    continue;
                }
            }

            displayedStudents.add(student);
        }

        adapter.notifyDataSetChanged();
        if (displayedStudents.isEmpty()) {
            binding.tvEmptySelection.setText("No students match your search or filter.");
            binding.tvEmptySelection.setVisibility(View.VISIBLE);
        } else {
            binding.tvEmptySelection.setVisibility(View.GONE);
        }
    }

    private void updateCountLabel() {
        int count = this.selectedStudentIds.size();
        String text = count + (count == 1 ? " student selected" : " students selected");
        this.binding.tvSelectedCount.setText(text);
    }

    private void saveGroupMembers() {
        this.binding.pbSelectionLoading.setVisibility(View.VISIBLE);
        this.binding.btnSaveGroupSelection.setEnabled(false);
        this.binding.btnCancelGroupSelection.setEnabled(false);

        List<Integer> ids = new ArrayList<>(this.selectedStudentIds);
        this.adminRepository.setGroupMembers(this.groupId, ids, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                binding.pbSelectionLoading.setVisibility(View.GONE);
                binding.btnSaveGroupSelection.setEnabled(true);
                binding.btnCancelGroupSelection.setEnabled(true);
                Toast.makeText(AdminGroupStudentSelectionActivity.this, "Group members updated successfully.", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbSelectionLoading.setVisibility(View.GONE);
                binding.btnSaveGroupSelection.setEnabled(true);
                binding.btnCancelGroupSelection.setEnabled(true);
                Toast.makeText(AdminGroupStudentSelectionActivity.this, "Error saving members: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    public class SelectionAdapter extends RecyclerView.Adapter<SelectionAdapter.ViewHolder> {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_select_student, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(final ViewHolder holder, int position) {
            UserModel student = displayedStudents.get(position);
            final int studentId = student.getId();

            holder.tvName.setText(student.getFullName());
            holder.tvEmail.setText(student.getEmail());
            holder.tvClass.setText(student.getClassName() != null && !student.getClassName().isEmpty()
                    ? "Class: " + student.getClassName()
                    : "Class: Unassigned");

            holder.checkBox.setOnCheckedChangeListener(null);
            holder.checkBox.setChecked(selectedStudentIds.contains(studentId));

            View.OnClickListener toggleListener = v -> {
                boolean willCheck = !selectedStudentIds.contains(studentId);
                if (willCheck) {
                    selectedStudentIds.add(studentId);
                } else {
                    selectedStudentIds.remove(studentId);
                }
                holder.checkBox.setChecked(willCheck);
                updateCountLabel();
            };

            holder.itemView.setOnClickListener(toggleListener);
            holder.checkBox.setOnClickListener(toggleListener);
        }

        @Override
        public int getItemCount() {
            return displayedStudents.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            MaterialCheckBox checkBox;
            TextView tvClass;
            TextView tvEmail;
            TextView tvName;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvName = itemView.findViewById(R.id.tvSelectStudentName);
                this.tvEmail = itemView.findViewById(R.id.tvSelectStudentEmail);
                this.tvClass = itemView.findViewById(R.id.tvSelectStudentClass);
                this.checkBox = itemView.findViewById(R.id.cbSelectStudent);
            }
        }
    }
}
