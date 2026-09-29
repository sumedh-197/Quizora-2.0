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
import com.quizora.app.R;
import com.quizora.app.activities.AdminGroupStudentSelectionActivity;
import com.quizora.app.databinding.ActivityAdminGroupStudentSelectionBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/* loaded from: classes14.dex */
public class AdminGroupStudentSelectionActivity extends AppCompatActivity {
    public static final String EXTRA_GROUP_ID = "extra_group_id";
    public static final String EXTRA_GROUP_NAME = "extra_group_name";
    private SelectionAdapter adapter;
    private AdminRepository adminRepository;
    private ActivityAdminGroupStudentSelectionBinding binding;
    private int groupId;
    private String groupName;
    private final List<UserModel> allStudents = new ArrayList();
    private final List<UserModel> displayedStudents = new ArrayList();
    private final Set<Integer> selectedStudentIds = new HashSet();

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminGroupStudentSelectionBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.groupId = getIntent().getIntExtra(EXTRA_GROUP_ID, 0);
        this.groupName = getIntent().getStringExtra(EXTRA_GROUP_NAME);
        if (this.groupName != null) {
            this.binding.toolbarGroupSelection.setTitle("Select Members: " + this.groupName);
        }
        this.binding.toolbarGroupSelection.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminGroupStudentSelectionActivity.this.m7319xdcdb65c7(view);
            }
        });
        this.adapter = new SelectionAdapter();
        this.binding.rvSelectStudents.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvSelectStudents.setAdapter(this.adapter);
        this.binding.etSearchSelection.addTextChangedListener(new TextWatcher() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                AdminGroupStudentSelectionActivity.this.filterStudents(s != null ? s.toString() : "");
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable s) {
            }
        });
        this.binding.btnSaveGroupSelection.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminGroupStudentSelectionActivity.this.m7320x470aede6(view);
            }
        });
        loadData();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7319xdcdb65c7(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7320x470aede6(View v) {
        saveGroupMembers();
    }

    private void loadData() {
        this.binding.pbSelectionLoading.setVisibility(0);
        this.adminRepository.getGroupMembers(this.groupId, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity.2
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminGroupStudentSelectionActivity.this.selectedStudentIds.clear();
                if (data != null && data.containsKey("members")) {
                    Object membersObj = data.get("members");
                    if (membersObj instanceof List) {
                        for (Object item : (List) membersObj) {
                            if (item instanceof Map) {
                                Map<?, ?> memberMap = (Map) item;
                                if (memberMap.get("id") instanceof Number) {
                                    AdminGroupStudentSelectionActivity.this.selectedStudentIds.add(Integer.valueOf(((Number) memberMap.get("id")).intValue()));
                                }
                            }
                        }
                    }
                }
                AdminGroupStudentSelectionActivity.this.updateCountLabel();
                AdminGroupStudentSelectionActivity.this.loadAllStudents();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminGroupStudentSelectionActivity.this.loadAllStudents();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadAllStudents() {
        this.adminRepository.getStudents("APPROVED", null, new AdminRepository.ApiCallback<List<UserModel>>() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity.3
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<UserModel> data, String message) {
                AdminGroupStudentSelectionActivity.this.binding.pbSelectionLoading.setVisibility(8);
                AdminGroupStudentSelectionActivity.this.allStudents.clear();
                if (data != null) {
                    AdminGroupStudentSelectionActivity.this.allStudents.addAll(data);
                }
                AdminGroupStudentSelectionActivity.this.filterStudents(AdminGroupStudentSelectionActivity.this.binding.etSearchSelection.getText() != null ? AdminGroupStudentSelectionActivity.this.binding.etSearchSelection.getText().toString() : "");
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminGroupStudentSelectionActivity.this.binding.pbSelectionLoading.setVisibility(8);
                AdminGroupStudentSelectionActivity.this.binding.tvEmptySelection.setText(message != null ? message : "Failed to load students.");
                AdminGroupStudentSelectionActivity.this.binding.tvEmptySelection.setVisibility(0);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void filterStudents(String query) {
        String lower = query.trim().toLowerCase();
        this.displayedStudents.clear();
        Iterator<UserModel> it = this.allStudents.iterator();
        while (true) {
            boolean matches = false;
            if (!it.hasNext()) {
                break;
            }
            UserModel student = it.next();
            if (lower.isEmpty() || ((student.getFullName() != null && student.getFullName().toLowerCase().contains(lower)) || ((student.getEmail() != null && student.getEmail().toLowerCase().contains(lower)) || (student.getClassName() != null && student.getClassName().toLowerCase().contains(lower))))) {
                matches = true;
            }
            if (matches) {
                this.displayedStudents.add(student);
            }
        }
        this.adapter.notifyDataSetChanged();
        boolean isEmpty = this.displayedStudents.isEmpty();
        ActivityAdminGroupStudentSelectionBinding activityAdminGroupStudentSelectionBinding = this.binding;
        if (isEmpty) {
            activityAdminGroupStudentSelectionBinding.tvEmptySelection.setText("No students match your query.");
            this.binding.tvEmptySelection.setVisibility(0);
        } else {
            activityAdminGroupStudentSelectionBinding.tvEmptySelection.setVisibility(8);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCountLabel() {
        this.binding.tvSelectedCount.setText(this.selectedStudentIds.size() + " selected");
    }

    private void saveGroupMembers() {
        this.binding.pbSelectionLoading.setVisibility(0);
        this.binding.btnSaveGroupSelection.setEnabled(false);
        List<Integer> ids = new ArrayList<>(this.selectedStudentIds);
        this.adminRepository.addGroupMembers(this.groupId, ids, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity.4
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminGroupStudentSelectionActivity.this.binding.pbSelectionLoading.setVisibility(8);
                AdminGroupStudentSelectionActivity.this.binding.btnSaveGroupSelection.setEnabled(true);
                Toast.makeText(AdminGroupStudentSelectionActivity.this, "Group members updated successfully.", 0).show();
                AdminGroupStudentSelectionActivity.this.finish();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminGroupStudentSelectionActivity.this.binding.pbSelectionLoading.setVisibility(8);
                AdminGroupStudentSelectionActivity.this.binding.btnSaveGroupSelection.setEnabled(true);
                Toast.makeText(AdminGroupStudentSelectionActivity.this, "Error: " + message, 1).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes14.dex */
    public class SelectionAdapter extends RecyclerView.Adapter<SelectionAdapter.ViewHolder> {
        private SelectionAdapter() {
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_select_student, parent, false);
            return new ViewHolder(view);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(final ViewHolder holder, int position) {
            UserModel student = (UserModel) AdminGroupStudentSelectionActivity.this.displayedStudents.get(position);
            final int studentId = student.getId();
            holder.tvName.setText(student.getFullName());
            holder.tvEmail.setText(student.getEmail());
            holder.tvClass.setText(student.getClassName() != null ? "Class: " + student.getClassName() : "Unassigned");
            holder.checkBox.setOnCheckedChangeListener(null);
            holder.checkBox.setChecked(AdminGroupStudentSelectionActivity.this.selectedStudentIds.contains(Integer.valueOf(studentId)));
            holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity$SelectionAdapter$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AdminGroupStudentSelectionActivity.SelectionAdapter.this.m7321x97bce452(studentId, holder, view);
                }
            });
            holder.checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.quizora.app.activities.AdminGroupStudentSelectionActivity$SelectionAdapter$$ExternalSyntheticLambda1
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    AdminGroupStudentSelectionActivity.SelectionAdapter.this.m7322x3f38be13(studentId, compoundButton, z);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7321x97bce452(int studentId, ViewHolder holder, View v) {
            boolean willCheck = !AdminGroupStudentSelectionActivity.this.selectedStudentIds.contains(Integer.valueOf(studentId));
            AdminGroupStudentSelectionActivity adminGroupStudentSelectionActivity = AdminGroupStudentSelectionActivity.this;
            if (willCheck) {
                adminGroupStudentSelectionActivity.selectedStudentIds.add(Integer.valueOf(studentId));
            } else {
                adminGroupStudentSelectionActivity.selectedStudentIds.remove(Integer.valueOf(studentId));
            }
            holder.checkBox.setChecked(willCheck);
            AdminGroupStudentSelectionActivity.this.updateCountLabel();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7322x3f38be13(int studentId, CompoundButton buttonView, boolean isChecked) {
            AdminGroupStudentSelectionActivity adminGroupStudentSelectionActivity = AdminGroupStudentSelectionActivity.this;
            if (isChecked) {
                adminGroupStudentSelectionActivity.selectedStudentIds.add(Integer.valueOf(studentId));
            } else {
                adminGroupStudentSelectionActivity.selectedStudentIds.remove(Integer.valueOf(studentId));
            }
            AdminGroupStudentSelectionActivity.this.updateCountLabel();
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemCount() {
            return AdminGroupStudentSelectionActivity.this.displayedStudents.size();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        /* loaded from: classes14.dex */
        public class ViewHolder extends RecyclerView.ViewHolder {
            MaterialCheckBox checkBox;
            TextView tvClass;
            TextView tvEmail;
            TextView tvName;

            ViewHolder(View itemView) {
                super(itemView);
                this.tvName = (TextView) itemView.findViewById(R.id.tvSelectStudentName);
                this.tvEmail = (TextView) itemView.findViewById(R.id.tvSelectStudentEmail);
                this.tvClass = (TextView) itemView.findViewById(R.id.tvSelectStudentClass);
                this.checkBox = (MaterialCheckBox) itemView.findViewById(R.id.cbSelectStudent);
            }
        }
    }
}
