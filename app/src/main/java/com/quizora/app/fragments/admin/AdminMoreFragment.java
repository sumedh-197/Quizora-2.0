package com.quizora.app.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.activities.AdminAnnouncementsActivity;
import com.quizora.app.activities.AdminClassPromotionActivity;
import com.quizora.app.activities.AdminFeedbackActivity;
import com.quizora.app.activities.AdminMainActivity;
import com.quizora.app.activities.AdminNotificationsActivity;
import com.quizora.app.activities.AdminProfileRequestsActivity;
import com.quizora.app.activities.AdminRequestsActivity;
import com.quizora.app.activities.AdminSecurityActivity;
import com.quizora.app.activities.AdminStudentGroupsActivity;
import com.quizora.app.activities.AboutQuizoraActivity;
import com.quizora.app.activities.AppVersionActivity;
import com.quizora.app.activities.ManagePinActivity;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.databinding.FragmentAdminMoreBinding;
import com.quizora.app.session.SessionManager;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminMoreFragment extends Fragment {

    private FragmentAdminMoreBinding binding;
    private SessionManager sessionManager;
    private ApiEndpoints apiEndpoints;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminMoreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = SessionManager.getInstance(requireContext());
        apiEndpoints = ApiClient.getRetrofit(requireContext()).create(ApiEndpoints.class);

        // Populate initial profile details from session
        String initialName = sessionManager.getUserFullName() != null ? sessionManager.getUserFullName() : "System Administrator";
        String initialEmail = sessionManager.getUserEmail() != null ? sessionManager.getUserEmail() : "admin@quizora.com";
        setAdminDisplay(initialName, initialEmail);


        // Admin Profile Card: Static non-clickable identity banner
        binding.cardAdminProfile.setClickable(false);
        binding.cardAdminProfile.setFocusable(false);

        // Section 1: MANAGEMENT
        binding.rowProfileRequests.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminRequestsActivity.class));
        });

        binding.rowStudentGroups.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminStudentGroupsActivity.class));
        });

        binding.rowClassPromotion.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminClassPromotionActivity.class));
        });

        binding.rowAcademicClasses.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), com.quizora.app.activities.AdminClassesActivity.class));
        });

        // Section 2: COMMUNICATION
        binding.rowAnnouncements.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminAnnouncementsActivity.class));
        });

        binding.rowFeedback.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminFeedbackActivity.class));
        });

        binding.rowAdminComplaints.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), com.quizora.app.activities.AdminComplaintsActivity.class));
        });

        binding.rowAdminHelpContent.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), com.quizora.app.activities.AdminHelpContentActivity.class));
        });

        binding.rowNotifications.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminNotificationsActivity.class));
        });

        // Section 3: SECURITY & ACCESS
        binding.rowAdminSecurity.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminSecurityActivity.class));
        });

        binding.rowManagePin.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), ManagePinActivity.class));
        });

        // Section 4: SYSTEM
        binding.rowAppVersion.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AppVersionActivity.class));
        });

        binding.rowAboutQuizora.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AboutQuizoraActivity.class));
        });

        // Section 5: SIGN OUT
        binding.rowSignOut.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).confirmLogout();
            }
        });

        // Load live dynamic data from backend
        loadAdminProfile();
        loadPendingProfileRequests();
        loadPendingComplaints();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadPendingProfileRequests();
        loadPendingComplaints();
    }

    private void setAdminDisplay(String name, String email) {
        if (binding == null) return;

        if (name != null && !name.trim().isEmpty()) {
            binding.tvAdminProfileName.setText(name);
            String[] parts = name.trim().split("\\s+");
            String initials = "";
            if (parts.length >= 2) {
                initials = ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
            } else if (parts.length == 1 && parts[0].length() > 0) {
                initials = parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
            }
            binding.tvAdminInitials.setText(initials.isEmpty() ? "SA" : initials);
        }

        if (email != null && !email.trim().isEmpty()) {
            binding.tvAdminProfileEmail.setText(email);
        }
    }

    private void loadAdminProfile() {
        apiEndpoints.getAdminProfile().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (!isAdded() || binding == null) return;
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    Map<String, Object> data = response.body().getData();
                    Object profileObj = data.get("profile");
                    if (profileObj instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> prof = (Map<String, Object>) profileObj;
                        String name = prof.get("full_name") != null ? String.valueOf(prof.get("full_name")) : null;
                        String email = prof.get("email") != null ? String.valueOf(prof.get("email")) : null;
                        setAdminDisplay(name, email);
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                // Keep current session display if network fails
            }
        });
    }

    private void loadPendingProfileRequests() {
        apiEndpoints.getAdminProfileRequests("PENDING").enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (!isAdded() || binding == null) return;
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    Map<String, Object> data = response.body().getData();
                    Object requestsObj = data.get("requests");
                    if (requestsObj instanceof List) {
                        List<?> list = (List<?>) requestsObj;
                        int count = list.size();
                        if (count > 0) {
                            binding.tvPendingRequestsBadge.setVisibility(View.VISIBLE);
                            binding.tvPendingRequestsBadge.setText(count + " Pending");
                        } else {
                            binding.tvPendingRequestsBadge.setVisibility(View.GONE);
                        }
                        return;
                    }
                }
                if (binding != null) {
                    binding.tvPendingRequestsBadge.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                binding.tvPendingRequestsBadge.setVisibility(View.GONE);
            }
        });
    }

    private void loadPendingComplaints() {
        apiEndpoints.getAdminComplaints("PENDING", "ALL", "").enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (!isAdded() || binding == null) return;
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    Map<String, Object> data = response.body().getData();
                    if (data.containsKey("counts") && data.get("counts") instanceof Map) {
                        Map<?, ?> counts = (Map<?, ?>) data.get("counts");
                        Object pending = counts.get("pending");
                        int pCount = pending instanceof Number ? ((Number) pending).intValue() : 0;
                        if (pCount > 0) {
                            binding.tvPendingComplaintsBadge.setVisibility(View.VISIBLE);
                            binding.tvPendingComplaintsBadge.setText(pCount + " Pending");
                            return;
                        }
                    }
                }
                if (binding != null) {
                    binding.tvPendingComplaintsBadge.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                binding.tvPendingComplaintsBadge.setVisibility(View.GONE);
            }
        });
    }

    private void showVersionDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("App Version")
                .setMessage("Quizora Enterprise Assessment System\n\nVersion: 2.0.0\nBuild: 2026.1 (Production)\nEnvironment: Stable\nStatus: Up to date")
                .setPositiveButton("OK", null)
                .show();
    }

    private void showAboutDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("About Quizora")
                .setMessage("Quizora 2.0 is a secure, tamper-resistant examination and evaluation platform.\n\n"
                        + "Features:\n"
                        + "• Anti-cheating & kiosk enforcement\n"
                        + "• Real-time atomic grading\n"
                        + "• Role-based access control\n"
                        + "• Academic class & batch management\n\n"
                        + "© 2026 Quizora Academic Technologies. All rights reserved.")
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
