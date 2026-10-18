package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.databinding.ItemHelpFaqBinding;
import com.quizora.app.models.HelpFaqModel;
import java.util.ArrayList;
import java.util.List;

public class HelpFaqAdapter extends RecyclerView.Adapter<HelpFaqAdapter.FaqViewHolder> {

    private final List<HelpFaqModel> originalList = new ArrayList<>();
    private final List<HelpFaqModel> displayedList = new ArrayList<>();

    public void setFaqs(List<HelpFaqModel> faqs) {
        this.originalList.clear();
        if (faqs != null) {
            this.originalList.addAll(faqs);
        }
        filter("");
    }

    public void filter(String query) {
        this.displayedList.clear();
        String q = query != null ? query.trim().toLowerCase() : "";
        if (q.isEmpty()) {
            this.displayedList.addAll(originalList);
        } else {
            for (HelpFaqModel item : originalList) {
                if (item.getQuestion().toLowerCase().contains(q) || item.getAnswer().toLowerCase().contains(q)) {
                    this.displayedList.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FaqViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHelpFaqBinding binding = ItemHelpFaqBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new FaqViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull FaqViewHolder holder, int position) {
        HelpFaqModel item = displayedList.get(position);
        holder.binding.tvFaqNumber.setText(String.valueOf(position + 1));
        holder.binding.tvFaqQuestion.setText(item.getQuestion());
        holder.binding.tvFaqAnswer.setText(item.getAnswer());

        boolean isExpanded = item.isExpanded();
        holder.binding.tvFaqAnswer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        holder.binding.ivFaqChevron.setImageResource(isExpanded ? R.drawable.ic_expand_less : R.drawable.ic_expand_more);

        holder.binding.layoutFaqRoot.setOnClickListener(v -> {
            item.setExpanded(!item.isExpanded());
            notifyItemChanged(holder.getBindingAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return displayedList.size();
    }

    static class FaqViewHolder extends RecyclerView.ViewHolder {
        final ItemHelpFaqBinding binding;
        FaqViewHolder(ItemHelpFaqBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
