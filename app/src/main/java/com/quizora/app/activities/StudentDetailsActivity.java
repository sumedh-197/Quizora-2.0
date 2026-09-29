package com.quizora.app.activities;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityStudentDetailsBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;
import java.util.List;
import java.util.Map;

/* loaded from: classes14.dex */
public class StudentDetailsActivity extends AppCompatActivity {
    public static final String EXTRA_STUDENT_ID = "extra_student_id";
    private AdminRepository adminRepository;
    private ActivityStudentDetailsBinding binding;
    private UserModel currentStudent;
    private int studentId = -1;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityStudentDetailsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.studentId = getIntent().getIntExtra(EXTRA_STUDENT_ID, -1);
        if (this.studentId <= 0) {
            Toast.makeText(this, "Invalid student identifier", 0).show();
            finish();
            return;
        }
        this.binding.btnBackStudentDetails.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                StudentDetailsActivity.this.m7405xe8aa77ad(view);
            }
        });
        this.binding.btnDetailApprove.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                StudentDetailsActivity.this.m7406x2c5f64c(view);
            }
        });
        this.binding.btnDetailReject.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                StudentDetailsActivity.this.m7407x1ce174eb(view);
            }
        });
        this.binding.btnToggleActiveStatus.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                StudentDetailsActivity.this.m7408x36fcf38a(view);
            }
        });
        loadStudentDetails();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7405xe8aa77ad(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7406x2c5f64c(View v) {
        showApproveDialog();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7407x1ce174eb(View v) {
        showRejectDialog();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7408x36fcf38a(View v) {
        showToggleStatusDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadStudentDetails() {
        this.binding.pbStudentDetailsLoading.setVisibility(0);
        this.adminRepository.getStudents(null, null, new AdminRepository.ApiCallback<List<UserModel>>() { // from class: com.quizora.app.activities.StudentDetailsActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<UserModel> data, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                StudentDetailsActivity.this.binding.pbStudentDetailsLoading.setVisibility(8);
                if (data != null) {
                    for (UserModel u : data) {
                        if (u.getId() == StudentDetailsActivity.this.studentId) {
                            StudentDetailsActivity.this.currentStudent = u;
                            StudentDetailsActivity.this.bindStudentData(u);
                            return;
                        }
                    }
                }
                Toast.makeText(StudentDetailsActivity.this, "Student not found", 0).show();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                StudentDetailsActivity.this.binding.pbStudentDetailsLoading.setVisibility(8);
                Toast.makeText(StudentDetailsActivity.this, "Failed: " + message, 0).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindStudentData(UserModel student) {
        this.binding.tvDetailFullName.setText(student.getFullName());
        this.binding.tvDetailEmail.setText(student.getEmail());
        String approval = student.getApprovalStatus();
        if ("APPROVED".equalsIgnoreCase(approval)) {
            this.binding.tvDetailApprovalBadge.setText("APPROVED");
            this.binding.tvDetailApprovalBadge.setBackgroundResource(R.drawable.bg_badge_success);
            this.binding.tvDetailApprovalBadge.setTextColor(getResources().getColor(R.color.status_success));
            this.binding.layoutDetailPendingActions.setVisibility(8);
            this.binding.tvDetailRejectionReason.setVisibility(8);
        } else {
            boolean equalsIgnoreCase = "REJECTED".equalsIgnoreCase(approval);
            ActivityStudentDetailsBinding activityStudentDetailsBinding = this.binding;
            if (equalsIgnoreCase) {
                activityStudentDetailsBinding.tvDetailApprovalBadge.setText("REJECTED");
                this.binding.tvDetailApprovalBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                this.binding.tvDetailApprovalBadge.setTextColor(getResources().getColor(R.color.status_danger));
                this.binding.layoutDetailPendingActions.setVisibility(8);
                String reason = student.getRejectionReason();
                if (reason != null && !reason.trim().isEmpty()) {
                    this.binding.tvDetailRejectionReason.setText("Rejection Reason: " + reason);
                    this.binding.tvDetailRejectionReason.setVisibility(0);
                } else {
                    this.binding.tvDetailRejectionReason.setVisibility(8);
                }
            } else {
                activityStudentDetailsBinding.tvDetailApprovalBadge.setText("PENDING");
                this.binding.tvDetailApprovalBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                this.binding.tvDetailApprovalBadge.setTextColor(getResources().getColor(R.color.status_warning));
                this.binding.layoutDetailPendingActions.setVisibility(0);
                this.binding.tvDetailRejectionReason.setVisibility(8);
            }
        }
        String status = student.getStatus();
        boolean equalsIgnoreCase2 = "ACTIVE".equalsIgnoreCase(status);
        ActivityStudentDetailsBinding activityStudentDetailsBinding2 = this.binding;
        if (equalsIgnoreCase2) {
            activityStudentDetailsBinding2.tvDetailStatusBadge.setText("ACTIVE");
            this.binding.tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            this.binding.tvDetailStatusBadge.setTextColor(getResources().getColor(R.color.status_success));
            this.binding.btnToggleActiveStatus.setText("Deactivate Student Account");
            this.binding.btnToggleActiveStatus.setTextColor(getResources().getColor(R.color.status_danger));
        } else {
            activityStudentDetailsBinding2.tvDetailStatusBadge.setText("INACTIVE");
            this.binding.tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
            this.binding.tvDetailStatusBadge.setTextColor(getResources().getColor(R.color.status_danger));
            this.binding.btnToggleActiveStatus.setText("Activate Student Account");
            this.binding.btnToggleActiveStatus.setTextColor(getResources().getColor(R.color.status_success));
        }
        String className = student.getClassName();
        this.binding.tvDetailClass.setText((className == null || className.isEmpty()) ? "Unassigned" : className);
        String year = student.getAcademicYear();
        String str = "N/A";
        this.binding.tvDetailAcademicYear.setText((year == null || year.isEmpty()) ? "N/A" : year);
        String mob = student.getMobileNumber();
        this.binding.tvDetailMobile.setText((mob == null || mob.isEmpty()) ? "N/A" : mob);
        String loc = student.getLocation();
        this.binding.tvDetailLocation.setText((loc == null || loc.isEmpty()) ? "N/A" : loc);
        String regDate = student.getCreatedAt();
        TextView textView = this.binding.tvDetailRegistrationDate;
        if (regDate != null && !regDate.isEmpty()) {
            str = regDate;
        }
        textView.setText(str);
    }

    private void showApproveDialog() {
        if (this.currentStudent == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Approve Registration").setMessage((CharSequence) ("Are you sure you want to approve " + this.currentStudent.getFullName() + "? They will be granted full access to take assigned assessments.")).setPositiveButton((CharSequence) "Approve", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                StudentDetailsActivity.this.m7409x35147b66(dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7409x35147b66(DialogInterface dialog, int which) {
        executeApproval();
    }

    private void executeApproval() {
        this.binding.pbStudentDetailsLoading.setVisibility(0);
        this.adminRepository.approveStudent(this.studentId, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.StudentDetailsActivity.2
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(StudentDetailsActivity.this, message != null ? message : "Student approved.", 0).show();
                StudentDetailsActivity.this.loadStudentDetails();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                StudentDetailsActivity.this.binding.pbStudentDetailsLoading.setVisibility(8);
                Toast.makeText(StudentDetailsActivity.this, "Approval failed: " + message, 1).show();
            }
        });
    }

    private void showRejectDialog() {
        if (this.currentStudent == null) {
            return;
        }
        final EditText etReason = new EditText(this);
        etReason.setHint("Provide reason for rejection (min 3 chars)");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        int margin = (int) (getResources().getDisplayMetrics().density * 16.0f);
        lp.setMargins(margin, margin, margin, margin);
        etReason.setLayoutParams(lp);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(1);
        container.addView(etReason);
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Reject Registration").setMessage((CharSequence) ("Please enter a reason for rejecting " + this.currentStudent.getFullName() + ":")).setView((View) container).setPositiveButton((CharSequence) "Reject Account", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda6
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                StudentDetailsActivity.this.m7410xe1f825ff(etReason, dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7410xe1f825ff(EditText etReason, DialogInterface dialog, int which) {
        String reason = etReason.getText().toString().trim();
        if (reason.length() < 3) {
            Toast.makeText(this, "Rejection reason must be at least 3 characters", 0).show();
        } else {
            executeRejection(reason);
        }
    }

    private void executeRejection(String reason) {
        this.binding.pbStudentDetailsLoading.setVisibility(0);
        this.adminRepository.rejectStudent(this.studentId, reason, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.StudentDetailsActivity.3
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(StudentDetailsActivity.this, message != null ? message : "Student registration rejected.", 0).show();
                StudentDetailsActivity.this.loadStudentDetails();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                StudentDetailsActivity.this.binding.pbStudentDetailsLoading.setVisibility(8);
                Toast.makeText(StudentDetailsActivity.this, "Rejection failed: " + message, 1).show();
            }
        });
    }

    private void showToggleStatusDialog() {
        String msg;
        if (this.currentStudent == null) {
            return;
        }
        boolean isCurrentlyActive = "ACTIVE".equalsIgnoreCase(this.currentStudent.getStatus());
        final String newStatus = isCurrentlyActive ? "INACTIVE" : "ACTIVE";
        if (isCurrentlyActive) {
            msg = "Are you sure you want to deactivate " + this.currentStudent.getFullName() + "? Any active sessions will be terminated immediately and the student cannot sign in.";
        } else {
            msg = "Are you sure you want to reactivate " + this.currentStudent.getFullName() + "? They will be allowed to sign in again.";
        }
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) (isCurrentlyActive ? "Deactivate Account" : "Activate Account")).setMessage((CharSequence) msg).setPositiveButton((CharSequence) (isCurrentlyActive ? "Deactivate" : "Activate"), new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.StudentDetailsActivity$$ExternalSyntheticLambda5
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                StudentDetailsActivity.this.m7411x73ab0b7(newStatus, dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7411x73ab0b7(String newStatus, DialogInterface dialog, int which) {
        executeStatusChange(newStatus);
    }

    private void executeStatusChange(String newStatus) {
        this.binding.pbStudentDetailsLoading.setVisibility(0);
        this.adminRepository.setStudentStatus(this.studentId, newStatus, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.StudentDetailsActivity.4
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(StudentDetailsActivity.this, message != null ? message : "Status updated.", 0).show();
                StudentDetailsActivity.this.loadStudentDetails();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (StudentDetailsActivity.this.isFinishing()) {
                    return;
                }
                StudentDetailsActivity.this.binding.pbStudentDetailsLoading.setVisibility(8);
                Toast.makeText(StudentDetailsActivity.this, "Status update failed: " + message, 1).show();
            }
        });
    }
}
