package com.quizora.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.SpinnerAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminNotificationsBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/* loaded from: classes14.dex */
public class AdminNotificationsActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private ActivityAdminNotificationsBinding binding;
    private final List<ClassModel> classesList = new ArrayList();

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminNotificationsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.binding.toolbarAdminNotifications.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminNotificationsActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminNotificationsActivity.this.m7328xce3cec7f(view);
            }
        });
        this.binding.rgNotificationAudience.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { // from class: com.quizora.app.activities.AdminNotificationsActivity$$ExternalSyntheticLambda1
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(RadioGroup radioGroup, int i) {
                AdminNotificationsActivity.this.m7329x5b2a039e(radioGroup, i);
            }
        });
        this.binding.btnSendNotification.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminNotificationsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminNotificationsActivity.this.m7330xe8171abd(view);
            }
        });
        loadClasses();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7328xce3cec7f(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7329x5b2a039e(RadioGroup group, int checkedId) {
        int i = R.id.rbAudienceClass;
        ActivityAdminNotificationsBinding activityAdminNotificationsBinding = this.binding;
        if (checkedId == i) {
            activityAdminNotificationsBinding.spNotifyClass.setVisibility(0);
        } else {
            activityAdminNotificationsBinding.spNotifyClass.setVisibility(8);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7330xe8171abd(View v) {
        handleSendNotification();
    }

    private void loadClasses() {
        this.adminRepository.getClasses(new AdminRepository.ApiCallback<List<ClassModel>>() { // from class: com.quizora.app.activities.AdminNotificationsActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<ClassModel> data, String message) {
                AdminNotificationsActivity.this.classesList.clear();
                if (data != null) {
                    AdminNotificationsActivity.this.classesList.addAll(data);
                }
                List<String> names = new ArrayList<>();
                for (ClassModel c : AdminNotificationsActivity.this.classesList) {
                    names.add(c.getName());
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(AdminNotificationsActivity.this, android.R.layout.simple_spinner_dropdown_item, names);
                AdminNotificationsActivity.this.binding.spNotifyClass.setAdapter((SpinnerAdapter) adapter);
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
            }
        });
    }

    private void handleSendNotification() {
        Integer targetId;
        String title = this.binding.etNotificationTitle.getText() != null ? this.binding.etNotificationTitle.getText().toString().trim() : "";
        String content = this.binding.etNotificationMessage.getText() != null ? this.binding.etNotificationMessage.getText().toString().trim() : "";
        boolean isEmpty = title.isEmpty();
        ActivityAdminNotificationsBinding activityAdminNotificationsBinding = this.binding;
        if (isEmpty) {
            activityAdminNotificationsBinding.tilNotificationTitle.setError("Title is required");
            return;
        }
        activityAdminNotificationsBinding.tilNotificationTitle.setError(null);
        boolean isEmpty2 = content.isEmpty();
        ActivityAdminNotificationsBinding activityAdminNotificationsBinding2 = this.binding;
        if (isEmpty2) {
            activityAdminNotificationsBinding2.tilNotificationMessage.setError("Message content is required");
            return;
        }
        activityAdminNotificationsBinding2.tilNotificationMessage.setError(null);
        String targetType = "ALL";
        if (!this.binding.rbAudienceClass.isChecked()) {
            targetId = null;
        } else {
            int selectedClassPos = this.binding.spNotifyClass.getSelectedItemPosition();
            if (selectedClassPos >= 0 && selectedClassPos < this.classesList.size()) {
                targetType = "CLASS";
                Integer targetId2 = Integer.valueOf(this.classesList.get(selectedClassPos).getId());
                targetId = targetId2;
            } else {
                Toast.makeText(this, "Please select target class", 0).show();
                return;
            }
        }
        this.binding.pbNotificationLoading.setVisibility(0);
        this.binding.btnSendNotification.setEnabled(false);
        this.adminRepository.broadcastNotification(title, content, targetType, targetId, "NORMAL", new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminNotificationsActivity.2
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminNotificationsActivity.this.binding.pbNotificationLoading.setVisibility(8);
                AdminNotificationsActivity.this.binding.btnSendNotification.setEnabled(true);
                Toast.makeText(AdminNotificationsActivity.this, message != null ? message : "Notification broadcast sent.", 1).show();
                AdminNotificationsActivity.this.finish();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminNotificationsActivity.this.binding.pbNotificationLoading.setVisibility(8);
                AdminNotificationsActivity.this.binding.btnSendNotification.setEnabled(true);
                Toast.makeText(AdminNotificationsActivity.this, "Error: " + message, 1).show();
            }
        });
    }
}
