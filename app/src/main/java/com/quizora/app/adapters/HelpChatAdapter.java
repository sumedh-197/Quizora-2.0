package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.quizora.app.R;
import com.quizora.app.databinding.ItemChatBotTextBinding;
import com.quizora.app.databinding.ItemChatCandidatesBinding;
import com.quizora.app.databinding.ItemChatCategoriesBinding;
import com.quizora.app.databinding.ItemChatProblemsBinding;
import com.quizora.app.databinding.ItemChatStepsBinding;
import com.quizora.app.databinding.ItemChatUserTextBinding;
import com.quizora.app.models.ChatMessageModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HelpChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnChatActionListener {
        void onCategorySelected(String categoryKey, String categoryName);
        void onProblemSelected(String problemKey, String problemTitle);
        void onSolveAction(String action, String problemKey);
        void onCandidateSelected(String problemKey, String problemTitle);
        void onScreenshotClicked(String imageUrl, String caption);
    }

    private static final int VIEW_TYPE_USER = 1;
    private static final int VIEW_TYPE_BOT = 2;
    private static final int VIEW_TYPE_CATEGORIES = 3;
    private static final int VIEW_TYPE_PROBLEMS = 4;
    private static final int VIEW_TYPE_STEPS = 5;
    private static final int VIEW_TYPE_CANDIDATES = 6;

    private final List<ChatMessageModel> messages = new ArrayList<>();
    private final OnChatActionListener listener;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

    public HelpChatAdapter(OnChatActionListener listener) {
        this.listener = listener;
    }

    public void addMessage(ChatMessageModel msg) {
        this.messages.add(msg);
        notifyItemInserted(this.messages.size() - 1);
    }

    public void clearMessages() {
        this.messages.clear();
        notifyDataSetChanged();
    }

    public List<ChatMessageModel> getMessages() {
        return messages;
    }

    @Override
    public int getItemViewType(int position) {
        ChatMessageModel msg = messages.get(position);
        if (msg.getSender() == ChatMessageModel.Sender.USER) {
            return VIEW_TYPE_USER;
        }
        switch (msg.getType()) {
            case CATEGORIES:
            case WELCOME:
                return msg.getCategories() != null && !msg.getCategories().isEmpty() ? VIEW_TYPE_CATEGORIES : VIEW_TYPE_BOT;
            case PROBLEM_LIST:
                return VIEW_TYPE_PROBLEMS;
            case TROUBLESHOOT_STEPS:
                return VIEW_TYPE_STEPS;
            case AMBIGUOUS_CHOICE:
                return VIEW_TYPE_CANDIDATES;
            case TEXT:
            case RESOLVED:
            case ESCALATION:
            case NO_MATCH:
            default:
                return VIEW_TYPE_BOT;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case VIEW_TYPE_USER:
                return new UserViewHolder(ItemChatUserTextBinding.inflate(inflater, parent, false));
            case VIEW_TYPE_CATEGORIES:
                return new CategoriesViewHolder(ItemChatCategoriesBinding.inflate(inflater, parent, false));
            case VIEW_TYPE_PROBLEMS:
                return new ProblemsViewHolder(ItemChatProblemsBinding.inflate(inflater, parent, false));
            case VIEW_TYPE_STEPS:
                return new StepsViewHolder(ItemChatStepsBinding.inflate(inflater, parent, false));
            case VIEW_TYPE_CANDIDATES:
                return new CandidatesViewHolder(ItemChatCandidatesBinding.inflate(inflater, parent, false));
            case VIEW_TYPE_BOT:
            default:
                return new BotViewHolder(ItemChatBotTextBinding.inflate(inflater, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessageModel msg = messages.get(position);
        String formattedTime = timeFormat.format(new Date(msg.getTimestamp()));

        if (holder instanceof UserViewHolder) {
            UserViewHolder vh = (UserViewHolder) holder;
            vh.binding.tvUserMessage.setText(msg.getContent());
            vh.binding.tvUserTimestamp.setText(formattedTime);
        } else if (holder instanceof BotViewHolder) {
            BotViewHolder vh = (BotViewHolder) holder;
            vh.binding.tvBotMessage.setText(msg.getContent());
            vh.binding.tvBotTimestamp.setText(formattedTime);
            bindBotActions(vh, msg);
        } else if (holder instanceof CategoriesViewHolder) {
            bindCategories((CategoriesViewHolder) holder, msg);
        } else if (holder instanceof ProblemsViewHolder) {
            bindProblems((ProblemsViewHolder) holder, msg);
        } else if (holder instanceof StepsViewHolder) {
            bindSteps((StepsViewHolder) holder, msg);
        } else if (holder instanceof CandidatesViewHolder) {
            bindCandidates((CandidatesViewHolder) holder, msg);
        }
    }

    private void bindBotActions(BotViewHolder holder, ChatMessageModel msg) {
        Context context = holder.itemView.getContext();
        holder.binding.containerBotActions.removeAllViews();
        List<Map<String, String>> options = msg.getOptions();
        if (options == null || options.isEmpty()) {
            holder.binding.containerBotActions.setVisibility(View.GONE);
            return;
        }

        holder.binding.containerBotActions.setVisibility(View.VISIBLE);
        for (Map<String, String> opt : options) {
            final String action = opt.get("action");
            final String label = opt.get("label");

            MaterialButton btn = new MaterialButton(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dpToPx(context, 6));
            btn.setLayoutParams(lp);
            btn.setText(label);
            btn.setTextSize(13f);
            btn.setCornerRadius(dpToPx(context, 10));

            if ("RAISE_COMPLAINT".equalsIgnoreCase(action)) {
                btn.setBackgroundColor(ContextCompat.getColor(context, R.color.brand_primary));
                btn.setTextColor(Color.WHITE);
                btn.setIconResource(R.drawable.ic_chat);
                btn.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
            } else if ("SOLVED".equalsIgnoreCase(action)) {
                btn.setBackgroundColor(Color.parseColor("#10B981"));
                btn.setTextColor(Color.WHITE);
                btn.setIconResource(R.drawable.ic_check);
            } else if ("UNSOLVED".equalsIgnoreCase(action)) {
                btn.setStrokeColorResource(R.color.status_danger);
                btn.setStrokeWidth(dpToPx(context, 1));
                btn.setBackgroundColor(Color.TRANSPARENT);
                btn.setTextColor(ContextCompat.getColor(context, R.color.status_danger));
            } else {
                btn.setStrokeColorResource(R.color.brand_primary);
                btn.setStrokeWidth(dpToPx(context, 1));
                btn.setBackgroundColor(Color.TRANSPARENT);
                btn.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
            }

            btn.setOnClickListener(v -> {
                if (listener != null) listener.onSolveAction(action, msg.getProblemKey());
            });

            holder.binding.containerBotActions.addView(btn);
        }
    }

    private void bindCategories(CategoriesViewHolder holder, ChatMessageModel msg) {
        Context context = holder.itemView.getContext();
        holder.binding.containerCategories.removeAllViews();

        List<Map<String, String>> categories = msg.getCategories();
        if (categories == null) return;

        for (Map<String, String> cat : categories) {
            final String key = cat.get("key");
            final String name = cat.get("name");

            MaterialCardView card = new MaterialCardView(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dpToPx(context, 8));
            card.setLayoutParams(lp);
            card.setRadius(dpToPx(context, 12));
            card.setCardElevation(dpToPx(context, 0.5f));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.border_light));
            card.setStrokeWidth(dpToPx(context, 1));
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.bg_card));

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dpToPx(context, 12), dpToPx(context, 10), dpToPx(context, 12), dpToPx(context, 10));

            TextView title = new TextView(context);
            title.setText(name);
            title.setTextColor(ContextCompat.getColor(context, R.color.brand_header_title));
            title.setTextSize(13f);
            title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView arrow = new TextView(context);
            arrow.setText("→");
            arrow.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
            arrow.setTextSize(14f);

            row.addView(title);
            row.addView(arrow);
            card.addView(row);

            card.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCategorySelected(key, name);
                }
            });

            holder.binding.containerCategories.addView(card);
        }
    }

    private void bindProblems(ProblemsViewHolder holder, ChatMessageModel msg) {
        Context context = holder.itemView.getContext();
        holder.binding.containerProblems.removeAllViews();

        List<Map<String, String>> problems = msg.getProblems();
        if (problems == null) return;

        for (Map<String, String> prob : problems) {
            final String pKey = prob.get("problem_key");
            final String pTitle = prob.get("title");
            final String pSummary = prob.get("summary");

            MaterialCardView card = new MaterialCardView(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dpToPx(context, 8));
            card.setLayoutParams(lp);
            card.setRadius(dpToPx(context, 12));
            card.setCardElevation(dpToPx(context, 0.5f));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.border_light));
            card.setStrokeWidth(dpToPx(context, 1));
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.bg_card));

            LinearLayout col = new LinearLayout(context);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dpToPx(context, 14), dpToPx(context, 10), dpToPx(context, 14), dpToPx(context, 10));

            TextView title = new TextView(context);
            title.setText(pTitle);
            title.setTextColor(ContextCompat.getColor(context, R.color.brand_header_title));
            title.setTextSize(13);
            title.setTypeface(null, android.graphics.Typeface.BOLD);

            if (pSummary != null && !pSummary.isEmpty()) {
                TextView summary = new TextView(context);
                summary.setText(pSummary);
                summary.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                summary.setTextSize(12);
                summary.setPadding(0, dpToPx(context, 2), 0, 0);
                col.addView(title);
                col.addView(summary);
            } else {
                col.addView(title);
            }

            card.addView(col);
            card.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onProblemSelected(pKey, pTitle);
                }
            });

            holder.binding.containerProblems.addView(card);
        }
    }

    private void bindSteps(StepsViewHolder holder, ChatMessageModel msg) {
        Context context = holder.itemView.getContext();
        holder.binding.tvStepProblemTitle.setText(msg.getTitle() != null ? msg.getTitle() : "Troubleshooting Steps");
        holder.binding.tvStepProblemSummary.setText(msg.getSummary() != null ? msg.getSummary() : "");
        holder.binding.tvSolvePrompt.setText(msg.getSolvePrompt() != null ? msg.getSolvePrompt() : "Did this solve your problem?");

        holder.binding.containerNumberedSteps.removeAllViews();
        List<String> steps = msg.getSteps();
        if (steps != null) {
            for (int i = 0; i < steps.size(); i++) {
                LinearLayout stepRow = new LinearLayout(context);
                stepRow.setOrientation(LinearLayout.HORIZONTAL);
                stepRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                stepRow.setPadding(0, dpToPx(context, 4), 0, dpToPx(context, 4));

                TextView numBadge = new TextView(context);
                numBadge.setText(String.valueOf(i + 1));
                numBadge.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
                numBadge.setTextSize(12f);
                numBadge.setTypeface(null, android.graphics.Typeface.BOLD);
                numBadge.setBackgroundResource(R.drawable.bg_avatar_circle);
                numBadge.getBackground().setTint(Color.parseColor("#EFF6FF"));
                numBadge.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams numLp = new LinearLayout.LayoutParams(dpToPx(context, 22), dpToPx(context, 22));
                numLp.setMargins(0, dpToPx(context, 2), dpToPx(context, 8), 0);
                numBadge.setLayoutParams(numLp);

                TextView stepText = new TextView(context);
                stepText.setText(steps.get(i));
                stepText.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
                stepText.setTextSize(13f);
                stepText.setLineSpacing(dpToPx(context, 2), 1f);
                stepText.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                stepRow.addView(numBadge);
                stepRow.addView(stepText);
                holder.binding.containerNumberedSteps.addView(stepRow);
            }
        }

        // Bind screenshot preview if available
        final String shotUrl = msg.getScreenshotUrl();
        final String shotCaption = msg.getScreenshotCaption();
        final String shotAlt = msg.getScreenshotAlt();

        if (shotUrl != null && !shotUrl.trim().isEmpty()) {
            holder.binding.cardStepScreenshot.setVisibility(View.VISIBLE);
            holder.binding.tvStepScreenshotCaption.setText(shotCaption != null && !shotCaption.trim().isEmpty() ? shotCaption : "Troubleshooting Reference Screenshot");
            holder.binding.ivStepScreenshot.setContentDescription(shotAlt != null && !shotAlt.trim().isEmpty() ? shotAlt : "Reference screenshot for troubleshooting steps");

            com.quizora.app.utils.ImageLoaderHelper.loadImage(context, shotUrl, holder.binding.ivStepScreenshot, R.drawable.ic_help);

            View.OnClickListener fullScreenClick = v -> {
                if (listener != null) listener.onScreenshotClicked(shotUrl, shotCaption);
            };
            holder.binding.btnFullscreenScreenshot.setOnClickListener(fullScreenClick);
            holder.binding.ivStepScreenshot.setOnClickListener(fullScreenClick);
        } else {
            holder.binding.cardStepScreenshot.setVisibility(View.GONE);
        }

        final String pKey = msg.getProblemKey();

        holder.binding.btnStepSolved.setOnClickListener(v -> {
            if (listener != null) listener.onSolveAction("SOLVED", pKey);
        });

        holder.binding.btnStepUnsolved.setOnClickListener(v -> {
            if (listener != null) listener.onSolveAction("UNSOLVED", pKey);
        });

        holder.binding.btnStepRaiseComplaint.setOnClickListener(v -> {
            if (listener != null) listener.onSolveAction("RAISE_COMPLAINT", pKey);
        });
    }

    private void bindCandidates(CandidatesViewHolder holder, ChatMessageModel msg) {
        Context context = holder.itemView.getContext();
        holder.binding.containerCandidates.removeAllViews();

        List<Map<String, String>> candidates = msg.getCandidates();
        if (candidates == null) return;

        for (Map<String, String> cand : candidates) {
            final String cKey = cand.get("key");
            final String cTitle = cand.get("title");

            MaterialButton btn = new MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dpToPx(context, 6));
            btn.setLayoutParams(lp);
            btn.setText(cTitle);
            btn.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
            btn.setTextSize(12f);
            btn.setCornerRadius(dpToPx(context, 10));

            btn.setOnClickListener(v -> {
                if (listener != null) listener.onCandidateSelected(cKey, cTitle);
            });

            holder.binding.containerCandidates.addView(btn);
        }

        holder.binding.btnCandidateComplaint.setOnClickListener(v -> {
            if (listener != null) listener.onSolveAction("RAISE_COMPLAINT", null);
        });
    }

    private static int dpToPx(Context context, float dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        final ItemChatUserTextBinding binding;
        UserViewHolder(ItemChatUserTextBinding b) { super(b.getRoot()); this.binding = b; }
    }

    static class BotViewHolder extends RecyclerView.ViewHolder {
        final ItemChatBotTextBinding binding;
        BotViewHolder(ItemChatBotTextBinding b) { super(b.getRoot()); this.binding = b; }
    }

    static class CategoriesViewHolder extends RecyclerView.ViewHolder {
        final ItemChatCategoriesBinding binding;
        CategoriesViewHolder(ItemChatCategoriesBinding b) { super(b.getRoot()); this.binding = b; }
    }

    static class ProblemsViewHolder extends RecyclerView.ViewHolder {
        final ItemChatProblemsBinding binding;
        ProblemsViewHolder(ItemChatProblemsBinding b) { super(b.getRoot()); this.binding = b; }
    }

    static class StepsViewHolder extends RecyclerView.ViewHolder {
        final ItemChatStepsBinding binding;
        StepsViewHolder(ItemChatStepsBinding b) { super(b.getRoot()); this.binding = b; }
    }

    static class CandidatesViewHolder extends RecyclerView.ViewHolder {
        final ItemChatCandidatesBinding binding;
        CandidatesViewHolder(ItemChatCandidatesBinding b) { super(b.getRoot()); this.binding = b; }
    }
}
