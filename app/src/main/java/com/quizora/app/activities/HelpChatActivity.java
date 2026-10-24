package com.quizora.app.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;
import com.quizora.app.R;
import com.quizora.app.adapters.HelpChatAdapter;
import com.quizora.app.databinding.ActivityHelpChatBinding;
import com.quizora.app.models.ChatMessageModel;
import com.quizora.app.repository.SupportRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HelpChatActivity extends AppCompatActivity implements HelpChatAdapter.OnChatActionListener {

    private ActivityHelpChatBinding binding;
    private SupportRepository supportRepository;
    private HelpChatAdapter chatAdapter;
    private String currentLanguage = "en";
    private String currentSessionId = null;
    private String lastFailedQuery = null;
    private Map<String, String> lastPrefillContext = null;
    private static final String PREF_NAME = "quizora_help_chat";
    private static final String PREF_SESSION = "session_id";
    private static final String PREF_LANG = "language";
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHelpChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        currentLanguage = prefs.getString(PREF_LANG, "en");
        currentSessionId = prefs.getString(PREF_SESSION, null);

        binding.toolbarChat.setNavigationOnClickListener(v -> finish());
        binding.btnChatMenu.setOnClickListener(this::showChatMenu);

        setupRecyclerView();

        binding.btnSendChat.setOnClickListener(v -> sendUserMessage());

        // Initial welcome bot message
        loadWelcomeMessage();
    }

    private void setupRecyclerView() {
        chatAdapter = new HelpChatAdapter(this);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.rvChatMessages.setLayoutManager(lm);
        binding.rvChatMessages.setAdapter(chatAdapter);
    }

    private void showChatMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "Change Language");
        popup.getMenu().add(0, 2, 1, "My Complaints");
        popup.getMenu().add(0, 3, 2, "New Chat");

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) {
                showLanguageDialog();
                return true;
            } else if (id == 2) {
                startActivity(new Intent(HelpChatActivity.this, StudentComplaintsActivity.class));
                return true;
            } else if (id == 3) {
                startNewChat();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void showLanguageDialog() {
        String[] languages = {"English", "हिन्दी (Hindi)", "मराठी (Marathi)"};
        String[] codes = {"en", "hi", "mr"};

        int checked = 0;
        if ("hi".equalsIgnoreCase(currentLanguage)) checked = 1;
        else if ("mr".equalsIgnoreCase(currentLanguage)) checked = 2;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Select Assistant Language")
                .setSingleChoiceItems(languages, checked, (dialog, which) -> {
                    currentLanguage = codes[which];
                    getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                            .edit()
                            .putString(PREF_LANG, currentLanguage)
                            .apply();
                    dialog.dismiss();
                    Toast.makeText(this, "Language switched to " + languages[which], Toast.LENGTH_SHORT).show();
                    // Send language update welcome
                    loadWelcomeMessage();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startNewChat() {
        currentSessionId = null;
        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                .edit()
                .remove(PREF_SESSION)
                .apply();
        chatAdapter.clearMessages();
        loadWelcomeMessage();
    }

    private void loadWelcomeMessage() {
        binding.layoutChatTyping.setVisibility(View.VISIBLE);
        Map<String, Object> req = new HashMap<>();
        req.put("action", "WELCOME");
        req.put("language", currentLanguage);
        if (currentSessionId != null) {
            req.put("session_id", currentSessionId);
        }

        supportRepository.sendChatMessage(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
                if (data != null) {
                    handleBotResponse(data);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
                ChatMessageModel botMsg = new ChatMessageModel(
                        ChatMessageModel.Sender.BOT,
                        ChatMessageModel.Type.TEXT,
                        "Welcome to Quizora Help! What problem are you facing today?"
                );
                chatAdapter.addMessage(botMsg);
                binding.rvChatMessages.scrollToPosition(chatAdapter.getItemCount() - 1);
            }
        });
    }

    private void sendUserMessage() {
        String query = binding.etChatMessage.getText() != null ? binding.etChatMessage.getText().toString().trim() : "";
        if (query.isEmpty()) return;

        lastFailedQuery = query;
        binding.etChatMessage.setText("");

        // 1. Add user message bubble
        ChatMessageModel userMsg = new ChatMessageModel(ChatMessageModel.Sender.USER, ChatMessageModel.Type.TEXT, query);
        chatAdapter.addMessage(userMsg);
        binding.rvChatMessages.scrollToPosition(chatAdapter.getItemCount() - 1);

        // 2. Dispatch to deterministic chatbot engine
        binding.layoutChatTyping.setVisibility(View.VISIBLE);
        Map<String, Object> req = new HashMap<>();
        req.put("action", "QUERY");
        req.put("query", query);
        req.put("language", currentLanguage);
        if (currentSessionId != null) {
            req.put("session_id", currentSessionId);
        }

        supportRepository.sendChatMessage(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                lastFailedQuery = null;
                binding.layoutChatTyping.setVisibility(View.GONE);
                if (data != null) {
                    handleBotResponse(data);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
                // Safe retry recovery: restore failed text into input for effortless resend
                if (lastFailedQuery != null) {
                    binding.etChatMessage.setText(lastFailedQuery);
                }
                String errText = "Network interruption: " + (message != null ? message : "Unable to reach server") + ". Tap send to retry.";
                ChatMessageModel err = new ChatMessageModel(ChatMessageModel.Sender.BOT, ChatMessageModel.Type.TEXT, errText);
                chatAdapter.addMessage(err);
                binding.rvChatMessages.scrollToPosition(chatAdapter.getItemCount() - 1);
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void handleBotResponse(Map<String, Object> data) {
        if (data.containsKey("session_id") && data.get("session_id") != null) {
            currentSessionId = String.valueOf(data.get("session_id"));
            getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(PREF_SESSION, currentSessionId)
                    .putString(PREF_LANG, currentLanguage)
                    .apply();
        }

        if (data.containsKey("prefill_context") && data.get("prefill_context") instanceof Map) {
            Map<?, ?> ctx = (Map<?, ?>) data.get("prefill_context");
            lastPrefillContext = new HashMap<>();
            if (ctx.containsKey("title") && ctx.get("title") != null) {
                lastPrefillContext.put("title", String.valueOf(ctx.get("title")));
            }
            if (ctx.containsKey("description") && ctx.get("description") != null) {
                lastPrefillContext.put("description", String.valueOf(ctx.get("description")));
            }
            if (ctx.containsKey("category") && ctx.get("category") != null) {
                lastPrefillContext.put("category", String.valueOf(ctx.get("category")));
            }
        }

        String typeStr = data.containsKey("type") ? String.valueOf(data.get("type")) : "TEXT";
        String msgText = data.containsKey("message") ? String.valueOf(data.get("message")) : "";

        if ("TROUBLESHOOT_STEPS".equalsIgnoreCase(typeStr)) {
            Map<String, Object> probData = (Map<String, Object>) data.get("data");
            if (probData != null) {
                ChatMessageModel stepsMsg = new ChatMessageModel(
                        ChatMessageModel.Sender.BOT,
                        ChatMessageModel.Type.TROUBLESHOOT_STEPS,
                        ""
                );
                stepsMsg.setTitle(String.valueOf(probData.get("title")));
                stepsMsg.setSummary(String.valueOf(probData.get("summary")));
                stepsMsg.setProblemKey(String.valueOf(probData.get("problem_key")));
                stepsMsg.setCategoryKey(String.valueOf(probData.get("category_key")));
                stepsMsg.setSolvePrompt(String.valueOf(probData.get("solve_prompt")));

                if (probData.containsKey("steps")) {
                    List<?> rawSteps = (List<?>) probData.get("steps");
                    List<String> steps = new ArrayList<>();
                    for (Object o : rawSteps) steps.add(String.valueOf(o));
                    stepsMsg.setSteps(steps);
                }

                if (probData.containsKey("screenshot_url") && probData.get("screenshot_url") != null) {
                    stepsMsg.setScreenshotUrl(String.valueOf(probData.get("screenshot_url")));
                }
                if (probData.containsKey("screenshot_path") && probData.get("screenshot_path") != null) {
                    stepsMsg.setScreenshotPath(String.valueOf(probData.get("screenshot_path")));
                }
                if (probData.containsKey("screenshot_caption") && probData.get("screenshot_caption") != null) {
                    stepsMsg.setScreenshotCaption(String.valueOf(probData.get("screenshot_caption")));
                }
                if (probData.containsKey("screenshot_alt") && probData.get("screenshot_alt") != null) {
                    stepsMsg.setScreenshotAlt(String.valueOf(probData.get("screenshot_alt")));
                }

                chatAdapter.addMessage(stepsMsg);
            }
        } else if ("PROBLEM_LIST".equalsIgnoreCase(typeStr)) {
            ChatMessageModel probListMsg = new ChatMessageModel(
                    ChatMessageModel.Sender.BOT,
                    ChatMessageModel.Type.PROBLEM_LIST,
                    msgText
            );
            if (data.containsKey("problems")) {
                List<Map<String, String>> probs = (List<Map<String, String>>) data.get("problems");
                probListMsg.setProblems(probs);
            }
            chatAdapter.addMessage(probListMsg);
        } else if ("AMBIGUOUS_CHOICE".equalsIgnoreCase(typeStr)) {
            ChatMessageModel ambigMsg = new ChatMessageModel(
                    ChatMessageModel.Sender.BOT,
                    ChatMessageModel.Type.AMBIGUOUS_CHOICE,
                    msgText
            );
            if (data.containsKey("candidates")) {
                List<Map<String, String>> candidates = (List<Map<String, String>>) data.get("candidates");
                ambigMsg.setCandidates(candidates);
            }
            chatAdapter.addMessage(ambigMsg);
        } else if ("WELCOME".equalsIgnoreCase(typeStr) || "NO_MATCH".equalsIgnoreCase(typeStr) || "CLARIFY".equalsIgnoreCase(typeStr)) {
            ChatMessageModel catMsg = new ChatMessageModel(
                    ChatMessageModel.Sender.BOT,
                    ChatMessageModel.Type.CATEGORIES,
                    msgText
            );
            if (data.containsKey("categories")) {
                List<Map<String, String>> cats = (List<Map<String, String>>) data.get("categories");
                catMsg.setCategories(cats);
            }
            if (data.containsKey("options") && data.get("options") instanceof List) {
                catMsg.setOptions((List<Map<String, String>>) data.get("options"));
            }
            chatAdapter.addMessage(catMsg);
        } else {
            // General text / resolved / escalation / FAQ_ANSWER
            ChatMessageModel textMsg = new ChatMessageModel(
                    ChatMessageModel.Sender.BOT,
                    ChatMessageModel.Type.TEXT,
                    msgText
            );
            if (data.containsKey("options") && data.get("options") instanceof List) {
                textMsg.setOptions((List<Map<String, String>>) data.get("options"));
            }
            chatAdapter.addMessage(textMsg);
        }

        binding.rvChatMessages.scrollToPosition(chatAdapter.getItemCount() - 1);
    }

    @Override
    public void onCategorySelected(String categoryKey, String categoryName) {
        // Echo user selection
        chatAdapter.addMessage(new ChatMessageModel(ChatMessageModel.Sender.USER, ChatMessageModel.Type.TEXT, categoryName));
        binding.rvChatMessages.scrollToPosition(chatAdapter.getItemCount() - 1);

        binding.layoutChatTyping.setVisibility(View.VISIBLE);
        Map<String, Object> req = new HashMap<>();
        req.put("action", "SELECT_CATEGORY");
        req.put("category_key", categoryKey);
        req.put("language", currentLanguage);
        if (currentSessionId != null) {
            req.put("session_id", currentSessionId);
        }

        supportRepository.sendChatMessage(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
                if (data != null) handleBotResponse(data);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void onProblemSelected(String problemKey, String problemTitle) {
        chatAdapter.addMessage(new ChatMessageModel(ChatMessageModel.Sender.USER, ChatMessageModel.Type.TEXT, problemTitle));
        binding.rvChatMessages.scrollToPosition(chatAdapter.getItemCount() - 1);

        binding.layoutChatTyping.setVisibility(View.VISIBLE);
        Map<String, Object> req = new HashMap<>();
        req.put("action", "SELECT_PROBLEM");
        req.put("problem_key", problemKey);
        req.put("language", currentLanguage);
        if (currentSessionId != null) {
            req.put("session_id", currentSessionId);
        }

        supportRepository.sendChatMessage(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
                if (data != null) handleBotResponse(data);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void onSolveAction(String action, String problemKey) {
        if ("RAISE_COMPLAINT".equalsIgnoreCase(action)) {
            Intent intent = new Intent(this, RaiseComplaintActivity.class);
            if (problemKey != null) {
                intent.putExtra("article_key", problemKey);
            }
            if (lastPrefillContext != null) {
                if (lastPrefillContext.containsKey("title")) {
                    intent.putExtra("prefill_title", lastPrefillContext.get("title"));
                }
                if (lastPrefillContext.containsKey("description")) {
                    intent.putExtra("prefill_description", lastPrefillContext.get("description"));
                }
                if (lastPrefillContext.containsKey("category")) {
                    intent.putExtra("prefill_category", lastPrefillContext.get("category"));
                }
            }
            startActivity(intent);
            return;
        }

        binding.layoutChatTyping.setVisibility(View.VISIBLE);
        Map<String, Object> req = new HashMap<>();
        req.put("action", action);
        if (problemKey != null) req.put("problem_key", problemKey);
        req.put("language", currentLanguage);
        if (currentSessionId != null) {
            req.put("session_id", currentSessionId);
        }

        supportRepository.sendChatMessage(req, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
                if (data != null) handleBotResponse(data);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.layoutChatTyping.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void onCandidateSelected(String problemKey, String problemTitle) {
        onProblemSelected(problemKey, problemTitle);
    }

    @Override
    public void onScreenshotClicked(String imageUrl, String caption) {
        showFullscreenScreenshot(imageUrl, caption);
    }

    private void showFullscreenScreenshot(String imageUrl, String caption) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) return;

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_fullscreen_screenshot, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvFullscreenTitle);
        TextView tvCaption = dialogView.findViewById(R.id.tvFullscreenCaption);
        ImageView ivImage = dialogView.findViewById(R.id.ivFullscreenImage);
        ImageButton btnClose = dialogView.findViewById(R.id.btnCloseFullscreen);

        if (caption != null && !caption.trim().isEmpty()) {
            tvTitle.setText(caption);
            tvCaption.setText(caption);
        }

        com.quizora.app.utils.ImageLoaderHelper.loadImage(this, imageUrl, ivImage, R.drawable.ic_help);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                .setView(dialogView)
                .create();

        btnClose.setOnClickListener(v -> dialog.dismiss());
        ivImage.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
