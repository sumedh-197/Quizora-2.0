package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.button.MaterialButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.R;
import com.quizora.app.adapters.AdminFeedbackAdapter;
import com.quizora.app.databinding.ActivityAdminFeedbackBinding;
import com.quizora.app.models.AdminFeedbackModel;
import com.quizora.app.models.AdminFeedbackSummaryModel;
import com.quizora.app.repository.AdminRepository;

import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * AdminFeedbackActivity
 *
 * Dedicated admin view for inspecting student feedback, platform ratings, and reviews.
 * Complaint/ticket resolution workflows (status, admin reply, resolve actions) have been
 * completely removed in favor of clean feedback inspection and student insights.
 */
public class AdminFeedbackActivity extends AppCompatActivity {

    private ActivityAdminFeedbackBinding binding;
    private AdminRepository adminRepository;
    private final Gson gson = new Gson();

    private final List<AdminFeedbackModel> allFeedbacks = new ArrayList<>();
    private final List<AdminFeedbackModel> filteredFeedbacks = new ArrayList<>();
    private AdminFeedbackAdapter adapter;

    // Filters
    private String selectedCategory = null; // null for All
    private Integer selectedRating = null;    // null for All
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminFeedbackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        setupToolbar();
        setupRecyclerView();
        setupSearch();
        setupFilterButtons();
        setupStateListeners();

        loadFeedbackData();
    }

    private void setupToolbar() {
        binding.toolbarFeedback.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new AdminFeedbackAdapter();
        adapter.setListener(this::openFeedbackDetailsActivity);
        binding.rvFeedback.setLayoutManager(new LinearLayoutManager(this));
        binding.rvFeedback.setAdapter(adapter);
    }

    private void setupSearch() {
        binding.etFeedbackSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim() : "";
                binding.btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnClearSearch.setOnClickListener(v -> {
            binding.etFeedbackSearch.setText("");
            searchQuery = "";
            applyFilters();
        });
    }

    private void setupFilterButtons() {
        // Category filters
        binding.btnFeedbackFilterAll.setOnClickListener(v -> setCategoryFilter(null));
        binding.btnFeedbackFilterTest.setOnClickListener(v -> setCategoryFilter("TEST_EXPERIENCE"));
        binding.btnFeedbackFilterApp.setOnClickListener(v -> setCategoryFilter("APP_PERFORMANCE"));
        binding.btnFeedbackFilterQuestion.setOnClickListener(v -> setCategoryFilter("QUESTION_ERROR"));
        binding.btnFeedbackFilterGeneral.setOnClickListener(v -> setCategoryFilter("GENERAL"));

        // Rating filters
        binding.btnFeedbackRatingAll.setOnClickListener(v -> setRatingFilter(null));
        binding.btnFeedbackRating5.setOnClickListener(v -> setRatingFilter(5));
        binding.btnFeedbackRating4.setOnClickListener(v -> setRatingFilter(4));
        binding.btnFeedbackRating3.setOnClickListener(v -> setRatingFilter(3));
        binding.btnFeedbackRating2.setOnClickListener(v -> setRatingFilter(2));
        binding.btnFeedbackRating1.setOnClickListener(v -> setRatingFilter(1));

        // Reset actions
        binding.btnResetActiveFilters.setOnClickListener(v -> resetAllFilters());
        binding.btnEmptyResetFilters.setOnClickListener(v -> resetAllFilters());

        updateFilterButtonStyles();
    }

    private void setupStateListeners() {
        binding.btnRetryFeedback.setOnClickListener(v -> loadFeedbackData());
    }

    private void setCategoryFilter(String category) {
        this.selectedCategory = category;
        updateFilterButtonStyles();
        applyFilters();
    }

    private void setRatingFilter(Integer rating) {
        this.selectedRating = rating;
        updateFilterButtonStyles();
        applyFilters();
    }

    private void resetAllFilters() {
        selectedCategory = null;
        selectedRating = null;
        searchQuery = "";
        binding.etFeedbackSearch.setText("");
        updateFilterButtonStyles();
        applyFilters();
    }

    private void updateFilterButtonStyles() {
        // Category buttons
        styleChip(binding.btnFeedbackFilterAll, selectedCategory == null);
        styleChip(binding.btnFeedbackFilterTest, "TEST_EXPERIENCE".equalsIgnoreCase(selectedCategory));
        styleChip(binding.btnFeedbackFilterApp, "APP_PERFORMANCE".equalsIgnoreCase(selectedCategory));
        styleChip(binding.btnFeedbackFilterQuestion, "QUESTION_ERROR".equalsIgnoreCase(selectedCategory));
        styleChip(binding.btnFeedbackFilterGeneral, "GENERAL".equalsIgnoreCase(selectedCategory));

        // Rating buttons
        styleChip(binding.btnFeedbackRatingAll, selectedRating == null);
        styleChip(binding.btnFeedbackRating5, selectedRating != null && selectedRating == 5);
        styleChip(binding.btnFeedbackRating4, selectedRating != null && selectedRating == 4);
        styleChip(binding.btnFeedbackRating3, selectedRating != null && selectedRating == 3);
        styleChip(binding.btnFeedbackRating2, selectedRating != null && selectedRating == 2);
        styleChip(binding.btnFeedbackRating1, selectedRating != null && selectedRating == 1);
    }

    private void styleChip(MaterialButton button, boolean isSelected) {
        if (isSelected) {
            button.setBackgroundColor(ContextCompat.getColor(this, R.color.brand_primary));
            button.setTextColor(ContextCompat.getColor(this, R.color.white));
            button.setStrokeColorResource(R.color.brand_primary);
        } else {
            button.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_card));
            button.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            button.setStrokeColorResource(R.color.border_light);
        }
    }

    private void loadFeedbackData() {
        binding.pbFeedbackLoading.setVisibility(View.VISIBLE);
        binding.layoutEmptyFeedback.setVisibility(View.GONE);
        binding.layoutErrorFeedback.setVisibility(View.GONE);
        binding.rvFeedback.setVisibility(View.GONE);

        // Fetch all student feedback without filtering by complaint status
        adminRepository.getFeedback(null, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbFeedbackLoading.setVisibility(View.GONE);
                allFeedbacks.clear();

                if (data != null && data.containsKey("feedbacks")) {
                    Object fbObj = data.get("feedbacks");
                    String json = gson.toJson(fbObj);
                    Type listType = new TypeToken<List<AdminFeedbackModel>>() {}.getType();
                    List<AdminFeedbackModel> parsedList = gson.fromJson(json, listType);
                    if (parsedList != null) {
                        allFeedbacks.addAll(parsedList);
                    }
                }

                // Check for server-side summary or compute locally
                AdminFeedbackSummaryModel summary = null;
                if (data != null && data.containsKey("summary")) {
                    try {
                        String summaryJson = gson.toJson(data.get("summary"));
                        summary = gson.fromJson(summaryJson, AdminFeedbackSummaryModel.class);
                    } catch (Exception ignored) {}
                }

                updateMetricsBanner(summary);
                applyFilters();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbFeedbackLoading.setVisibility(View.GONE);
                binding.layoutEmptyFeedback.setVisibility(View.GONE);
                binding.rvFeedback.setVisibility(View.GONE);
                binding.layoutErrorFeedback.setVisibility(View.VISIBLE);
                binding.tvErrorFeedbackSubtitle.setText(message != null ? message : "Failed to load student feedback.");
                Toast.makeText(AdminFeedbackActivity.this, "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateMetricsBanner(AdminFeedbackSummaryModel serverSummary) {
        if (serverSummary != null && serverSummary.getTotalCount() > 0) {
            binding.tvOverviewAvgRating.setText(String.format(Locale.US, "%.1f", serverSummary.getAverageRating()));
            binding.tvOverviewTotalCount.setText(String.valueOf(serverSummary.getTotalCount()));

            int highStars = serverSummary.getStars5() + serverSummary.getStars4();
            int satisfactionPct = Math.round((highStars * 100f) / serverSummary.getTotalCount());
            binding.tvOverviewSatisfaction.setText(satisfactionPct + "%");
        } else if (!allFeedbacks.isEmpty()) {
            double sum = 0;
            int highCount = 0;
            for (AdminFeedbackModel m : allFeedbacks) {
                int r = m.getRating();
                sum += r;
                if (r >= 4) {
                    highCount++;
                }
            }
            double avg = sum / allFeedbacks.size();
            int satisfactionPct = Math.round((highCount * 100f) / allFeedbacks.size());

            binding.tvOverviewAvgRating.setText(String.format(Locale.US, "%.1f", avg));
            binding.tvOverviewTotalCount.setText(String.valueOf(allFeedbacks.size()));
            binding.tvOverviewSatisfaction.setText(satisfactionPct + "%");
        } else {
            binding.tvOverviewAvgRating.setText("0.0");
            binding.tvOverviewTotalCount.setText("0");
            binding.tvOverviewSatisfaction.setText("100%");
        }
    }

    private void applyFilters() {
        filteredFeedbacks.clear();
        String queryLower = searchQuery.toLowerCase(Locale.US);

        for (AdminFeedbackModel item : allFeedbacks) {
            // Category check
            if (selectedCategory != null && !selectedCategory.equalsIgnoreCase(item.getCategory())) {
                continue;
            }

            // Rating check
            if (selectedRating != null && item.getRating() != selectedRating) {
                continue;
            }

            // Search query check
            if (!queryLower.isEmpty()) {
                String name = item.getFullName().toLowerCase(Locale.US);
                String email = item.getEmail().toLowerCase(Locale.US);
                String className = item.getClassName().toLowerCase(Locale.US);
                String msg = item.getMessage().toLowerCase(Locale.US);

                if (!name.contains(queryLower) &&
                        !email.contains(queryLower) &&
                        !className.contains(queryLower) &&
                        !msg.contains(queryLower)) {
                    continue;
                }
            }

            filteredFeedbacks.add(item);
        }

        adapter.setItems(filteredFeedbacks);

        boolean isFilteringActive = selectedCategory != null || selectedRating != null || !searchQuery.isEmpty();
        binding.btnResetActiveFilters.setVisibility(isFilteringActive ? View.VISIBLE : View.GONE);

        if (filteredFeedbacks.isEmpty()) {
            binding.layoutEmptyFeedback.setVisibility(View.VISIBLE);
            binding.rvFeedback.setVisibility(View.GONE);
            if (isFilteringActive) {
                binding.tvEmptyFeedbackSubtitle.setText("No student feedback matches your selected filters or search query.");
                binding.btnEmptyResetFilters.setVisibility(View.VISIBLE);
            } else {
                binding.tvEmptyFeedbackSubtitle.setText("No student feedback has been submitted yet.");
                binding.btnEmptyResetFilters.setVisibility(View.GONE);
            }
            binding.tvFeedbackCountSummary.setText("Showing 0 feedbacks");
        } else {
            binding.layoutEmptyFeedback.setVisibility(View.GONE);
            binding.rvFeedback.setVisibility(View.VISIBLE);
            binding.tvFeedbackCountSummary.setText("Showing " + filteredFeedbacks.size() + " of " + allFeedbacks.size() + " feedbacks");
        }
    }

    private void openFeedbackDetailsActivity(AdminFeedbackModel item) {
        if (item == null) return;
        Intent intent = AdminFeedbackDetailsActivity.createIntent(this, item);
        startActivity(intent);
    }
}
