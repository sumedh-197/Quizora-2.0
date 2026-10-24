package com.quizora.app.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminHelpContentBinding;
import com.quizora.app.databinding.ItemAdminHelpFaqBinding;
import com.quizora.app.repository.SupportRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin Help & Support Activity
 * Displays and manages knowledge base FAQs:
 * - Section 1 (Default): Student FAQs (editable, toggleable, deletable by admin with EN/HI/MR translations)
 * - Section 2: Admin FAQs (read-only internal reference guidance)
 */
public class AdminHelpContentActivity extends AppCompatActivity {

    private ActivityAdminHelpContentBinding binding;
    private SupportRepository supportRepository;
    private final List<Map<String, Object>> studentFaqs = new ArrayList<>();
    private final List<Map<String, Object>> adminFaqs = new ArrayList<>();
    private int currentTab = 0; // 0 = Student FAQs (default), 1 = Admin FAQs

    private FaqAdapter faqAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminHelpContentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarAdminHelp.setNavigationOnClickListener(v -> finish());

        // Setup RecyclerView
        faqAdapter = new FaqAdapter();
        binding.rvAdminHelpItems.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAdminHelpItems.setAdapter(faqAdapter);

        // Section Tabs Listener (0: Student FAQs, 1: Admin FAQs)
        binding.tabLayoutAdminHelp.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                renderCurrentTab();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        binding.fabAddFaq.setOnClickListener(v -> showAddFaqDialog(null));

        // Initial Load - Student FAQs is default
        TabLayout.Tab firstTab = binding.tabLayoutAdminHelp.getTabAt(0);
        if (firstTab != null) {
            firstTab.select();
        }
        loadFaqs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFaqs();
    }

    @SuppressWarnings("unchecked")
    private void loadFaqs() {
        binding.pbAdminHelpLoading.setVisibility(View.VISIBLE);
        binding.layoutAdminHelpEmpty.setVisibility(View.GONE);

        supportRepository.getAdminFaqs(new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                studentFaqs.clear();
                adminFaqs.clear();

                if (data != null && data.containsKey("faqs")) {
                    List<?> rawList = (List<?>) data.get("faqs");
                    for (Object item : rawList) {
                        if (item instanceof Map) {
                            Map<String, Object> faqMap = (Map<String, Object>) item;
                            String audience = faqMap.containsKey("audience")
                                    ? String.valueOf(faqMap.get("audience")) : "";
                            String cat = faqMap.containsKey("category_key")
                                    ? String.valueOf(faqMap.get("category_key")) : "";

                            if ("ADMIN".equalsIgnoreCase(audience) || "admin".equalsIgnoreCase(cat)) {
                                adminFaqs.add(faqMap);
                            } else {
                                studentFaqs.add(faqMap);
                            }
                        }
                    }
                }

                renderCurrentTab();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                Toast.makeText(AdminHelpContentActivity.this, "Failed to load FAQs: " + message, Toast.LENGTH_SHORT).show();
                renderCurrentTab();
            }
        });
    }

    private void renderCurrentTab() {
        if (currentTab == 0) {
            // Student FAQs section
            faqAdapter.setReadOnly(false);
            faqAdapter.setFaqs(studentFaqs);
            binding.fabAddFaq.setVisibility(View.VISIBLE);

            if (studentFaqs.isEmpty()) {
                binding.layoutAdminHelpEmpty.setVisibility(View.VISIBLE);
                binding.tvAdminHelpEmptyTitle.setText("No Student FAQs Available");
                binding.tvAdminHelpEmptySubtitle.setText("Tap '+ Add FAQ' below to create a student-facing FAQ.");
            } else {
                binding.layoutAdminHelpEmpty.setVisibility(View.GONE);
            }
        } else {
            // Admin FAQs section: strictly read-only
            faqAdapter.setReadOnly(true);
            faqAdapter.setFaqs(adminFaqs);
            binding.fabAddFaq.setVisibility(View.GONE);

            if (adminFaqs.isEmpty()) {
                binding.layoutAdminHelpEmpty.setVisibility(View.VISIBLE);
                binding.tvAdminHelpEmptyTitle.setText("No Admin FAQs Available");
                binding.tvAdminHelpEmptySubtitle.setText("Internal administrator guidance and reference FAQs will appear here once configured.");
            } else {
                binding.layoutAdminHelpEmpty.setVisibility(View.GONE);
            }
        }
    }

    private void showAddFaqDialog(Map<String, Object> existing) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_add_faq, null);
        EditText etCat = dialogView.findViewById(R.id.etFaqCategoryKey);
        EditText etQEn = dialogView.findViewById(R.id.etFaqQuestionEn);
        EditText etAEn = dialogView.findViewById(R.id.etFaqAnswerEn);
        EditText etQHi = dialogView.findViewById(R.id.etFaqQuestionHi);
        EditText etAHi = dialogView.findViewById(R.id.etFaqAnswerHi);
        EditText etQMr = dialogView.findViewById(R.id.etFaqQuestionMr);
        EditText etAMr = dialogView.findViewById(R.id.etFaqAnswerMr);

        final int existingId;
        if (existing != null) {
            existingId = existing.containsKey("id") && existing.get("id") instanceof Number
                    ? ((Number) existing.get("id")).intValue() : 0;

            if (existing.containsKey("category_key") && existing.get("category_key") != null) {
                etCat.setText(String.valueOf(existing.get("category_key")));
            }

            if (existing.containsKey("translations") && existing.get("translations") instanceof Map) {
                Map<?, ?> trans = (Map<?, ?>) existing.get("translations");
                if (trans.containsKey("en") && trans.get("en") instanceof Map) {
                    Map<?, ?> en = (Map<?, ?>) trans.get("en");
                    if (en.get("question") != null) etQEn.setText(String.valueOf(en.get("question")));
                    if (en.get("answer") != null) etAEn.setText(String.valueOf(en.get("answer")));
                }
                if (trans.containsKey("hi") && trans.get("hi") instanceof Map) {
                    Map<?, ?> hi = (Map<?, ?>) trans.get("hi");
                    if (hi.get("question") != null) etQHi.setText(String.valueOf(hi.get("question")));
                    if (hi.get("answer") != null) etAHi.setText(String.valueOf(hi.get("answer")));
                }
                if (trans.containsKey("mr") && trans.get("mr") instanceof Map) {
                    Map<?, ?> mr = (Map<?, ?>) trans.get("mr");
                    if (mr.get("question") != null) etQMr.setText(String.valueOf(mr.get("question")));
                    if (mr.get("answer") != null) etAMr.setText(String.valueOf(mr.get("answer")));
                }
            }
        } else {
            existingId = 0;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Add Student FAQ" : "Edit Student FAQ")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String qEn = etQEn.getText().toString().trim();
                    String aEn = etAEn.getText().toString().trim();
                    if (qEn.isEmpty() || aEn.isEmpty()) {
                        Toast.makeText(this, "English Question and Answer are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!isEnglishOnly(qEn) || !isEnglishOnly(aEn)) {
                        Toast.makeText(this, "FAQs must be in English only. Multilingual translations are handled by Quizora Assistant.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    Map<String, Object> req = new HashMap<>();
                    if (existingId > 0) {
                        req.put("faq_id", existingId);
                    }
                    String cat = etCat.getText().toString().trim();
                    req.put("category_key", cat.isEmpty() ? "general" : cat);
                    req.put("audience", "STUDENT");
                    req.put("is_published", true);

                    Map<String, Object> trans = new HashMap<>();
                    Map<String, String> enMap = new HashMap<>();
                    enMap.put("question", qEn);
                    enMap.put("answer", aEn);
                    trans.put("en", enMap);

                    String qHi = etQHi.getText().toString().trim();
                    String aHi = etAHi.getText().toString().trim();
                    if (!qHi.isEmpty() && !aHi.isEmpty()) {
                        Map<String, String> hiMap = new HashMap<>();
                        hiMap.put("question", qHi);
                        hiMap.put("answer", aHi);
                        trans.put("hi", hiMap);
                    }

                    String qMr = etQMr.getText().toString().trim();
                    String aMr = etAMr.getText().toString().trim();
                    if (!qMr.isEmpty() && !aMr.isEmpty()) {
                        Map<String, String> mrMap = new HashMap<>();
                        mrMap.put("question", qMr);
                        mrMap.put("answer", aMr);
                        trans.put("mr", mrMap);
                    }

                    req.put("translations", trans);
                    saveAdminFaq(req);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean isEnglishOnly(String text) {
        if (text == null) return true;
        for (char c : text.toCharArray()) {
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.DEVANAGARI) {
                return false;
            }
        }
        return true;
    }

    public void loadArticles() {
        supportRepository.getAdminHelpArticles(new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                // Articles loaded
            }

            @Override
            public void onError(String errorCode, String message) {
                Toast.makeText(AdminHelpContentActivity.this, "Failed to load articles: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void loadCategories() {
        supportRepository.getAdminCategories(new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                // Categories loaded
            }

            @Override
            public void onError(String errorCode, String message) {
                Toast.makeText(AdminHelpContentActivity.this, "Failed to load categories: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void showEditArticleDialog(Map<String, Object> article) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_edit_article, null);
        EditText etKey = dialogView.findViewById(R.id.etArticleProblemKey);
        EditText etCat = dialogView.findViewById(R.id.etArticleCategoryKey);
        EditText etOrder = dialogView.findViewById(R.id.etArticleDisplayOrder);

        if (article != null) {
            if (article.containsKey("problem_key")) etKey.setText(String.valueOf(article.get("problem_key")));
            if (article.containsKey("category_key")) etCat.setText(String.valueOf(article.get("category_key")));
            if (article.containsKey("display_order")) etOrder.setText(String.valueOf(article.get("display_order")));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(article == null ? "Add Help Article" : "Edit Help Article")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    Map<String, Object> req = new HashMap<>();
                    req.put("problem_key", etKey.getText().toString().trim());
                    req.put("category_key", etCat.getText().toString().trim());
                    updateAdminHelpArticle(req);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void showAddCategoryDialog(Map<String, Object> category) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_category, null);
        EditText etKey = dialogView.findViewById(R.id.etCategoryKey);
        EditText etIcon = dialogView.findViewById(R.id.etCategoryIcon);
        EditText etOrder = dialogView.findViewById(R.id.etCategoryDisplayOrder);

        if (category != null) {
            if (category.containsKey("category_key")) etKey.setText(String.valueOf(category.get("category_key")));
            if (category.containsKey("icon_name")) etIcon.setText(String.valueOf(category.get("icon_name")));
            if (category.containsKey("display_order")) etOrder.setText(String.valueOf(category.get("display_order")));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(category == null ? "Add Category" : "Edit Category")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    Map<String, Object> req = new HashMap<>();
                    req.put("category_key", etKey.getText().toString().trim());
                    req.put("icon_name", etIcon.getText().toString().trim());
                    saveAdminCategory(req);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void updateAdminHelpArticle(Map<String, Object> req) {
        supportRepository.updateAdminHelpArticle(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String msg) {
                Toast.makeText(AdminHelpContentActivity.this, "Help article updated", Toast.LENGTH_SHORT).show();
                loadArticles();
            }

            @Override
            public void onError(String errorCode, String msg) {
                Toast.makeText(AdminHelpContentActivity.this, "Update failed: " + msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void saveAdminCategory(Map<String, Object> req) {
        supportRepository.saveAdminCategory(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String msg) {
                Toast.makeText(AdminHelpContentActivity.this, "Category saved", Toast.LENGTH_SHORT).show();
                loadCategories();
            }

            @Override
            public void onError(String errorCode, String msg) {
                Toast.makeText(AdminHelpContentActivity.this, "Save failed: " + msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void saveAdminFaq(Map<String, Object> req) {
        supportRepository.saveAdminFaq(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String msg) {
                Toast.makeText(AdminHelpContentActivity.this, "Student FAQ saved successfully", Toast.LENGTH_SHORT).show();
                loadFaqs();
            }

            @Override
            public void onError(String errorCode, String msg) {
                Toast.makeText(AdminHelpContentActivity.this, "Save failed: " + msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    class FaqAdapter extends RecyclerView.Adapter<FaqAdapter.ViewHolder> {
        private final List<Map<String, Object>> items = new ArrayList<>();
        private boolean isReadOnly = false;

        public void setReadOnly(boolean readOnly) {
            this.isReadOnly = readOnly;
        }

        public void setFaqs(List<Map<String, Object>> newFaqs) {
            this.items.clear();
            if (newFaqs != null) {
                this.items.addAll(newFaqs);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAdminHelpFaqBinding b = ItemAdminHelpFaqBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(b);
        }

        @Override
        @SuppressWarnings("unchecked")
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);
            int faqId = item.containsKey("id") && item.get("id") instanceof Number
                    ? ((Number) item.get("id")).intValue() : (position + 1);
            String cat = item.containsKey("category_key") ? String.valueOf(item.get("category_key")) : "GENERAL";
            boolean isPublished = Boolean.TRUE.equals(item.get("is_published")) || Integer.valueOf(1).equals(item.get("is_published"));

            holder.binding.tvAdminFaqCategory.setText(cat.toUpperCase());

            String q = "FAQ #" + faqId;
            String a = "";
            List<String> langList = new ArrayList<>();
            if (item.containsKey("translations") && item.get("translations") instanceof Map) {
                Map<String, Object> trans = (Map<String, Object>) item.get("translations");
                if (trans.containsKey("en") && trans.get("en") instanceof Map) {
                    Map<String, Object> en = (Map<String, Object>) trans.get("en");
                    q = String.valueOf(en.get("question"));
                    a = String.valueOf(en.get("answer"));
                }
                for (String l : new String[]{"en", "hi", "mr"}) {
                    if (trans.containsKey(l)) {
                        langList.add(l.toUpperCase());
                    }
                }
            }
            if (langList.isEmpty()) {
                langList.add("EN");
            }

            holder.binding.tvAdminFaqQuestion.setText(q);
            holder.binding.tvAdminFaqAnswer.setText(a);

            if (isReadOnly) {
                // Admin internal guidance FAQ: Read-only
                holder.binding.switchFaqPublished.setVisibility(View.GONE);
                holder.binding.btnDeleteFaq.setVisibility(View.GONE);
                holder.binding.tvAdminFaqTranslations.setText("Admin Reference FAQ #" + faqId);
                holder.binding.getRoot().setOnClickListener(null);
                holder.binding.getRoot().setClickable(false);
            } else {
                // Student FAQ: Editable, toggleable, deletable
                holder.binding.switchFaqPublished.setVisibility(View.VISIBLE);
                holder.binding.btnDeleteFaq.setVisibility(View.VISIBLE);
                holder.binding.tvAdminFaqTranslations.setText("FAQ ID: " + faqId + " • Available in " + TextUtils.join(", ", langList));

                holder.binding.switchFaqPublished.setOnCheckedChangeListener(null);
                holder.binding.switchFaqPublished.setChecked(isPublished);
                holder.binding.switchFaqPublished.setOnCheckedChangeListener((btn, isChecked) -> {
                    Map<String, Object> req = new HashMap<>(item);
                    req.put("faq_id", faqId);
                    req.put("is_published", isChecked);
                    supportRepository.saveAdminFaq(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String msg) {
                            item.put("is_published", isChecked);
                            Toast.makeText(AdminHelpContentActivity.this, "Publication status updated", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String errorCode, String msg) {
                            holder.binding.switchFaqPublished.setChecked(!isChecked);
                            Toast.makeText(AdminHelpContentActivity.this, "Update failed: " + msg, Toast.LENGTH_SHORT).show();
                        }
                    });
                });

                holder.binding.btnDeleteFaq.setOnClickListener(v -> {
                    new MaterialAlertDialogBuilder(AdminHelpContentActivity.this)
                            .setTitle("Delete Student FAQ")
                            .setMessage("Are you sure you want to delete this FAQ entry?")
                            .setPositiveButton("Delete", (dialog, which) -> {
                                supportRepository.deleteAdminFaq(faqId, new SupportRepository.ApiCallback<Map<String, Object>>() {
                                    @Override
                                    public void onSuccess(Map<String, Object> data, String msg) {
                                        Toast.makeText(AdminHelpContentActivity.this, "FAQ deleted", Toast.LENGTH_SHORT).show();
                                        loadFaqs();
                                    }

                                    @Override
                                    public void onError(String errorCode, String msg) {
                                        Toast.makeText(AdminHelpContentActivity.this, "Delete failed: " + msg, Toast.LENGTH_SHORT).show();
                                    }
                                });
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                });

                holder.binding.getRoot().setOnClickListener(v -> showAddFaqDialog(item));
                holder.binding.getRoot().setClickable(true);
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAdminHelpFaqBinding binding;
            ViewHolder(ItemAdminHelpFaqBinding b) {
                super(b.getRoot());
                this.binding = b;
            }
        }
    }
}
