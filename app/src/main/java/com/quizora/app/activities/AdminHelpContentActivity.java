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
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.tabs.TabLayout;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminHelpContentBinding;
import com.quizora.app.databinding.ItemAdminHelpArticleBinding;
import com.quizora.app.databinding.ItemAdminHelpCategoryBinding;
import com.quizora.app.databinding.ItemAdminHelpFaqBinding;
import com.quizora.app.repository.SupportRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminHelpContentActivity extends AppCompatActivity {

    private ActivityAdminHelpContentBinding binding;
    private SupportRepository supportRepository;
    private final List<Map<String, Object>> articles = new ArrayList<>();
    private final List<Map<String, Object>> faqs = new ArrayList<>();
    private final List<Map<String, Object>> categories = new ArrayList<>();
    private int currentTab = 0; // 0 = Articles, 1 = FAQs, 2 = Categories

    private ArticleAdapter articleAdapter;
    private FaqAdapter faqAdapter;
    private CategoryAdapter categoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminHelpContentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarAdminHelp.setNavigationOnClickListener(v -> finish());

        articleAdapter = new ArticleAdapter();
        faqAdapter = new FaqAdapter();
        categoryAdapter = new CategoryAdapter();

        binding.rvAdminHelpItems.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAdminHelpItems.setAdapter(articleAdapter);

        binding.tabLayoutAdminHelp.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                if (currentTab == 0) {
                    binding.rvAdminHelpItems.setAdapter(articleAdapter);
                    binding.fabAddFaq.setText("Add Article");
                    binding.fabAddFaq.setVisibility(View.VISIBLE);
                    loadArticles();
                } else if (currentTab == 1) {
                    binding.rvAdminHelpItems.setAdapter(faqAdapter);
                    binding.fabAddFaq.setText("Add FAQ");
                    binding.fabAddFaq.setVisibility(View.VISIBLE);
                    loadFaqs();
                } else {
                    binding.rvAdminHelpItems.setAdapter(categoryAdapter);
                    binding.fabAddFaq.setText("Add Category");
                    binding.fabAddFaq.setVisibility(View.VISIBLE);
                    loadCategories();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        binding.fabAddFaq.setOnClickListener(v -> {
            if (currentTab == 0) {
                showEditArticleDialog(null);
            } else if (currentTab == 1) {
                showAddFaqDialog();
            } else {
                showAddCategoryDialog(null);
            }
        });

        loadArticles();
    }

    @SuppressWarnings("unchecked")
    private void loadArticles() {
        binding.pbAdminHelpLoading.setVisibility(View.VISIBLE);
        binding.tvAdminHelpEmpty.setVisibility(View.GONE);

        supportRepository.getAdminHelpArticles(new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                articles.clear();
                if (data != null && data.containsKey("articles")) {
                    List<?> rawList = (List<?>) data.get("articles");
                    for (Object item : rawList) {
                        if (item instanceof Map) {
                            articles.add((Map<String, Object>) item);
                        }
                    }
                }
                articleAdapter.notifyDataSetChanged();
                binding.tvAdminHelpEmpty.setVisibility(articles.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                Toast.makeText(AdminHelpContentActivity.this, "Failed to load articles: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void loadFaqs() {
        binding.pbAdminHelpLoading.setVisibility(View.VISIBLE);
        binding.tvAdminHelpEmpty.setVisibility(View.GONE);

        supportRepository.getAdminFaqs(new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                faqs.clear();
                if (data != null && data.containsKey("faqs")) {
                    List<?> rawList = (List<?>) data.get("faqs");
                    for (Object item : rawList) {
                        if (item instanceof Map) {
                            faqs.add((Map<String, Object>) item);
                        }
                    }
                }
                faqAdapter.notifyDataSetChanged();
                binding.tvAdminHelpEmpty.setVisibility(faqs.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                Toast.makeText(AdminHelpContentActivity.this, "Failed to load FAQs: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void loadCategories() {
        binding.pbAdminHelpLoading.setVisibility(View.VISIBLE);
        binding.tvAdminHelpEmpty.setVisibility(View.GONE);

        supportRepository.getAdminCategories(new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                categories.clear();
                if (data != null && data.containsKey("categories")) {
                    List<?> rawList = (List<?>) data.get("categories");
                    for (Object item : rawList) {
                        if (item instanceof Map) {
                            categories.add((Map<String, Object>) item);
                        }
                    }
                }
                categoryAdapter.notifyDataSetChanged();
                binding.tvAdminHelpEmpty.setVisibility(categories.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminHelpLoading.setVisibility(View.GONE);
                Toast.makeText(AdminHelpContentActivity.this, "Failed to load categories: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void showEditArticleDialog(Map<String, Object> existing) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_edit_article, null);

        EditText etProblemKey = dialogView.findViewById(R.id.etArticleProblemKey);
        EditText etCategoryKey = dialogView.findViewById(R.id.etArticleCategoryKey);
        EditText etDisplayOrder = dialogView.findViewById(R.id.etArticleDisplayOrder);
        EditText etScreenshot = dialogView.findViewById(R.id.etArticleScreenshotPath);
        SwitchMaterial switchPub = dialogView.findViewById(R.id.switchEditArticlePublished);

        EditText etTitleEn = dialogView.findViewById(R.id.etArticleTitleEn);
        EditText etSummaryEn = dialogView.findViewById(R.id.etArticleSummaryEn);
        EditText etStepsEn = dialogView.findViewById(R.id.etArticleStepsEn);
        EditText etAliasesEn = dialogView.findViewById(R.id.etArticleAliasesEn);

        EditText etTitleHi = dialogView.findViewById(R.id.etArticleTitleHi);
        EditText etSummaryHi = dialogView.findViewById(R.id.etArticleSummaryHi);
        EditText etStepsHi = dialogView.findViewById(R.id.etArticleStepsHi);

        EditText etTitleMr = dialogView.findViewById(R.id.etArticleTitleMr);
        EditText etSummaryMr = dialogView.findViewById(R.id.etArticleSummaryMr);
        EditText etStepsMr = dialogView.findViewById(R.id.etArticleStepsMr);

        if (existing != null) {
            etProblemKey.setText(String.valueOf(existing.get("problem_key")));
            etProblemKey.setEnabled(false); // Master key immutable
            etCategoryKey.setText(String.valueOf(existing.get("category_key")));
            if (existing.get("display_order") != null) {
                etDisplayOrder.setText(String.valueOf(existing.get("display_order")));
            }
            if (existing.get("screenshot_path") != null) {
                etScreenshot.setText(String.valueOf(existing.get("screenshot_path")));
            }
            switchPub.setChecked(Boolean.TRUE.equals(existing.get("is_published")));

            if (existing.get("translations") instanceof Map) {
                Map<String, Object> trans = (Map<String, Object>) existing.get("translations");
                if (trans.get("en") instanceof Map) {
                    Map<String, Object> en = (Map<String, Object>) trans.get("en");
                    etTitleEn.setText(String.valueOf(en.get("title")));
                    etSummaryEn.setText(String.valueOf(en.get("summary")));
                    if (en.get("steps") instanceof List) {
                        etStepsEn.setText(TextUtils.join("\n", (List<?>) en.get("steps")));
                    }
                    if (en.get("aliases") instanceof List) {
                        etAliasesEn.setText(TextUtils.join(", ", (List<?>) en.get("aliases")));
                    }
                }
                if (trans.get("hi") instanceof Map) {
                    Map<String, Object> hi = (Map<String, Object>) trans.get("hi");
                    etTitleHi.setText(String.valueOf(hi.get("title")));
                    etSummaryHi.setText(String.valueOf(hi.get("summary")));
                    if (hi.get("steps") instanceof List) {
                        etStepsHi.setText(TextUtils.join("\n", (List<?>) hi.get("steps")));
                    }
                }
                if (trans.get("mr") instanceof Map) {
                    Map<String, Object> mr = (Map<String, Object>) trans.get("mr");
                    etTitleMr.setText(String.valueOf(mr.get("title")));
                    etSummaryMr.setText(String.valueOf(mr.get("summary")));
                    if (mr.get("steps") instanceof List) {
                        etStepsMr.setText(TextUtils.join("\n", (List<?>) mr.get("steps")));
                    }
                }
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Create Troubleshooting Guide" : "Edit Troubleshooting Guide")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String pKey = etProblemKey.getText().toString().trim();
                    String cKey = etCategoryKey.getText().toString().trim();
                    String tEn = etTitleEn.getText().toString().trim();

                    if (pKey.isEmpty() || cKey.isEmpty() || tEn.isEmpty()) {
                        Toast.makeText(this, "Problem Key, Category, and English Title are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int ord = 10;
                    try {
                        ord = Integer.parseInt(etDisplayOrder.getText().toString().trim());
                    } catch (Exception ignored) {}

                    Map<String, Object> req = new HashMap<>();
                    req.put("problem_key", pKey);
                    req.put("category_key", cKey);
                    req.put("display_order", ord);
                    req.put("is_published", switchPub.isChecked());
                    req.put("screenshot_path", etScreenshot.getText().toString().trim());

                    // Translations
                    Map<String, Object> trans = new HashMap<>();

                    // EN
                    Map<String, Object> enMap = new HashMap<>();
                    enMap.put("title", tEn);
                    enMap.put("summary", etSummaryEn.getText().toString().trim());
                    List<String> enSteps = new ArrayList<>();
                    for (String s : etStepsEn.getText().toString().split("\n")) {
                        if (!s.trim().isEmpty()) enSteps.add(s.trim());
                    }
                    enMap.put("steps", enSteps);

                    List<String> enAliases = new ArrayList<>();
                    for (String a : etAliasesEn.getText().toString().split(",")) {
                        if (!a.trim().isEmpty()) enAliases.add(a.trim());
                    }
                    enMap.put("aliases", enAliases);
                    trans.put("en", enMap);

                    // HI
                    String tHi = etTitleHi.getText().toString().trim();
                    if (!tHi.isEmpty()) {
                        Map<String, Object> hiMap = new HashMap<>();
                        hiMap.put("title", tHi);
                        hiMap.put("summary", etSummaryHi.getText().toString().trim());
                        List<String> hiSteps = new ArrayList<>();
                        for (String s : etStepsHi.getText().toString().split("\n")) {
                            if (!s.trim().isEmpty()) hiSteps.add(s.trim());
                        }
                        hiMap.put("steps", hiSteps);
                        hiMap.put("aliases", new ArrayList<>());
                        trans.put("hi", hiMap);
                    }

                    // MR
                    String tMr = etTitleMr.getText().toString().trim();
                    if (!tMr.isEmpty()) {
                        Map<String, Object> mrMap = new HashMap<>();
                        mrMap.put("title", tMr);
                        mrMap.put("summary", etSummaryMr.getText().toString().trim());
                        List<String> mrSteps = new ArrayList<>();
                        for (String s : etStepsMr.getText().toString().split("\n")) {
                            if (!s.trim().isEmpty()) mrSteps.add(s.trim());
                        }
                        mrMap.put("steps", mrSteps);
                        mrMap.put("aliases", new ArrayList<>());
                        trans.put("mr", mrMap);
                    }

                    req.put("translations", trans);

                    supportRepository.updateAdminHelpArticle(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String msg) {
                            Toast.makeText(AdminHelpContentActivity.this, "Article saved successfully", Toast.LENGTH_SHORT).show();
                            loadArticles();
                        }

                        @Override
                        public void onError(String errorCode, String msg) {
                            Toast.makeText(AdminHelpContentActivity.this, "Save failed: " + msg, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddCategoryDialog(Map<String, Object> existing) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_category, null);
        EditText etKey = dialogView.findViewById(R.id.etCategoryKey);
        EditText etIcon = dialogView.findViewById(R.id.etCategoryIcon);
        EditText etOrder = dialogView.findViewById(R.id.etCategoryDisplayOrder);
        SwitchMaterial switchActive = dialogView.findViewById(R.id.switchCategoryActive);

        if (existing != null) {
            etKey.setText(String.valueOf(existing.get("category_key")));
            if (existing.get("icon_name") != null) etIcon.setText(String.valueOf(existing.get("icon_name")));
            if (existing.get("display_order") != null) etOrder.setText(String.valueOf(existing.get("display_order")));
            switchActive.setChecked(Boolean.TRUE.equals(existing.get("is_active")) || Integer.valueOf(1).equals(existing.get("is_active")));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Create Help Category" : "Edit Help Category")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String catKey = etKey.getText().toString().trim();
                    if (catKey.isEmpty()) {
                        Toast.makeText(this, "Category Key is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int ord = 10;
                    try {
                        ord = Integer.parseInt(etOrder.getText().toString().trim());
                    } catch (Exception ignored) {}

                    Map<String, Object> req = new HashMap<>();
                    req.put("category_key", catKey);
                    req.put("icon_name", etIcon.getText().toString().trim());
                    req.put("display_order", ord);
                    req.put("is_active", switchActive.isChecked());

                    supportRepository.saveAdminCategory(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String msg) {
                            Toast.makeText(AdminHelpContentActivity.this, "Category saved successfully", Toast.LENGTH_SHORT).show();
                            loadCategories();
                        }

                        @Override
                        public void onError(String errorCode, String msg) {
                            Toast.makeText(AdminHelpContentActivity.this, "Save failed: " + msg, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddFaqDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_add_faq, null);
        EditText etCat = dialogView.findViewById(R.id.etFaqCategoryKey);
        EditText etQEn = dialogView.findViewById(R.id.etFaqQuestionEn);
        EditText etAEn = dialogView.findViewById(R.id.etFaqAnswerEn);
        EditText etQHi = dialogView.findViewById(R.id.etFaqQuestionHi);
        EditText etAHi = dialogView.findViewById(R.id.etFaqAnswerHi);
        EditText etQMr = dialogView.findViewById(R.id.etFaqQuestionMr);
        EditText etAMr = dialogView.findViewById(R.id.etFaqAnswerMr);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Create FAQ Item")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String qEn = etQEn.getText().toString().trim();
                    String aEn = etAEn.getText().toString().trim();
                    if (qEn.isEmpty() || aEn.isEmpty()) {
                        Toast.makeText(this, "English Question and Answer are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> req = new HashMap<>();
                    req.put("category_key", etCat.getText().toString().trim());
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

                    supportRepository.saveAdminFaq(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String msg) {
                            Toast.makeText(AdminHelpContentActivity.this, "FAQ saved successfully", Toast.LENGTH_SHORT).show();
                            loadFaqs();
                        }

                        @Override
                        public void onError(String errorCode, String msg) {
                            Toast.makeText(AdminHelpContentActivity.this, "Save failed: " + msg, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    class ArticleAdapter extends RecyclerView.Adapter<ArticleAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAdminHelpArticleBinding b = ItemAdminHelpArticleBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(b);
        }

        @Override
        @SuppressWarnings("unchecked")
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = articles.get(position);
            String problemKey = String.valueOf(item.get("problem_key"));
            String category = String.valueOf(item.get("category_key"));
            boolean isPublished = Boolean.TRUE.equals(item.get("is_published")) || Integer.valueOf(1).equals(item.get("is_published"));

            holder.binding.tvAdminArticleCategory.setText(category.toUpperCase());

            String title = problemKey;
            String summary = "";
            if (item.containsKey("translations") && item.get("translations") instanceof Map) {
                Map<String, Object> trans = (Map<String, Object>) item.get("translations");
                if (trans.containsKey("en") && trans.get("en") instanceof Map) {
                    Map<String, Object> en = (Map<String, Object>) trans.get("en");
                    title = String.valueOf(en.get("title"));
                    summary = String.valueOf(en.get("summary"));
                }
            }

            holder.binding.tvAdminArticleTitle.setText(title);
            holder.binding.tvAdminArticleSummary.setText(summary);

            String shotPath = item.get("screenshot_path") != null ? String.valueOf(item.get("screenshot_path")) : "";
            holder.binding.tvAdminArticleTranslations.setText("Key: " + problemKey + " • Langs: EN, HI, MR" + (!shotPath.isEmpty() ? " • Screenshot: Configured" : " • Screenshot: None"));

            holder.binding.switchArticlePublished.setOnCheckedChangeListener(null);
            holder.binding.switchArticlePublished.setChecked(isPublished);
            holder.binding.switchArticlePublished.setOnCheckedChangeListener((btn, isChecked) -> {
                Map<String, Object> req = new HashMap<>(item);
                req.put("is_published", isChecked);
                supportRepository.updateAdminHelpArticle(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
                    @Override
                    public void onSuccess(Map<String, Object> data, String msg) {
                        item.put("is_published", isChecked);
                        Toast.makeText(AdminHelpContentActivity.this, "Publication status updated", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String errorCode, String msg) {
                        holder.binding.switchArticlePublished.setChecked(!isChecked);
                        Toast.makeText(AdminHelpContentActivity.this, "Update failed: " + msg, Toast.LENGTH_SHORT).show();
                    }
                });
            });

            // Tap card to open full multi-language and screenshot editor
            holder.itemView.setOnClickListener(v -> showEditArticleDialog(item));
        }

        @Override
        public int getItemCount() {
            return articles.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAdminHelpArticleBinding binding;
            ViewHolder(ItemAdminHelpArticleBinding b) { super(b.getRoot()); this.binding = b; }
        }
    }

    class FaqAdapter extends RecyclerView.Adapter<FaqAdapter.ViewHolder> {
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
            Map<String, Object> item = faqs.get(position);
            int faqId = ((Number) item.get("id")).intValue();
            String cat = String.valueOf(item.get("category_key"));
            boolean isPublished = Boolean.TRUE.equals(item.get("is_published")) || Integer.valueOf(1).equals(item.get("is_published"));

            holder.binding.tvAdminFaqCategory.setText(cat.toUpperCase());

            String q = "FAQ #" + faqId;
            String a = "";
            if (item.containsKey("translations") && item.get("translations") instanceof Map) {
                Map<String, Object> trans = (Map<String, Object>) item.get("translations");
                if (trans.containsKey("en") && trans.get("en") instanceof Map) {
                    Map<String, Object> en = (Map<String, Object>) trans.get("en");
                    q = String.valueOf(en.get("question"));
                    a = String.valueOf(en.get("answer"));
                }
            }

            holder.binding.tvAdminFaqQuestion.setText(q);
            holder.binding.tvAdminFaqAnswer.setText(a);
            holder.binding.tvAdminFaqTranslations.setText("FAQ ID: " + faqId + " • Available in EN, HI, MR");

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
                        Toast.makeText(AdminHelpContentActivity.this, "FAQ status updated", Toast.LENGTH_SHORT).show();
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
                        .setTitle("Delete FAQ")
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
        }

        @Override
        public int getItemCount() {
            return faqs.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAdminHelpFaqBinding binding;
            ViewHolder(ItemAdminHelpFaqBinding b) { super(b.getRoot()); this.binding = b; }
        }
    }

    class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAdminHelpCategoryBinding b = ItemAdminHelpCategoryBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(b);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = categories.get(position);
            String catKey = String.valueOf(item.get("category_key"));
            String icon = item.get("icon_name") != null ? String.valueOf(item.get("icon_name")) : "ic_help";
            int order = item.get("display_order") != null ? ((Number) item.get("display_order")).intValue() : 0;
            boolean isActive = Boolean.TRUE.equals(item.get("is_active")) || Integer.valueOf(1).equals(item.get("is_active"));

            holder.binding.tvAdminCategoryKey.setText(catKey.toUpperCase());
            holder.binding.tvAdminCategoryMeta.setText("Display Order: " + order + " • Icon: " + icon);

            holder.binding.switchCategoryActive.setOnCheckedChangeListener(null);
            holder.binding.switchCategoryActive.setChecked(isActive);
            holder.binding.switchCategoryActive.setOnCheckedChangeListener((btn, isChecked) -> {
                Map<String, Object> req = new HashMap<>(item);
                req.put("is_active", isChecked);
                supportRepository.saveAdminCategory(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
                    @Override
                    public void onSuccess(Map<String, Object> data, String msg) {
                        item.put("is_active", isChecked);
                        Toast.makeText(AdminHelpContentActivity.this, "Category status updated", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String errorCode, String msg) {
                        holder.binding.switchCategoryActive.setChecked(!isChecked);
                        Toast.makeText(AdminHelpContentActivity.this, "Update failed: " + msg, Toast.LENGTH_SHORT).show();
                    }
                });
            });

            holder.itemView.setOnClickListener(v -> showAddCategoryDialog(item));
        }

        @Override
        public int getItemCount() {
            return categories.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAdminHelpCategoryBinding binding;
            ViewHolder(ItemAdminHelpCategoryBinding b) { super(b.getRoot()); this.binding = b; }
        }
    }
}
