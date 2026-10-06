package com.quizora.app.activities;

import android.R;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityAdminClassPromotionBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminClassPromotionActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private ActivityAdminClassPromotionBinding binding;
    private HistoryAdapter historyAdapter;
    private final List<ClassModel> classesList = new ArrayList<>();
    private final List<Map<String, Object>> historyList = new ArrayList<>();

    // Student selection for promotion
    private List<Integer> selectedStudentIds = null; // null means all eligible in source class
    private List<UserModel> sourceClassStudents = new ArrayList<>();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminClassPromotionBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.adminRepository = new AdminRepository(this);
        this.binding.toolbarClassPromotion.setNavigationOnClickListener(v -> finish());

        this.historyAdapter = new HistoryAdapter();
        this.binding.rvPromotionHistory.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvPromotionHistory.setAdapter(this.historyAdapter);

        this.binding.spSourceClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Reset student filter when source class changes
                selectedStudentIds = null;
                binding.btnSelectStudentsForPromotion.setText("All Active Students in Class (Tap to select)");
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        this.binding.btnSelectStudentsForPromotion.setOnClickListener(v -> showStudentSelectionDialog());

        this.binding.btnExecutePromotion.setOnClickListener(v -> handleExecutePromotion());

        loadClasses();
        loadHistory();
    }

    private void showStudentSelectionDialog() {
        int sourcePos = this.binding.spSourceClass.getSelectedItemPosition();
        if (this.classesList.isEmpty() || sourcePos < 0) {
            Toast.makeText(this, "Please select a source class first.", Toast.LENGTH_SHORT).show();
            return;
        }

        final ClassModel source = this.classesList.get(sourcePos);
        binding.btnSelectStudentsForPromotion.setEnabled(false);

        adminRepository.getStudents("APPROVED", source.getId(), new AdminRepository.ApiCallback<List<UserModel>>() {
            @Override
            public void onSuccess(List<UserModel> students, String message) {
                if (isFinishing()) return;
                binding.btnSelectStudentsForPromotion.setEnabled(true);
                sourceClassStudents.clear();

                if (students != null) {
                    for (UserModel s : students) {
                        if ("ACTIVE".equalsIgnoreCase(s.getStatus())) {
                            sourceClassStudents.add(s);
                        }
                    }
                }

                if (sourceClassStudents.isEmpty()) {
                    Toast.makeText(AdminClassPromotionActivity.this, "No active approved students found in " + source.getName(), Toast.LENGTH_SHORT).show();
                    selectedStudentIds = null;
                    binding.btnSelectStudentsForPromotion.setText("No active students in class");
                    return;
                }

                final String[] studentLabels = new String[sourceClassStudents.size()];
                final boolean[] checkedItems = new boolean[sourceClassStudents.size()];

                for (int i = 0; i < sourceClassStudents.size(); i++) {
                    UserModel s = sourceClassStudents.get(i);
                    studentLabels[i] = s.getFullName() + " (" + s.getEmail() + ")";
                    if (selectedStudentIds == null) {
                        checkedItems[i] = true; // default all selected
                    } else {
                        checkedItems[i] = selectedStudentIds.contains(s.getId());
                    }
                }

                new AlertDialog.Builder(AdminClassPromotionActivity.this)
                        .setTitle("Select Students to Promote")
                        .setMultiChoiceItems(studentLabels, checkedItems, (dialog, which, isChecked) -> {
                            checkedItems[which] = isChecked;
                        })
                        .setPositiveButton("Confirm Selection", (dialog, which) -> {
                            List<Integer> chosen = new ArrayList<>();
                            for (int i = 0; i < checkedItems.length; i++) {
                                if (checkedItems[i]) {
                                    chosen.add(sourceClassStudents.get(i).getId());
                                }
                            }

                            if (chosen.isEmpty()) {
                                Toast.makeText(AdminClassPromotionActivity.this, "No students selected. Defaulting to all active students.", Toast.LENGTH_SHORT).show();
                                selectedStudentIds = null;
                                binding.btnSelectStudentsForPromotion.setText("All Active Students in Class (Tap to select)");
                            } else if (chosen.size() == sourceClassStudents.size()) {
                                selectedStudentIds = null; // all
                                binding.btnSelectStudentsForPromotion.setText("All " + chosen.size() + " Active Students in Class");
                            } else {
                                selectedStudentIds = chosen;
                                binding.btnSelectStudentsForPromotion.setText(chosen.size() + " of " + sourceClassStudents.size() + " students selected (Tap to change)");
                            }
                        })
                        .setNeutralButton("Select All", (dialog, which) -> {
                            selectedStudentIds = null;
                            binding.btnSelectStudentsForPromotion.setText("All " + sourceClassStudents.size() + " Active Students in Class");
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.btnSelectStudentsForPromotion.setEnabled(true);
                Toast.makeText(AdminClassPromotionActivity.this, "Failed to load class students: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadClasses() {
        this.adminRepository.getClasses(new AdminRepository.ApiCallback<List<ClassModel>>() {
            @Override
            public void onSuccess(List<ClassModel> data, String message) {
                AdminClassPromotionActivity.this.classesList.clear();
                if (data != null) {
                    AdminClassPromotionActivity.this.classesList.addAll(data);
                }
                List<String> names = new ArrayList<>();
                for (ClassModel c : AdminClassPromotionActivity.this.classesList) {
                    names.add(c.getName());
                }
                ArrayAdapter<String> sourceAdapter = new ArrayAdapter<>(AdminClassPromotionActivity.this, R.layout.simple_spinner_dropdown_item, names);
                AdminClassPromotionActivity.this.binding.spSourceClass.setAdapter((SpinnerAdapter) sourceAdapter);
                ArrayAdapter<String> targetAdapter = new ArrayAdapter<>(AdminClassPromotionActivity.this, R.layout.simple_spinner_dropdown_item, names);
                AdminClassPromotionActivity.this.binding.spTargetClass.setAdapter((SpinnerAdapter) targetAdapter);
                if (names.size() > 1) {
                    AdminClassPromotionActivity.this.binding.spTargetClass.setSelection(1);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                Toast.makeText(AdminClassPromotionActivity.this, "Failed to load classes: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void loadHistory() {
        this.adminRepository.getPromotionHistory(new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                AdminClassPromotionActivity.this.historyList.clear();
                if (data != null) {
                    Object obj = data.get("promotions");
                    if (obj == null) {
                        obj = data.get("history");
                    }
                    if (obj instanceof List) {
                        for (Object item : (List<?>) obj) {
                            if (item instanceof Map) {
                                AdminClassPromotionActivity.this.historyList.add((Map<String, Object>) item);
                            }
                        }
                    }
                }
                AdminClassPromotionActivity.this.historyAdapter.notifyDataSetChanged();
                boolean isEmpty = AdminClassPromotionActivity.this.historyList.isEmpty();
                if (isEmpty) {
                    AdminClassPromotionActivity.this.binding.tvEmptyHistory.setVisibility(View.VISIBLE);
                } else {
                    AdminClassPromotionActivity.this.binding.tvEmptyHistory.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                AdminClassPromotionActivity.this.binding.tvEmptyHistory.setText(message != null ? message : "No promotion history found.");
                AdminClassPromotionActivity.this.binding.tvEmptyHistory.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleExecutePromotion() {
        int sourcePos = this.binding.spSourceClass.getSelectedItemPosition();
        int targetPos = this.binding.spTargetClass.getSelectedItemPosition();
        if (this.classesList.isEmpty() || sourcePos < 0 || targetPos < 0) {
            Toast.makeText(this, "Please select source and target classes.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (sourcePos == targetPos) {
            Toast.makeText(this, "Source and Target class cannot be the same.", Toast.LENGTH_SHORT).show();
            return;
        }
        final ClassModel source = this.classesList.get(sourcePos);
        final ClassModel target = this.classesList.get(targetPos);
        final String note = this.binding.etPromotionNote.getText() != null ? this.binding.etPromotionNote.getText().toString().trim() : "";

        String targetDescription = (selectedStudentIds != null && !selectedStudentIds.isEmpty())
                ? (selectedStudentIds.size() + " selected student(s)")
                : "all active students";

        String srcYear = source.getAcademicYear() != null ? source.getAcademicYear() : "";
        String tgtYear = target.getAcademicYear() != null ? target.getAcademicYear() : "";
        String yearTransition = (!srcYear.isEmpty() && !tgtYear.isEmpty())
                ? "\nAcademic Year Transition: " + srcYear + " → " + tgtYear
                : "";

        String summaryMsg = "Source Class: " + source.getName() + (srcYear.isEmpty() ? "" : " (" + srcYear + ")")
                + "\nDestination Class: " + target.getName() + (tgtYear.isEmpty() ? "" : " (" + tgtYear + ")")
                + "\nAffected Students: " + targetDescription
                + yearTransition
                + "\n\nThis sensitive action requires your 4-digit Security PIN.";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirm Class Promotion")
                .setMessage(summaryMsg)
                .setPositiveButton("Proceed with PIN", (dialogInterface, i) -> {
                    com.quizora.app.utils.PinAuthDialog.show(
                            AdminClassPromotionActivity.this,
                            "Authorize Class Promotion",
                            "Promoting " + targetDescription + " from " + source.getName() + " to " + target.getName(),
                            pin -> executePromotion(source, target, note, pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executePromotion(ClassModel source, ClassModel target, String note, String pin) {
        // Prevent accidental duplicate submission
        this.binding.pbPromotionLoading.setVisibility(View.VISIBLE);
        this.binding.btnExecutePromotion.setEnabled(false);
        this.binding.btnSelectStudentsForPromotion.setEnabled(false);

        this.adminRepository.promoteStudents(source.getId(), target.getId(), selectedStudentIds, note, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                binding.pbPromotionLoading.setVisibility(View.GONE);
                binding.btnExecutePromotion.setEnabled(true);
                binding.btnSelectStudentsForPromotion.setEnabled(true);
                binding.etPromotionNote.setText("");
                selectedStudentIds = null;
                binding.btnSelectStudentsForPromotion.setText("All Active Students in Class (Tap to select)");

                Toast.makeText(AdminClassPromotionActivity.this, message != null ? message : "Promotion completed successfully.", Toast.LENGTH_LONG).show();
                loadHistory();
                loadClasses();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbPromotionLoading.setVisibility(View.GONE);
                binding.btnExecutePromotion.setEnabled(true);
                binding.btnSelectStudentsForPromotion.setEnabled(true);
                Toast.makeText(AdminClassPromotionActivity.this, "Promotion failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(com.quizora.app.R.layout.item_promotion_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> item = historyList.get(position);
            String fromClass = item.get("from_class_name") != null ? String.valueOf(item.get("from_class_name"))
                    : (item.get("old_class") != null ? String.valueOf(item.get("old_class")) : "Initial Admission");
            String toClass = item.get("to_class_name") != null ? String.valueOf(item.get("to_class_name"))
                    : (item.get("new_class") != null ? String.valueOf(item.get("new_class")) : "Class");

            String oldYear = item.get("old_academic_year") != null ? String.valueOf(item.get("old_academic_year")) : "";
            String newYear = item.get("new_academic_year") != null ? String.valueOf(item.get("new_academic_year")) : "";

            String fromDisplay = fromClass;
            if (!oldYear.isEmpty() && !"null".equalsIgnoreCase(oldYear) && !fromClass.contains(oldYear)) {
                fromDisplay += " (" + oldYear + ")";
            }

            String toDisplay = toClass;
            if (!newYear.isEmpty() && !"null".equalsIgnoreCase(newYear) && !toClass.contains(newYear)) {
                toDisplay += " (" + newYear + ")";
            }

            int count = 1;
            if (item.get("student_count") instanceof Number) {
                count = ((Number) item.get("student_count")).intValue();
            }

            String date = item.get("promoted_at") != null ? String.valueOf(item.get("promoted_at"))
                    : (item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "");
            String note = item.get("remarks") != null ? String.valueOf(item.get("remarks"))
                    : (item.get("academic_year_note") != null ? String.valueOf(item.get("academic_year_note")) : "");

            holder.tvTransition.setText("Previous: " + fromDisplay + "\nCurrent: " + toDisplay);
            holder.tvCount.setText(count > 1 ? count + " Students" : (count == 1 ? "1 Student" : "Promoted"));
            String subtitle = "Promotion Date: " + date;
            if (!note.isEmpty() && !"null".equalsIgnoreCase(note)) {
                subtitle = subtitle + " • " + note;
            }
            holder.tvDateAndNote.setText(subtitle);
        }

        @Override
        public int getItemCount() {
            return historyList.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvCount;
            TextView tvDateAndNote;
            TextView tvTransition;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvTransition = itemView.findViewById(com.quizora.app.R.id.tvPromoTransition);
                this.tvCount = itemView.findViewById(com.quizora.app.R.id.tvPromoCount);
                this.tvDateAndNote = itemView.findViewById(com.quizora.app.R.id.tvPromoDateAndNote);
            }
        }
    }
}
