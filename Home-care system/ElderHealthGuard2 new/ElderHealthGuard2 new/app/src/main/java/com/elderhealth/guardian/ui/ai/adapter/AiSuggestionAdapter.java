package com.elderhealth.guardian.ui.ai.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.elderhealth.guardian.data.model.AiSuggestion;
import com.elderhealth.guardian.databinding.ItemAiSuggestionBinding;

import java.util.List;

public class AiSuggestionAdapter extends RecyclerView.Adapter<AiSuggestionAdapter.ViewHolder> {

    private final List<AiSuggestion> suggestions;

    public AiSuggestionAdapter(List<AiSuggestion> suggestions) {
        this.suggestions = suggestions;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAiSuggestionBinding binding = ItemAiSuggestionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(suggestions.get(position));
    }

    @Override
    public int getItemCount() {
        return suggestions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAiSuggestionBinding binding;

        ViewHolder(ItemAiSuggestionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(AiSuggestion suggestion) {
            // 设置类型标签
            binding.tvType.setText(suggestion.getType().getName());
            binding.tvType.setBackgroundColor(Color.parseColor(suggestion.getType().getColor()));

            // 设置优先级
            binding.tvPriority.setText(suggestion.getPriority().getName() + "优先级");
            binding.tvPriority.setTextColor(Color.parseColor(suggestion.getPriority().getColor()));

            // 设置标题和内容
            binding.tvTitle.setText(suggestion.getTitle());
            binding.tvContent.setText(suggestion.getContent());

            // 设置图标颜色
            binding.ivIcon.setColorFilter(Color.parseColor(suggestion.getType().getColor()));
        }
    }
}