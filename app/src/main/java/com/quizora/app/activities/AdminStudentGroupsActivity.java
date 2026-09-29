package com.quizora.app.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.activities.AdminStudentGroupsActivity;
import com.quizora.app.databinding.ActivityAdminStudentGroupsBinding;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/* loaded from: classes14.dex */
public class AdminStudentGroupsActivity extends AppCompatActivity {
    private GroupAdapter adapter;
    private AdminRepository adminRepository;
    private ActivityAdminStudentGroupsBinding binding;
    private final List<Map<String, Object>> groupsList = new ArrayList();

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminStudentGroupsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.binding.toolbarStudentGroups.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminStudentGroupsActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminStudentGroupsActivity.this.m7359x5f81d086(view);
            }
        });
        this.adapter = new GroupAdapter();
        this.binding.rvStudentGroups.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvStudentGroups.setAdapter(this.adapter);
        this.binding.btnCreateGroup.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminStudentGroupsActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminStudentGroupsActivity.this.m7360xec6ee7a5(view);
            }
        });
        loadGroups();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7359x5f81d086(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7360xec6ee7a5(View v) {
        showCreateGroupDialog();
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onResume() {
        super.onResume();
        loadGroups();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadGroups() {
        this.binding.pbGroupsLoading.setVisibility(0);
        this.binding.tvEmptyGroups.setVisibility(8);
        this.adminRepository.getGroups(new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminStudentGroupsActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminStudentGroupsActivity.this.binding.pbGroupsLoading.setVisibility(8);
                AdminStudentGroupsActivity.this.groupsList.clear();
                if (data != null && data.containsKey("groups")) {
                    Object obj = data.get("groups");
                    if (obj instanceof List) {
                        for (Object item : (List) obj) {
                            if (item instanceof Map) {
                                Map<String, Object> map = (Map) item;
                                AdminStudentGroupsActivity.this.groupsList.add(map);
                            }
                        }
                    }
                }
                AdminStudentGroupsActivity.this.adapter.notifyDataSetChanged();
                boolean isEmpty = AdminStudentGroupsActivity.this.groupsList.isEmpty();
                AdminStudentGroupsActivity adminStudentGroupsActivity = AdminStudentGroupsActivity.this;
                if (isEmpty) {
                    adminStudentGroupsActivity.binding.tvEmptyGroups.setVisibility(0);
                } else {
                    adminStudentGroupsActivity.binding.tvEmptyGroups.setVisibility(8);
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminStudentGroupsActivity.this.binding.pbGroupsLoading.setVisibility(8);
                AdminStudentGroupsActivity.this.binding.tvEmptyGroups.setText(message != null ? message : "Failed to load groups.");
                AdminStudentGroupsActivity.this.binding.tvEmptyGroups.setVisibility(0);
            }
        });
    }

    private void showCreateGroupDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        int pad = (int) (getResources().getDisplayMetrics().density * 16.0f);
        layout.setPadding(pad, pad, pad, pad);
        final EditText etName = new EditText(this);
        etName.setHint("Group Name (e.g. Advanced Batch A)");
        layout.addView(etName);
        final EditText etDesc = new EditText(this);
        etDesc.setHint("Description (optional)");
        layout.addView(etDesc);
        new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Create Student Group").setView((View) layout).setPositiveButton((CharSequence) "Create", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.AdminStudentGroupsActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AdminStudentGroupsActivity.this.m7361xe7c4a7ab(etName, etDesc, dialogInterface, i);
            }
        }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7361xe7c4a7ab(EditText etName, EditText etDesc, DialogInterface dialog, int which) {
        String name = etName.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Group name is required", 0).show();
        } else {
            this.binding.pbGroupsLoading.setVisibility(0);
            this.adminRepository.createGroup(name, desc, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminStudentGroupsActivity.2
                @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                public void onSuccess(Map<String, Object> data, String message) {
                    Toast.makeText(AdminStudentGroupsActivity.this, "Group created successfully.", 0).show();
                    AdminStudentGroupsActivity.this.loadGroups();
                }

                @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                public void onError(String errorCode, String message) {
                    AdminStudentGroupsActivity.this.binding.pbGroupsLoading.setVisibility(8);
                    Toast.makeText(AdminStudentGroupsActivity.this, "Error: " + message, 1).show();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes14.dex */
    public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.ViewHolder> {
        private GroupAdapter() {
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_group, parent, false);
            return new ViewHolder(view);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> group = (Map) AdminStudentGroupsActivity.this.groupsList.get(position);
            int groupId = 0;
            if (group.get("id") instanceof Number) {
                groupId = ((Number) group.get("id")).intValue();
            }
            final int id = groupId;
            final String name = (!group.containsKey("name") || group.get("name") == null) ? "Group #" + id : String.valueOf(group.get("name"));
            String desc = (!group.containsKey("description") || group.get("description") == null) ? "No description" : String.valueOf(group.get("description"));
            int memberCount = 0;
            if (group.get("member_count") instanceof Number) {
                memberCount = ((Number) group.get("member_count")).intValue();
            }
            holder.tvName.setText(name);
            holder.tvDesc.setText(desc);
            holder.tvMemberCount.setText(memberCount + " Students");
            holder.btnManage.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminStudentGroupsActivity$GroupAdapter$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AdminStudentGroupsActivity.GroupAdapter.this.m7362xea941d20(id, name, view);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7362xea941d20(int id, String name, View v) {
            Intent intent = new Intent(AdminStudentGroupsActivity.this, (Class<?>) AdminGroupStudentSelectionActivity.class);
            intent.putExtra(AdminGroupStudentSelectionActivity.EXTRA_GROUP_ID, id);
            intent.putExtra(AdminGroupStudentSelectionActivity.EXTRA_GROUP_NAME, name);
            AdminStudentGroupsActivity.this.startActivity(intent);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemCount() {
            return AdminStudentGroupsActivity.this.groupsList.size();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        /* loaded from: classes14.dex */
        public class ViewHolder extends RecyclerView.ViewHolder {
            MaterialButton btnManage;
            TextView tvDesc;
            TextView tvMemberCount;
            TextView tvName;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvName = (TextView) itemView.findViewById(R.id.tvGroupName);
                this.tvDesc = (TextView) itemView.findViewById(R.id.tvGroupDescription);
                this.tvMemberCount = (TextView) itemView.findViewById(R.id.tvGroupMemberCount);
                this.btnManage = (MaterialButton) itemView.findViewById(R.id.btnManageGroupMembers);
            }
        }
    }
}
