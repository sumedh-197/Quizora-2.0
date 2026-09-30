package com.quizora.app.activities;

import android.R;
import android.content.DialogInterface;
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
import com.quizora.app.databinding.ActivityAdminClassPromotionBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/* loaded from: classes14.dex */
public class AdminClassPromotionActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private ActivityAdminClassPromotionBinding binding;
    private HistoryAdapter historyAdapter;
    private final List<ClassModel> classesList = new ArrayList();
    private final List<Map<String, Object>> historyList = new ArrayList();

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminClassPromotionBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.binding.toolbarClassPromotion.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminClassPromotionActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminClassPromotionActivity.this.m7310xc99f5ad2(view);
            }
        });
        this.historyAdapter = new HistoryAdapter();
        this.binding.rvPromotionHistory.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvPromotionHistory.setAdapter(this.historyAdapter);
        this.binding.btnExecutePromotion.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminClassPromotionActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminClassPromotionActivity.this.m7311xda552793(view);
            }
        });
        loadClasses();
        loadHistory();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7310xc99f5ad2(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7311xda552793(View v) {
        handleExecutePromotion();
    }

    private void loadClasses() {
        this.adminRepository.getClasses(new AdminRepository.ApiCallback<List<ClassModel>>() { // from class: com.quizora.app.activities.AdminClassPromotionActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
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

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                Toast.makeText(AdminClassPromotionActivity.this, "Failed to load classes: " + message, 0).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadHistory() {
        this.adminRepository.getPromotionHistory(new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminClassPromotionActivity.2
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminClassPromotionActivity.this.historyList.clear();
                if (data != null) {
                    Object obj = data.get("promotions");
                    if (obj == null) {
                        obj = data.get("history");
                    }
                    if (obj instanceof List) {
                        for (Object item : (List) obj) {
                            if (item instanceof Map) {
                                Map<String, Object> map = (Map) item;
                                AdminClassPromotionActivity.this.historyList.add(map);
                            }
                        }
                    }
                }
                AdminClassPromotionActivity.this.historyAdapter.notifyDataSetChanged();
                boolean isEmpty = AdminClassPromotionActivity.this.historyList.isEmpty();
                AdminClassPromotionActivity adminClassPromotionActivity = AdminClassPromotionActivity.this;
                if (isEmpty) {
                    adminClassPromotionActivity.binding.tvEmptyHistory.setVisibility(0);
                } else {
                    adminClassPromotionActivity.binding.tvEmptyHistory.setVisibility(8);
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminClassPromotionActivity.this.binding.tvEmptyHistory.setText(message != null ? message : "Unable to load history.");
                AdminClassPromotionActivity.this.binding.tvEmptyHistory.setVisibility(0);
            }
        });
    }

    private void handleExecutePromotion() {
        int sourcePos = this.binding.spSourceClass.getSelectedItemPosition();
        int targetPos = this.binding.spTargetClass.getSelectedItemPosition();
        if (this.classesList.isEmpty() || sourcePos < 0 || targetPos < 0) {
            Toast.makeText(this, "Please select source and target classes.", 0).show();
            return;
        }
        if (sourcePos == targetPos) {
            Toast.makeText(this, "Source and Target class cannot be the same.", 1).show();
            return;
        }
        final ClassModel source = this.classesList.get(sourcePos);
        final ClassModel target = this.classesList.get(targetPos);
        final String note = this.binding.etPromotionNote.getText() != null ? this.binding.etPromotionNote.getText().toString().trim() : "";
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Confirm Class Promotion").setMessage((CharSequence) ("Are you sure you want to promote all active students from " + source.getName() + " to " + target.getName() + "?")).setPositiveButton((CharSequence) "Confirm Promotion", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.AdminClassPromotionActivity$$ExternalSyntheticLambda2
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AdminClassPromotionActivity.this.m7309xee6f064f(source, target, note, dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7309xee6f064f(ClassModel source, ClassModel target, String note, DialogInterface dialog, int which) {
        this.binding.pbPromotionLoading.setVisibility(0);
        this.binding.btnExecutePromotion.setEnabled(false);
        this.adminRepository.promoteStudents(source.getId(), target.getId(), null, note, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminClassPromotionActivity.3
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminClassPromotionActivity.this.binding.pbPromotionLoading.setVisibility(8);
                AdminClassPromotionActivity.this.binding.btnExecutePromotion.setEnabled(true);
                AdminClassPromotionActivity.this.binding.etPromotionNote.setText("");
                Toast.makeText(AdminClassPromotionActivity.this, message != null ? message : "Promotion completed successfully.", 1).show();
                AdminClassPromotionActivity.this.loadHistory();
                AdminClassPromotionActivity.this.loadClasses();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminClassPromotionActivity.this.binding.pbPromotionLoading.setVisibility(8);
                AdminClassPromotionActivity.this.binding.btnExecutePromotion.setEnabled(true);
                Toast.makeText(AdminClassPromotionActivity.this, "Error: " + message, 1).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes14.dex */
    public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private HistoryAdapter() {
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(com.quizora.app.R.layout.item_promotion_history, parent, false);
            return new ViewHolder(view);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> item = (Map) AdminClassPromotionActivity.this.historyList.get(position);
            String fromClass = item.get("from_class_name") != null ? String.valueOf(item.get("from_class_name"))
                    : (item.get("old_class") != null ? String.valueOf(item.get("old_class")) : "Class");
            String toClass = item.get("to_class_name") != null ? String.valueOf(item.get("to_class_name"))
                    : (item.get("new_class") != null ? String.valueOf(item.get("new_class")) : "Class");

            String studentName = item.get("student_name") != null ? String.valueOf(item.get("student_name")) : "";
            int count = 1;
            if (item.get("student_count") instanceof Number) {
                count = ((Number) item.get("student_count")).intValue();
            }

            String date = item.get("promoted_at") != null ? String.valueOf(item.get("promoted_at"))
                    : (item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "");
            String note = item.get("remarks") != null ? String.valueOf(item.get("remarks"))
                    : (item.get("academic_year_note") != null ? String.valueOf(item.get("academic_year_note")) : "");

            holder.tvTransition.setText(fromClass + " -> " + toClass);
            if (!studentName.isEmpty()) {
                holder.tvCount.setText(studentName);
            } else {
                holder.tvCount.setText(count + " Promoted");
            }
            String subtitle = date;
            if (!note.isEmpty() && !"null".equalsIgnoreCase(note)) {
                subtitle = subtitle + " | " + note;
            }
            holder.tvDateAndNote.setText(subtitle);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemCount() {
            return AdminClassPromotionActivity.this.historyList.size();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        /* loaded from: classes14.dex */
        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvCount;
            TextView tvDateAndNote;
            TextView tvTransition;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvTransition = (TextView) itemView.findViewById(com.quizora.app.R.id.tvPromoTransition);
                this.tvCount = (TextView) itemView.findViewById(com.quizora.app.R.id.tvPromoCount);
                this.tvDateAndNote = (TextView) itemView.findViewById(com.quizora.app.R.id.tvPromoDateAndNote);
            }
        }
    }
}
