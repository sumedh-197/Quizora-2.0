package com.quizora.app.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ActivityPromotionDetailsBinding;
import com.quizora.app.databinding.ItemPromotionStudentBinding;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PromotionDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_PROMOTION_ID = "extra_promotion_id";

    private ActivityPromotionDetailsBinding binding;
    private AdminRepository adminRepository;
    private final List<Map<String, Object>> studentsList = new ArrayList<>();
    private PromotionStudentsAdapter adapter;
    private int promotionId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPromotionDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        binding.toolbarPromotionDetails.setNavigationOnClickListener(v -> finish());

        promotionId = getIntent().getIntExtra(EXTRA_PROMOTION_ID, 0);

        adapter = new PromotionStudentsAdapter();
        binding.rvPromotionStudents.setLayoutManager(new LinearLayoutManager(this));
        binding.rvPromotionStudents.setAdapter(adapter);

        loadPromotionDetails();
    }

    private void loadPromotionDetails() {
        if (promotionId <= 0) {
            Toast.makeText(this, "Invalid promotion ID.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.pbPromotionLoading.setVisibility(View.VISIBLE);
        binding.scrollPromotionContent.setVisibility(View.GONE);

        adminRepository.getPromotionDetails(promotionId, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbPromotionLoading.setVisibility(View.GONE);
                binding.scrollPromotionContent.setVisibility(View.VISIBLE);

                if (data != null) {
                    // 1. Promotion Details
                    Object promoObj = data.get("promotion");
                    if (promoObj instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> promo = (Map<String, Object>) promoObj;

                        String prevClass = promo.get("old_class") != null ? String.valueOf(promo.get("old_class"))
                                : (promo.get("from_class_name") != null ? String.valueOf(promo.get("from_class_name")) : "Initial Admission");
                        String currentClass = promo.get("new_class") != null ? String.valueOf(promo.get("new_class"))
                                : (promo.get("to_class_name") != null ? String.valueOf(promo.get("to_class_name")) : "N/A");
                        String date = promo.get("promoted_at") != null ? String.valueOf(promo.get("promoted_at")) : "";
                        String note = promo.get("session_note") != null ? String.valueOf(promo.get("session_note"))
                                : (promo.get("remarks") != null ? String.valueOf(promo.get("remarks")) : "");

                        int count = 0;
                        if (promo.get("student_count") instanceof Number) {
                            count = ((Number) promo.get("student_count")).intValue();
                        }

                        binding.tvPromoPrevClass.setText(prevClass);
                        binding.tvPromoCurrentClass.setText(currentClass);
                        binding.tvPromoDate.setText(date);
                        binding.tvPromoTotalStudents.setText(count + (count == 1 ? " Student" : " Students"));

                        if (!note.isEmpty() && !"null".equalsIgnoreCase(note)) {
                            binding.tvPromoSessionNote.setText(note);
                            binding.layoutPromoNote.setVisibility(View.VISIBLE);
                        } else {
                            binding.layoutPromoNote.setVisibility(View.GONE);
                        }
                    }

                    // 2. Students List
                    studentsList.clear();
                    Object studentsObj = data.get("students");
                    if (studentsObj instanceof List) {
                        for (Object o : (List<?>) studentsObj) {
                            if (o instanceof Map) {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> smap = (Map<String, Object>) o;
                                studentsList.add(smap);
                            }
                        }
                    }

                    adapter.notifyDataSetChanged();
                    binding.tvStudentCountBadge.setText(studentsList.size() + " Students");

                    if (studentsList.isEmpty()) {
                        binding.tvEmptyPromoStudents.setVisibility(View.VISIBLE);
                        binding.rvPromotionStudents.setVisibility(View.GONE);
                    } else {
                        binding.tvEmptyPromoStudents.setVisibility(View.GONE);
                        binding.rvPromotionStudents.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbPromotionLoading.setVisibility(View.GONE);
                Toast.makeText(PromotionDetailsActivity.this, "Failed to load details: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class PromotionStudentsAdapter extends RecyclerView.Adapter<PromotionStudentsAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemPromotionStudentBinding itemBinding = ItemPromotionStudentBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> student = studentsList.get(position);

            String name = student.get("full_name") != null ? String.valueOf(student.get("full_name"))
                    : (student.get("name") != null ? String.valueOf(student.get("name")) : "Student");
            String email = student.get("email") != null ? String.valueOf(student.get("email")) : "N/A";
            String prevClass = student.get("previous_class") != null ? String.valueOf(student.get("previous_class")) : "Initial";
            String currentClass = student.get("current_class") != null ? String.valueOf(student.get("current_class")) : "N/A";
            String status = student.get("status") != null ? String.valueOf(student.get("status")) : "ACTIVE";

            int studentId = 0;
            if (student.get("student_id") instanceof Number) {
                studentId = ((Number) student.get("student_id")).intValue();
            } else if (student.get("id") instanceof Number) {
                studentId = ((Number) student.get("id")).intValue();
            }

            holder.binding.tvStudentFullName.setText(name);
            holder.binding.tvStudentEmail.setText(email);
            holder.binding.tvStudentIdLabel.setText(studentId > 0 ? "ID: #" + studentId : "");
            holder.binding.tvStudentClassesTransition.setText(prevClass + " → " + currentClass);

            holder.binding.tvStudentStatusBadge.setText(status);
            if ("ACTIVE".equalsIgnoreCase(status)) {
                holder.binding.tvStudentStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                holder.binding.tvStudentStatusBadge.setTextColor(getResources().getColor(R.color.status_success));
            } else {
                holder.binding.tvStudentStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                holder.binding.tvStudentStatusBadge.setTextColor(getResources().getColor(R.color.status_danger));
            }

            final int sid = studentId;
            holder.itemView.setOnClickListener(v -> {
                if (sid > 0) {
                    android.content.Intent intent = new android.content.Intent(PromotionDetailsActivity.this, StudentDetailsActivity.class);
                    intent.putExtra(StudentDetailsActivity.EXTRA_STUDENT_ID, sid);
                    startActivity(intent);
                }
            });
        }

        @Override
        public int getItemCount() {
            return studentsList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemPromotionStudentBinding binding;

            ViewHolder(ItemPromotionStudentBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
