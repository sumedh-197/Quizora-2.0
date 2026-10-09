package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminClassPromotionBinding;
import com.quizora.app.models.ClassModel;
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

        this.binding.btnExecutePromotion.setOnClickListener(v -> handleExecutePromotion());

        loadClasses();
        loadHistory();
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
                ArrayAdapter<String> sourceAdapter = new ArrayAdapter<>(AdminClassPromotionActivity.this, android.R.layout.simple_spinner_dropdown_item, names);
                AdminClassPromotionActivity.this.binding.spSourceClass.setAdapter((SpinnerAdapter) sourceAdapter);
                ArrayAdapter<String> targetAdapter = new ArrayAdapter<>(AdminClassPromotionActivity.this, android.R.layout.simple_spinner_dropdown_item, names);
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
                                @SuppressWarnings("unchecked")
                                Map<String, Object> map = (Map<String, Object>) item;
                                AdminClassPromotionActivity.this.historyList.add(map);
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

        String srcYear = source.getAcademicYear() != null ? source.getAcademicYear() : "";
        String tgtYear = target.getAcademicYear() != null ? target.getAcademicYear() : "";
        String yearTransition = (!srcYear.isEmpty() && !tgtYear.isEmpty())
                ? "\nAcademic Year Transition: " + srcYear + " → " + tgtYear
                : "";

        String summaryMsg = "Source Class: " + source.getName() + (srcYear.isEmpty() ? "" : " (" + srcYear + ")")
                + "\nDestination Class: " + target.getName() + (tgtYear.isEmpty() ? "" : " (" + tgtYear + ")")
                + "\nAffected Students: All active students in class"
                + yearTransition
                + "\n\nThis sensitive action requires your 4-digit Security PIN.";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirm Class Promotion")
                .setMessage(summaryMsg)
                .setPositiveButton("Proceed with PIN", (dialogInterface, i) -> {
                    com.quizora.app.utils.PinAuthDialog.show(
                            AdminClassPromotionActivity.this,
                            "Authorize Class Promotion",
                            "Promoting all active students from " + source.getName() + " to " + target.getName(),
                            pin -> executePromotion(source, target, note, pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executePromotion(ClassModel source, ClassModel target, String note, String pin) {
        this.binding.pbPromotionLoading.setVisibility(View.VISIBLE);
        this.binding.btnExecutePromotion.setEnabled(false);

        this.adminRepository.promoteStudents(source.getId(), target.getId(), null, note, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                binding.pbPromotionLoading.setVisibility(View.GONE);
                binding.btnExecutePromotion.setEnabled(true);
                binding.etPromotionNote.setText("");

                Toast.makeText(AdminClassPromotionActivity.this, message != null ? message : "Promotion completed successfully.", Toast.LENGTH_LONG).show();
                loadHistory();
                loadClasses();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbPromotionLoading.setVisibility(View.GONE);
                binding.btnExecutePromotion.setEnabled(true);
                Toast.makeText(AdminClassPromotionActivity.this, "Promotion failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_promotion_history, parent, false);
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

            int promoId = 0;
            if (item.get("id") instanceof Number) {
                promoId = ((Number) item.get("id")).intValue();
            }
            final int finalPromoId = promoId;

            holder.itemView.setOnClickListener(v -> {
                if (finalPromoId > 0) {
                    Intent intent = new Intent(AdminClassPromotionActivity.this, PromotionDetailsActivity.class);
                    intent.putExtra(PromotionDetailsActivity.EXTRA_PROMOTION_ID, finalPromoId);
                    startActivity(intent);
                }
            });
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
                this.tvTransition = itemView.findViewById(R.id.tvPromoTransition);
                this.tvCount = itemView.findViewById(R.id.tvPromoCount);
                this.tvDateAndNote = itemView.findViewById(R.id.tvPromoDateAndNote);
            }
        }
    }
}
