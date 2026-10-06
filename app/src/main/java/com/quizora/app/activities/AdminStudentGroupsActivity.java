package com.quizora.app.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminStudentGroupsBinding;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminStudentGroupsActivity extends AppCompatActivity {
    private GroupAdapter adapter;
    private AdminRepository adminRepository;
    private ActivityAdminStudentGroupsBinding binding;
    private final List<Map<String, Object>> groupsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminStudentGroupsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.binding.toolbarStudentGroups.setNavigationOnClickListener(v -> finish());
        this.adapter = new GroupAdapter();
        this.binding.rvStudentGroups.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvStudentGroups.setAdapter(this.adapter);
        this.binding.btnCreateGroup.setOnClickListener(v -> showCreateGroupDialog());
        loadGroups();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadGroups();
    }

    public void loadGroups() {
        this.binding.pbGroupsLoading.setVisibility(View.VISIBLE);
        this.binding.tvEmptyGroups.setVisibility(View.GONE);
        this.adminRepository.getGroups(new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                binding.pbGroupsLoading.setVisibility(View.GONE);
                groupsList.clear();
                if (data != null && data.containsKey("groups")) {
                    Object obj = data.get("groups");
                    if (obj instanceof List) {
                        for (Object item : (List<?>) obj) {
                            if (item instanceof Map) {
                                groupsList.add((Map<String, Object>) item);
                            }
                        }
                    }
                }
                adapter.notifyDataSetChanged();
                if (groupsList.isEmpty()) {
                    binding.tvEmptyGroups.setText("No student groups found. Tap '+ New Group' to create one.");
                    binding.tvEmptyGroups.setVisibility(View.VISIBLE);
                } else {
                    binding.tvEmptyGroups.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbGroupsLoading.setVisibility(View.GONE);
                binding.tvEmptyGroups.setText(message != null ? message : "Failed to load groups.");
                binding.tvEmptyGroups.setVisibility(View.VISIBLE);
            }
        });
    }

    private void showCreateGroupDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (getResources().getDisplayMetrics().density * 16.0f);
        layout.setPadding(pad, pad, pad, pad);

        final EditText etName = new EditText(this);
        etName.setHint("Group Name (Required)");
        layout.addView(etName);

        final EditText etDesc = new EditText(this);
        etDesc.setHint("Description (Optional)");
        etDesc.setPadding(0, (int) (getResources().getDisplayMetrics().density * 12.0f), 0, 0);
        layout.addView(etDesc);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Create New Group")
                .setView(layout)
                .setPositiveButton("Proceed with PIN", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String desc = etDesc.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Group name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    com.quizora.app.utils.PinAuthDialog.show(
                            AdminStudentGroupsActivity.this,
                            "Create Student Group",
                            "Group Name: " + name,
                            pin -> executeCreateGroup(name, desc.isEmpty() ? null : desc, pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executeCreateGroup(String name, String desc, String pin) {
        binding.pbGroupsLoading.setVisibility(View.VISIBLE);
        adminRepository.createGroup(name, desc, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                Toast.makeText(AdminStudentGroupsActivity.this, "Group created successfully.", Toast.LENGTH_SHORT).show();
                loadGroups();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbGroupsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminStudentGroupsActivity.this, "Error: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showEditGroupDialog(final int groupId, String currentName, String currentDesc) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (getResources().getDisplayMetrics().density * 16.0f);
        layout.setPadding(pad, pad, pad, pad);

        final EditText etName = new EditText(this);
        etName.setHint("Group Name (Required)");
        etName.setText(currentName);
        etName.setSelection(etName.getText().length());
        layout.addView(etName);

        final EditText etDesc = new EditText(this);
        etDesc.setHint("Description (Optional)");
        etDesc.setText(currentDesc != null && !currentDesc.equals("No description") ? currentDesc : "");
        etDesc.setPadding(0, (int) (getResources().getDisplayMetrics().density * 12.0f), 0, 0);
        layout.addView(etDesc);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Rename / Edit Group")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = etName.getText().toString().trim();
                    String newDesc = etDesc.getText().toString().trim();
                    if (newName.isEmpty()) {
                        Toast.makeText(this, "Group name cannot be blank", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    binding.pbGroupsLoading.setVisibility(View.VISIBLE);
                    adminRepository.updateGroup(groupId, newName, newDesc.isEmpty() ? null : newDesc, new AdminRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (isFinishing()) return;
                            Toast.makeText(AdminStudentGroupsActivity.this, "Group updated successfully.", Toast.LENGTH_SHORT).show();
                            loadGroups();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (isFinishing()) return;
                            binding.pbGroupsLoading.setVisibility(View.GONE);
                            Toast.makeText(AdminStudentGroupsActivity.this, "Error: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeleteGroup(final int groupId, final String groupName) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Group")
                .setMessage("Are you sure you want to delete \"" + groupName + "\"?\n\nDeleting this group will NOT delete student accounts or remove students from Quizora.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    binding.pbGroupsLoading.setVisibility(View.VISIBLE);
                    adminRepository.deleteGroup(groupId, new AdminRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (isFinishing()) return;
                            Toast.makeText(AdminStudentGroupsActivity.this, "Group deleted successfully.", Toast.LENGTH_SHORT).show();
                            loadGroups();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (isFinishing()) return;
                            binding.pbGroupsLoading.setVisibility(View.GONE);
                            Toast.makeText(AdminStudentGroupsActivity.this, "Failed to delete group: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.ViewHolder> {
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_group, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> group = groupsList.get(position);
            int groupId = 0;
            if (group.get("id") instanceof Number) {
                groupId = ((Number) group.get("id")).intValue();
            }
            final int id = groupId;

            String name = "Group #" + id;
            if (group.containsKey("group_name") && group.get("group_name") != null) {
                name = String.valueOf(group.get("group_name"));
            } else if (group.containsKey("name") && group.get("name") != null) {
                name = String.valueOf(group.get("name"));
            }
            final String finalName = name;

            String desc = "No description";
            if (group.containsKey("description") && group.get("description") != null) {
                String d = String.valueOf(group.get("description")).trim();
                if (!d.isEmpty()) desc = d;
            }
            final String finalDesc = desc;

            int memberCount = 0;
            if (group.get("member_count") instanceof Number) {
                memberCount = ((Number) group.get("member_count")).intValue();
            }

            holder.tvName.setText(finalName);
            holder.tvDesc.setText(finalDesc);
            holder.tvMemberCount.setText(memberCount + " Students");

            holder.btnManage.setOnClickListener(v -> {
                Intent intent = new Intent(AdminStudentGroupsActivity.this, AdminGroupStudentSelectionActivity.class);
                intent.putExtra(AdminGroupStudentSelectionActivity.EXTRA_GROUP_ID, id);
                intent.putExtra(AdminGroupStudentSelectionActivity.EXTRA_GROUP_NAME, finalName);
                startActivity(intent);
            });

            if (holder.btnOverflow != null) {
                holder.btnOverflow.setOnClickListener(v -> {
                    PopupMenu popup = new PopupMenu(AdminStudentGroupsActivity.this, holder.btnOverflow);
                    popup.getMenu().add(0, 1, 0, "Rename / Edit Group");
                    popup.getMenu().add(0, 2, 1, "Delete Group");
                    popup.setOnMenuItemClickListener(item -> {
                        if (item.getItemId() == 1) {
                            showEditGroupDialog(id, finalName, finalDesc);
                            return true;
                        } else if (item.getItemId() == 2) {
                            confirmDeleteGroup(id, finalName);
                            return true;
                        }
                        return false;
                    });
                    popup.show();
                });
            }
        }

        @Override
        public int getItemCount() {
            return groupsList.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            TextView tvDesc;
            TextView tvMemberCount;
            MaterialButton btnManage;
            View btnOverflow;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvName = itemView.findViewById(R.id.tvGroupName);
                this.tvDesc = itemView.findViewById(R.id.tvGroupDescription);
                this.tvMemberCount = itemView.findViewById(R.id.tvGroupMemberCount);
                this.btnManage = itemView.findViewById(R.id.btnManageGroupMembers);
                this.btnOverflow = itemView.findViewById(R.id.btnGroupOverflow);
            }
        }
    }
}
