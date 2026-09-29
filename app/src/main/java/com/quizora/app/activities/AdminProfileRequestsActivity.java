package com.quizora.app.activities;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.activities.AdminProfileRequestsActivity;
import com.quizora.app.databinding.ActivityAdminProfileRequestsBinding;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/* loaded from: classes14.dex */
public class AdminProfileRequestsActivity extends AppCompatActivity {
    private RequestAdapter adapter;
    private AdminRepository adminRepository;
    private ActivityAdminProfileRequestsBinding binding;
    private String currentFilter = "PENDING";
    private final List<Map<String, Object>> requestsList = new ArrayList();

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminProfileRequestsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.binding.toolbarProfileRequests.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminProfileRequestsActivity.this.m7338x9e66fd24(view);
            }
        });
        this.adapter = new RequestAdapter();
        this.binding.rvProfileRequests.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvProfileRequests.setAdapter(this.adapter);
        this.binding.btnReqFilterPending.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminProfileRequestsActivity.this.m7339xa46ac883(view);
            }
        });
        this.binding.btnReqFilterApproved.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminProfileRequestsActivity.this.m7340xaa6e93e2(view);
            }
        });
        this.binding.btnReqFilterRejected.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminProfileRequestsActivity.this.m7341xb0725f41(view);
            }
        });
        this.binding.btnReqFilterAll.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminProfileRequestsActivity.this.m7342xb6762aa0(view);
            }
        });
        updateFilterButtons();
        loadRequests();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7338x9e66fd24(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7339xa46ac883(View v) {
        setFilter("PENDING");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7340xaa6e93e2(View v) {
        setFilter("APPROVED");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7341xb0725f41(View v) {
        setFilter("REJECTED");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7342xb6762aa0(View v) {
        setFilter("ALL");
    }

    private void setFilter(String filter) {
        this.currentFilter = filter;
        updateFilterButtons();
        loadRequests();
    }

    private void updateFilterButtons() {
        this.binding.btnReqFilterPending.setStrokeColorResource("PENDING".equalsIgnoreCase(this.currentFilter) ? R.color.brand_primary : R.color.border_light);
        this.binding.btnReqFilterApproved.setStrokeColorResource("APPROVED".equalsIgnoreCase(this.currentFilter) ? R.color.brand_primary : R.color.border_light);
        this.binding.btnReqFilterRejected.setStrokeColorResource("REJECTED".equalsIgnoreCase(this.currentFilter) ? R.color.brand_primary : R.color.border_light);
        this.binding.btnReqFilterAll.setStrokeColorResource("ALL".equalsIgnoreCase(this.currentFilter) ? R.color.brand_primary : R.color.border_light);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadRequests() {
        this.binding.pbRequestsLoading.setVisibility(0);
        this.binding.tvEmptyRequests.setVisibility(8);
        String statusParam = "ALL".equalsIgnoreCase(this.currentFilter) ? null : this.currentFilter;
        this.adminRepository.getProfileRequests(statusParam, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminProfileRequestsActivity.this.binding.pbRequestsLoading.setVisibility(8);
                AdminProfileRequestsActivity.this.requestsList.clear();
                if (data != null && data.containsKey("requests")) {
                    Object obj = data.get("requests");
                    if (obj instanceof List) {
                        for (Object item : (List) obj) {
                            if (item instanceof Map) {
                                Map<String, Object> map = (Map) item;
                                AdminProfileRequestsActivity.this.requestsList.add(map);
                            }
                        }
                    }
                }
                AdminProfileRequestsActivity.this.adapter.notifyDataSetChanged();
                boolean isEmpty = AdminProfileRequestsActivity.this.requestsList.isEmpty();
                AdminProfileRequestsActivity adminProfileRequestsActivity = AdminProfileRequestsActivity.this;
                if (isEmpty) {
                    adminProfileRequestsActivity.binding.tvEmptyRequests.setVisibility(0);
                } else {
                    adminProfileRequestsActivity.binding.tvEmptyRequests.setVisibility(8);
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminProfileRequestsActivity.this.binding.pbRequestsLoading.setVisibility(8);
                AdminProfileRequestsActivity.this.binding.tvEmptyRequests.setText(message != null ? message : "Failed to load requests.");
                AdminProfileRequestsActivity.this.binding.tvEmptyRequests.setVisibility(0);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void approveRequest(final int requestId) {
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Approve Profile Request").setMessage((CharSequence) "Apply the requested changes to student's record?").setPositiveButton((CharSequence) "Approve", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AdminProfileRequestsActivity.this.m7337xfc04d658(requestId, dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7337xfc04d658(int requestId, DialogInterface dialog, int which) {
        this.binding.pbRequestsLoading.setVisibility(0);
        this.adminRepository.reviewProfileRequest(requestId, "APPROVE", null, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity.2
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                Toast.makeText(AdminProfileRequestsActivity.this, "Request approved.", 0).show();
                AdminProfileRequestsActivity.this.loadRequests();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminProfileRequestsActivity.this.binding.pbRequestsLoading.setVisibility(8);
                Toast.makeText(AdminProfileRequestsActivity.this, "Error: " + message, 1).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rejectRequest(final int requestId) {
        final EditText etReason = new EditText(this);
        etReason.setHint("Rejection reason (min 3 characters)");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        int margin = (int) (getResources().getDisplayMetrics().density * 16.0f);
        lp.setMargins(margin, margin, margin, margin);
        etReason.setLayoutParams(lp);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(1);
        container.addView(etReason);
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Reject Profile Request").setMessage((CharSequence) "Provide reason for rejection:").setView((View) container).setPositiveButton((CharSequence) "Reject", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AdminProfileRequestsActivity.this.m7343xbba29363(etReason, requestId, dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7343xbba29363(EditText etReason, int requestId, DialogInterface dialog, int which) {
        String reason = etReason.getText().toString().trim();
        if (reason.length() < 3) {
            Toast.makeText(this, "Reason must be at least 3 characters", 0).show();
        } else {
            this.binding.pbRequestsLoading.setVisibility(0);
            this.adminRepository.reviewProfileRequest(requestId, "REJECT", reason, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity.3
                @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                public void onSuccess(Map<String, Object> data, String message) {
                    Toast.makeText(AdminProfileRequestsActivity.this, "Request rejected.", 0).show();
                    AdminProfileRequestsActivity.this.loadRequests();
                }

                @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                public void onError(String errorCode, String message) {
                    AdminProfileRequestsActivity.this.binding.pbRequestsLoading.setVisibility(8);
                    Toast.makeText(AdminProfileRequestsActivity.this, "Error: " + message, 1).show();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes14.dex */
    public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.ViewHolder> {
        private RequestAdapter() {
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_profile_request, parent, false);
            return new ViewHolder(view);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> item = (Map) AdminProfileRequestsActivity.this.requestsList.get(position);
            int id = 0;
            if (item.get("id") instanceof Number) {
                id = ((Number) item.get("id")).intValue();
            }
            final int requestId = id;
            String studentName = (!item.containsKey("student_name") || item.get("student_name") == null) ? "Student #" + requestId : String.valueOf(item.get("student_name"));
            String notes = "";
            String studentEmail = (!item.containsKey("student_email") || item.get("student_email") == null) ? "" : String.valueOf(item.get("student_email"));
            String status = (!item.containsKey(NotificationCompat.CATEGORY_STATUS) || item.get(NotificationCompat.CATEGORY_STATUS) == null) ? "PENDING" : String.valueOf(item.get(NotificationCompat.CATEGORY_STATUS)).toUpperCase();
            String reason = (!item.containsKey("reason") || item.get("reason") == null) ? "" : "Reason: " + item.get("reason");
            if (item.containsKey("admin_notes") && item.get("admin_notes") != null) {
                notes = "Admin note: " + item.get("admin_notes");
            }
            holder.tvStudentName.setText(studentName);
            holder.tvStudentEmail.setText(studentEmail);
            holder.tvStatusBadge.setText(status);
            if ("APPROVED".equals(status)) {
                holder.tvStatusBadge.setTextColor(AdminProfileRequestsActivity.this.getResources().getColor(R.color.status_success));
                holder.tvStatusBadge.setBackgroundColor(AdminProfileRequestsActivity.this.getResources().getColor(R.color.bg_input));
                holder.layoutActions.setVisibility(8);
            } else if ("REJECTED".equals(status)) {
                holder.tvStatusBadge.setTextColor(AdminProfileRequestsActivity.this.getResources().getColor(R.color.status_danger));
                holder.tvStatusBadge.setBackgroundColor(AdminProfileRequestsActivity.this.getResources().getColor(R.color.bg_input));
                holder.layoutActions.setVisibility(8);
            } else {
                holder.tvStatusBadge.setTextColor(AdminProfileRequestsActivity.this.getResources().getColor(R.color.status_warning));
                holder.tvStatusBadge.setBackgroundColor(AdminProfileRequestsActivity.this.getResources().getColor(R.color.bg_input));
                holder.layoutActions.setVisibility(0);
            }
            StringBuilder changesBuilder = new StringBuilder();
            Object changesObj = item.get("requested_changes");
            if (changesObj instanceof Map) {
                Map<String, Object> changes = (Map) changesObj;
                for (Map.Entry<String, Object> entry : changes.entrySet()) {
                    if (changesBuilder.length() > 0) {
                        changesBuilder.append("\n");
                    }
                    changesBuilder.append(entry.getKey().replace("_", " ")).append(": ").append(entry.getValue());
                    item = item;
                }
            } else if (changesObj != null) {
                changesBuilder.append(changesObj.toString());
            }
            holder.tvChanges.setText(changesBuilder.length() > 0 ? changesBuilder.toString() : "No change details provided");
            if (!reason.isEmpty()) {
                holder.tvReason.setText(reason);
                holder.tvReason.setVisibility(0);
            } else {
                holder.tvReason.setVisibility(8);
            }
            if (!notes.isEmpty()) {
                holder.tvAdminNotes.setText(notes);
                holder.tvAdminNotes.setVisibility(0);
            } else {
                holder.tvAdminNotes.setVisibility(8);
            }
            holder.btnApprove.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$RequestAdapter$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AdminProfileRequestsActivity.RequestAdapter.this.m7344x19e29232(requestId, view);
                }
            });
            holder.btnReject.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminProfileRequestsActivity$RequestAdapter$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AdminProfileRequestsActivity.RequestAdapter.this.m7345x4d90bcf3(requestId, view);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7344x19e29232(int requestId, View v) {
            AdminProfileRequestsActivity.this.approveRequest(requestId);
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7345x4d90bcf3(int requestId, View v) {
            AdminProfileRequestsActivity.this.rejectRequest(requestId);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemCount() {
            return AdminProfileRequestsActivity.this.requestsList.size();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        /* loaded from: classes14.dex */
        public class ViewHolder extends RecyclerView.ViewHolder {
            MaterialButton btnApprove;
            MaterialButton btnReject;
            LinearLayout layoutActions;
            TextView tvAdminNotes;
            TextView tvChanges;
            TextView tvReason;
            TextView tvStatusBadge;
            TextView tvStudentEmail;
            TextView tvStudentName;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvStudentName = (TextView) itemView.findViewById(R.id.tvReqStudentName);
                this.tvStudentEmail = (TextView) itemView.findViewById(R.id.tvReqStudentEmail);
                this.tvStatusBadge = (TextView) itemView.findViewById(R.id.tvReqStatusBadge);
                this.tvChanges = (TextView) itemView.findViewById(R.id.tvReqChanges);
                this.tvReason = (TextView) itemView.findViewById(R.id.tvReqReason);
                this.tvAdminNotes = (TextView) itemView.findViewById(R.id.tvReqAdminNotes);
                this.layoutActions = (LinearLayout) itemView.findViewById(R.id.layoutReqActions);
                this.btnApprove = (MaterialButton) itemView.findViewById(R.id.btnApproveRequest);
                this.btnReject = (MaterialButton) itemView.findViewById(R.id.btnRejectRequest);
            }
        }
    }
}
