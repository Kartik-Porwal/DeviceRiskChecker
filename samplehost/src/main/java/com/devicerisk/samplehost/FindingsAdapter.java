package com.devicerisk.samplehost;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.devicerisk.riskchecker.Finding;
import com.devicerisk.samplehost.databinding.ItemFindingBinding;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FindingsAdapter extends RecyclerView.Adapter<FindingsAdapter.FindingViewHolder> {

    private List<Finding> items = new ArrayList<>();

    public void submitList(List<Finding> newItems) {
        items = newItems == null ? new ArrayList<>() : new ArrayList<>(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FindingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFindingBinding binding = ItemFindingBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new FindingViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull FindingViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class FindingViewHolder extends RecyclerView.ViewHolder {

        private final ItemFindingBinding binding;

        FindingViewHolder(ItemFindingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Finding finding) {
            Context ctx = binding.getRoot().getContext();
            int bgRes;
            int strokeRes;
            int textRes;

            String severity = finding.severity.toUpperCase(Locale.ROOT);
            if ("HIGH".equals(severity)) {
                bgRes = R.color.severity_high_bg;
                strokeRes = R.color.severity_high_stroke;
                textRes = R.color.severity_high_text;
            } else if ("MEDIUM".equals(severity)) {
                bgRes = R.color.severity_medium_bg;
                strokeRes = R.color.severity_medium_stroke;
                textRes = R.color.severity_medium_text;
            } else {
                bgRes = R.color.severity_low_bg;
                strokeRes = R.color.severity_low_stroke;
                textRes = R.color.severity_low_text;
            }

            int bgColor = ContextCompat.getColor(ctx, bgRes);
            int strokeColor = ContextCompat.getColor(ctx, strokeRes);
            int textColor = ContextCompat.getColor(ctx, textRes);

            binding.cardFinding.setCardBackgroundColor(bgColor);
            binding.cardFinding.setStrokeColor(strokeColor);

            binding.tvSeverity.setText(finding.severity);
            binding.tvSeverity.setTextColor(textColor);
            binding.tvSeverity.setBackgroundTintList(ColorStateList.valueOf(strokeColor));

            binding.tvFindingId.setText(finding.id);
            binding.tvTitle.setText(finding.title);
            binding.tvDetails.setText(finding.details);
        }
    }
}

