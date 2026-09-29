package com.quizora.app.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.button.MaterialButton;
import com.quizora.app.R;
import com.quizora.app.activities.CreateTestActivity;
import com.quizora.app.activities.TestDetailsActivity;
import com.quizora.app.adapters.AdminTestAdapter;
import com.quizora.app.databinding.FragmentAdminTestsBinding;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.repository.AdminRepository;

import java.util.List;

public class AdminTestsFragment extends Fragment {

    private FragmentAdminTestsBinding binding;
    private AdminRepository adminRepository;
    private AdminTestAdapter testAdapter;
    private String currentStatusFilter = "ALL";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminTestsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adminRepository = new AdminRepository(requireContext());

        testAdapter = new AdminTestAdapter(test -> {
            Intent intent = new Intent(requireContext(), TestDetailsActivity.class);
            intent.putExtra("test_id", test.getId());
            startActivity(intent);
        });

        binding.rvTestsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTestsList.setAdapter(testAdapter);

        binding.btnCreateNewTest.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), CreateTestActivity.class);
            startActivity(intent);
        });

        setupFilterButtons();

        binding.etTestSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyCurrentFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnRetryTests.setOnClickListener(v -> loadTests());

        loadTests();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh list when returning from Create or Edit screen
        loadTests();
    }

    private void setupFilterButtons() {
        binding.btnFilterAllTests.setOnClickListener(v -> setFilter("ALL"));
        binding.btnFilterDraftTests.setOnClickListener(v -> setFilter("DRAFT"));
        binding.btnFilterPublishedTests.setOnClickListener(v -> setFilter("PUBLISHED"));
        binding.btnFilterLiveTests.setOnClickListener(v -> setFilter("LIVE"));
        binding.btnFilterCompletedTests.setOnClickListener(v -> setFilter("COMPLETED"));
        updateFilterButtonStyles();
    }

    private void setFilter(String status) {
        currentStatusFilter = status;
        updateFilterButtonStyles();
        applyCurrentFilters();
    }

    private void updateFilterButtonStyles() {
        int activeBg = getResources().getColor(R.color.brand_primary);
        int activeText = getResources().getColor(R.color.white);
        int inactiveText = getResources().getColor(R.color.text_secondary);

        setFilterBtn(binding.btnFilterAllTests, "ALL".equals(currentStatusFilter), activeBg, activeText, inactiveText);
        setFilterBtn(binding.btnFilterDraftTests, "DRAFT".equals(currentStatusFilter), activeBg, activeText, inactiveText);
        setFilterBtn(binding.btnFilterPublishedTests, "PUBLISHED".equals(currentStatusFilter), activeBg, activeText, inactiveText);
        setFilterBtn(binding.btnFilterLiveTests, "LIVE".equals(currentStatusFilter), activeBg, activeText, inactiveText);
        setFilterBtn(binding.btnFilterCompletedTests, "COMPLETED".equals(currentStatusFilter), activeBg, activeText, inactiveText);
    }

    private void setFilterBtn(MaterialButton btn, boolean isSelected, int activeBg, int activeText, int inactiveText) {
        if (isSelected) {
            btn.setBackgroundColor(activeBg);
            btn.setTextColor(activeText);
        } else {
            btn.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            btn.setTextColor(inactiveText);
        }
    }

    private void applyCurrentFilters() {
        if (binding == null || testAdapter == null) return;
        String query = binding.etTestSearch.getText() != null ? binding.etTestSearch.getText().toString() : "";
        testAdapter.applyFilter(query, currentStatusFilter);

        if (testAdapter.getFilteredCount() == 0) {
            binding.tvEmptyTests.setVisibility(View.VISIBLE);
            binding.rvTestsList.setVisibility(View.GONE);
        } else {
            binding.tvEmptyTests.setVisibility(View.GONE);
            binding.rvTestsList.setVisibility(View.VISIBLE);
        }
    }

    private void loadTests() {
        binding.pbTestsLoading.setVisibility(View.VISIBLE);
        binding.errorViewTests.setVisibility(View.GONE);
        binding.tvEmptyTests.setVisibility(View.GONE);

        adminRepository.getTests(new AdminRepository.ApiCallback<List<AdminTestModel>>() {
            @Override
            public void onSuccess(List<AdminTestModel> tests, String message) {
                if (binding == null) return;
                binding.pbTestsLoading.setVisibility(View.GONE);

                if (tests != null && !tests.isEmpty()) {
                    testAdapter.setData(tests);
                    applyCurrentFilters();
                } else {
                    testAdapter.setData(null);
                    binding.rvTestsList.setVisibility(View.GONE);
                    binding.tvEmptyTests.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (binding == null) return;
                binding.pbTestsLoading.setVisibility(View.GONE);
                binding.errorViewTests.setVisibility(View.VISIBLE);
                binding.tvTestsError.setText(message != null ? message : "Failed to load tests.");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
