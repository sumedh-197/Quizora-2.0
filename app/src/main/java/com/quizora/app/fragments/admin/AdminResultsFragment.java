package com.quizora.app.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.activities.AdminAssessmentResultsActivity;
import com.quizora.app.adapters.AdminAssessmentResultAdapter;
import com.quizora.app.databinding.FragmentAdminResultsBinding;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;

public class AdminResultsFragment extends Fragment {

    private FragmentAdminResultsBinding binding;
    private AdminRepository adminRepository;
    private AdminAssessmentResultAdapter assessmentAdapter;
    private final List<AdminTestModel> testsList = new ArrayList<>();
    private String selectedStatusFilter = "ALL";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminResultsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adminRepository = new AdminRepository(requireContext());

        assessmentAdapter = new AdminAssessmentResultAdapter(test -> {
            if (test != null && test.getId() > 0) {
                Intent intent = new Intent(requireContext(), AdminAssessmentResultsActivity.class);
                intent.putExtra(AdminAssessmentResultsActivity.EXTRA_TEST_ID, test.getId());
                intent.putExtra(AdminAssessmentResultsActivity.EXTRA_TEST_TITLE, test.getTitle());
                intent.putExtra(AdminAssessmentResultsActivity.EXTRA_TEST_SUBJECT, test.getSubject());
                startActivity(intent);
            }
        });

        binding.rvAssessmentsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAssessmentsList.setAdapter(assessmentAdapter);

        setupFilters();
        setupSearch();

        binding.btnRetryResults.setOnClickListener(v -> loadAssessments());

        loadAssessments();
    }

    private void setupFilters() {
        binding.chipGroupTestStatus.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipTestCompleted) {
                selectedStatusFilter = "COMPLETED";
            } else if (checkedId == R.id.chipTestActive) {
                selectedStatusFilter = "ACTIVE";
            } else if (checkedId == R.id.chipTestScheduled) {
                selectedStatusFilter = "SCHEDULED";
            } else if (checkedId == R.id.chipTestDraft) {
                selectedStatusFilter = "DRAFT";
            } else {
                selectedStatusFilter = "ALL";
            }
            applyFilters();
        });
    }

    private void setupSearch() {
        binding.etSearchAssessments.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void applyFilters() {
        String query = binding.etSearchAssessments.getText() != null
                ? binding.etSearchAssessments.getText().toString() : "";
        assessmentAdapter.applyFilter(query, selectedStatusFilter);

        if (assessmentAdapter.getItemCount() == 0) {
            binding.layoutEmptyResults.setVisibility(View.VISIBLE);
            binding.rvAssessmentsList.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyResults.setVisibility(View.GONE);
            binding.rvAssessmentsList.setVisibility(View.VISIBLE);
        }
    }

    private void loadAssessments() {
        binding.pbResultsLoading.setVisibility(View.VISIBLE);
        binding.layoutErrorResults.setVisibility(View.GONE);
        binding.layoutEmptyResults.setVisibility(View.GONE);

        adminRepository.getTests(new AdminRepository.ApiCallback<List<AdminTestModel>>() {
            @Override
            public void onSuccess(List<AdminTestModel> data, String message) {
                if (!isAdded()) return;
                binding.pbResultsLoading.setVisibility(View.GONE);
                testsList.clear();

                if (data != null && !data.isEmpty()) {
                    testsList.addAll(data);
                    assessmentAdapter.setItems(testsList);
                    applyFilters();
                } else {
                    binding.layoutEmptyResults.setVisibility(View.VISIBLE);
                    binding.rvAssessmentsList.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                binding.pbResultsLoading.setVisibility(View.GONE);
                binding.layoutErrorResults.setVisibility(View.VISIBLE);
                binding.tvResultsErrorMessage.setText(message != null ? message : "Failed to load assessments.");
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh test cards when navigating back
        loadAssessments();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
