package com.devicerisk.samplehost;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.devicerisk.riskchecker.AppInfo;
import com.devicerisk.samplehost.databinding.ItemAppInfoBinding;
import java.util.ArrayList;
import java.util.List;

public class AppsAdapter extends RecyclerView.Adapter<AppsAdapter.AppViewHolder> {

    public interface OnAppClickListener {
        void onAppClick(AppInfo app);
    }

    private final OnAppClickListener onAppClick;
    private List<AppInfo> items = new ArrayList<>();

    public AppsAdapter(OnAppClickListener onAppClick) {
        this.onAppClick = onAppClick;
    }

    public void submitList(List<AppInfo> newItems) {
        items = newItems == null ? new ArrayList<>() : new ArrayList<>(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAppInfoBinding binding = ItemAppInfoBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new AppViewHolder(binding, onAppClick);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AppViewHolder extends RecyclerView.ViewHolder {

        private final ItemAppInfoBinding binding;
        private final OnAppClickListener onAppClick;

        AppViewHolder(ItemAppInfoBinding binding, OnAppClickListener onAppClick) {
            super(binding.getRoot());
            this.binding = binding;
            this.onAppClick = onAppClick;
        }

        void bind(AppInfo app) {
            Context ctx = binding.getRoot().getContext();

            binding.tvAppName.setText(app.appName);
            binding.tvPackageName.setText(app.packageName);
            binding.tvSystemBadge.setVisibility(app.isSystemApp ? View.VISIBLE : View.GONE);

            if (app.icon != null) {
                binding.ivIcon.setImageDrawable(app.icon);
            } else {
                binding.ivIcon.setImageResource(android.R.drawable.sym_def_app_icon);
            }

            int grantedColor = ContextCompat.getColor(ctx, R.color.status_safe_text);
            int requestedColor = ContextCompat.getColor(ctx, R.color.text_muted);
            int labelTextColor = ContextCompat.getColor(ctx, R.color.text_primary);

            SpannableStringBuilder sb = new SpannableStringBuilder();
            for (int i = 0; i < app.matchedLabels.size(); i++) {
                if (i > 0) {
                    sb.append("  •  ");
                }
                String label = app.matchedLabels.get(i);

                int labelStart = sb.length();
                sb.append(label);
                sb.setSpan(
                        new ForegroundColorSpan(labelTextColor),
                        labelStart,
                        sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                );

                boolean isGranted = app.grantedLabels.contains(label);
                String statusText = isGranted ? " (Granted)" : " (Requested)";
                int statusStart = sb.length();
                sb.append(statusText);
                sb.setSpan(
                        new ForegroundColorSpan(isGranted ? grantedColor : requestedColor),
                        statusStart,
                        sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                );
            }
            binding.tvMatchedLabels.setText(sb);

            binding.getRoot().setOnClickListener(v -> onAppClick.onAppClick(app));
        }
    }
}

