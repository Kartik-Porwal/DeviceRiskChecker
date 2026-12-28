package com.devicerisk.samplehost;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.devicerisk.riskchecker.AppInfo;
import com.devicerisk.riskchecker.Finding;
import com.devicerisk.riskchecker.PermissionResult;
import com.devicerisk.riskchecker.RiskChecker;
import com.devicerisk.riskchecker.RiskReport;
import com.devicerisk.samplehost.databinding.ActivityMainBinding;
import com.devicerisk.samplehost.databinding.ItemAppInfoBinding;
import com.devicerisk.samplehost.databinding.ItemFindingBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private RiskChecker riskChecker;

    private RiskReport latestReport;

    private final ExecutorService searchExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "SampleHost-Search");
        thread.setDaemon(true);
        return thread;
    });
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applySystemBarInsets();

        riskChecker = new RiskChecker(this);
        setupQuickChips();
        setupListeners();

        RiskChecker.observeAutoScan(autoReport -> {
            if (!isFinishing() && !isDestroyed() && latestReport == null) {
                renderReport(autoReport, true);
            }
        });
    }

    private void applySystemBarInsets() {
        final int toolbarTopPadding = binding.toolbar.getPaddingTop();
        final int scrollBottomPadding = binding.nestedScrollView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.toolbar.setPadding(
                    binding.toolbar.getPaddingLeft(),
                    toolbarTopPadding + bars.top,
                    binding.toolbar.getPaddingRight(),
                    binding.toolbar.getPaddingBottom()
            );
            binding.nestedScrollView.setPadding(
                    binding.nestedScrollView.getPaddingLeft(),
                    binding.nestedScrollView.getPaddingTop(),
                    binding.nestedScrollView.getPaddingRight(),
                    scrollBottomPadding + bars.bottom
            );
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void renderFindings(List<Finding> findings) {
        binding.llFindings.removeAllViews();
        for (Finding finding : findings) {
            ItemFindingBinding itemBinding = ItemFindingBinding.inflate(
                    getLayoutInflater(),
                    binding.llFindings,
                    false
            );
            new FindingsAdapter.FindingViewHolder(itemBinding).bind(finding);
            binding.llFindings.addView(itemBinding.getRoot());
        }
    }

    private void renderApps(List<AppInfo> apps) {
        binding.llApps.removeAllViews();
        for (AppInfo app : apps) {
            ItemAppInfoBinding itemBinding = ItemAppInfoBinding.inflate(
                    getLayoutInflater(),
                    binding.llApps,
                    false
            );
            new AppsAdapter.AppViewHolder(itemBinding, clickedApp -> {
                boolean opened = riskChecker.openAppSettings(clickedApp.packageName);
                if (!opened) {
                    Snackbar.make(
                            binding.getRoot(),
                            getString(R.string.open_settings_failed, clickedApp.packageName),
                            Snackbar.LENGTH_SHORT
                    ).show();
                }
            }).bind(app);
            binding.llApps.addView(itemBinding.getRoot());
        }
    }

    private void setupQuickChips() {
        List<String> quickNames = Arrays.asList(
                "Camera",
                "Microphone",
                "Location",
                "Contacts",
                "SMS",
                "Phone",
                "Draw over other apps"
        );
        for (String name : quickNames) {
            Chip chip = new Chip(this);
            chip.setText(name);
            chip.setClickable(true);
            chip.setOnClickListener(v -> appendQuickPermission(name));
            binding.chipGroupQuickNames.addView(chip);
        }
    }

    private void appendQuickPermission(String name) {
        Editable editable = binding.etPermissions.getText();
        String current = editable == null ? "" : editable.toString().trim();

        for (String part : current.split(",")) {
            if (part.trim().equalsIgnoreCase(name)) {
                return;
            }
        }

        String updated = current.isEmpty() ? name : current + ", " + name;
        binding.etPermissions.setText(updated);
        binding.etPermissions.setSelection(updated.length());
    }

    private void setupListeners() {
        binding.btnScan.setOnClickListener(v -> runDeviceScan());

        binding.btnViewJson.setOnClickListener(v -> {
            if (latestReport != null) {
                showJsonDialog(latestReport);
            }
        });

        binding.btnSearch.setOnClickListener(v -> runPermissionSearch());

        binding.etPermissions.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runPermissionSearch();
                return true;
            }
            return false;
        });
    }

    private void runDeviceScan() {
        binding.btnScan.setEnabled(false);
        binding.btnScan.setText(R.string.scanning);
        binding.scanLoadingBar.setVisibility(View.VISIBLE);

        riskChecker.scan(report -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            binding.btnScan.setEnabled(true);
            binding.btnScan.setText(R.string.scan_device);
            binding.scanLoadingBar.setVisibility(View.GONE);
            renderReport(report, false);
        });
    }

    private void renderReport(RiskReport report, boolean isAutoScan) {
        latestReport = report;
        binding.btnViewJson.setEnabled(true);

        binding.tvScore.setText(String.valueOf(report.score));
        binding.scoreProgress.setProgressCompat(report.score, true);

        String badgeText;
        int badgeBgRes;
        int badgeTextRes;
        int indicatorRes;

        if (report.score >= 80) {
            badgeText = "Low risk";
            badgeBgRes = R.color.status_safe_bg;
            badgeTextRes = R.color.status_safe_text;
            indicatorRes = R.color.status_safe_text;
        } else if (report.score >= 50) {
            badgeText = "Moderate risk";
            badgeBgRes = R.color.severity_medium_bg;
            badgeTextRes = R.color.severity_medium_text;
            indicatorRes = R.color.severity_medium_text;
        } else {
            badgeText = "High risk";
            badgeBgRes = R.color.severity_high_bg;
            badgeTextRes = R.color.severity_high_text;
            indicatorRes = R.color.severity_high_text;
        }

        int badgeBg = ContextCompat.getColor(this, badgeBgRes);
        int badgeTextColor = ContextCompat.getColor(this, badgeTextRes);
        int indicatorColor = ContextCompat.getColor(this, indicatorRes);

        binding.tvRiskBadge.setText(badgeText);
        binding.tvRiskBadge.setTextColor(badgeTextColor);
        binding.tvRiskBadge.setBackgroundTintList(ColorStateList.valueOf(badgeBg));
        binding.scoreProgress.setIndicatorColor(indicatorColor);

        String formattedTime = DateFormat.getDateTimeInstance(
                DateFormat.SHORT,
                DateFormat.MEDIUM
        ).format(new Date(report.scannedAt));
        String prefix = isAutoScan ? "Auto-scanned at " : "Last scanned at ";
        binding.tvScannedAt.setText(prefix + formattedTime);

        binding.tvFindingsCount.setText(String.valueOf(report.findings.size()));
        if (report.findings.isEmpty()) {
            binding.llFindings.setVisibility(View.GONE);
            binding.llFindings.removeAllViews();
            binding.tvFindingsEmpty.setVisibility(View.VISIBLE);
            binding.tvFindingsEmpty.setText(R.string.findings_empty_clean);
        } else {
            binding.tvFindingsEmpty.setVisibility(View.GONE);
            binding.llFindings.setVisibility(View.VISIBLE);
            renderFindings(report.findings);
        }
    }

    private void runPermissionSearch() {
        hideKeyboard();
        Editable editable = binding.etPermissions.getText();
        String rawInput = editable == null ? "" : editable.toString();

        List<String> labels = new ArrayList<>();
        for (String part : rawInput.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                labels.add(trimmed);
            }
        }

        if (labels.isEmpty()) {
            binding.cardFeedback.setVisibility(View.VISIBLE);
            binding.tvFeedback.setText(R.string.empty_search_message);
            binding.tvAppsResultHeader.setVisibility(View.GONE);
            binding.tvAppsEmpty.setVisibility(View.GONE);
            binding.llApps.setVisibility(View.GONE);
            binding.llApps.removeAllViews();
            return;
        }

        binding.btnSearch.setEnabled(false);
        binding.btnSearch.setText(R.string.searching);
        binding.searchLoadingBar.setVisibility(View.VISIBLE);
        binding.cardFeedback.setVisibility(View.GONE);
        binding.tvAppsEmpty.setVisibility(View.GONE);

        searchExecutor.execute(() -> {
            PermissionResult result = riskChecker.getAppsByPermissions(labels);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                binding.btnSearch.setEnabled(true);
                binding.btnSearch.setText(R.string.search);
                binding.searchLoadingBar.setVisibility(View.GONE);

                if (!result.unknownLabels.isEmpty()) {
                    binding.cardFeedback.setVisibility(View.VISIBLE);
                    binding.tvFeedback.setText(getString(
                            R.string.not_recognised,
                            TextUtils.join(", ", result.unknownLabels)
                    ));
                } else {
                    binding.cardFeedback.setVisibility(View.GONE);
                }

                if (result.apps.isEmpty()) {
                    binding.tvAppsResultHeader.setVisibility(View.GONE);
                    binding.llApps.setVisibility(View.GONE);
                    binding.llApps.removeAllViews();
                    binding.tvAppsEmpty.setVisibility(View.VISIBLE);
                } else {
                    binding.tvAppsEmpty.setVisibility(View.GONE);
                    binding.tvAppsResultHeader.setVisibility(View.VISIBLE);
                    int count = result.apps.size();
                    String suffix = count == 1 ? "" : "s";
                    binding.tvAppsResultHeader.setText(String.format(
                            Locale.ROOT,
                            "%d matching app%s — tap an app for App info",
                            count,
                            suffix
                    ));
                    binding.llApps.setVisibility(View.VISIBLE);
                    renderApps(result.apps);
                }
            });
        });
    }

    private void showJsonDialog(RiskReport report) {
        String rawJson = report.toJson();
        String prettyJson;
        try {
            prettyJson = new JSONObject(rawJson).toString(2);
        } catch (JSONException e) {
            prettyJson = rawJson;
        }

        TextView textView = new TextView(this);
        textView.setText(prettyJson);
        textView.setTextSize(12f);
        textView.setTypeface(Typeface.MONOSPACE);
        textView.setTextIsSelectable(true);
        textView.setPadding(48, 32, 48, 16);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textView);

        new MaterialAlertDialogBuilder(this)
                .setTitle("RiskReport.toJson()")
                .setView(scrollView)
                .setPositiveButton(R.string.copy_json, (dialog, which) -> {
                    ClipboardManager clipboard =
                            (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("RiskReport JSON", rawJson));
                        Snackbar.make(binding.getRoot(), R.string.json_copied, Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void hideKeyboard() {
        InputMethodManager imm =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        View focus = getCurrentFocus();
        if (imm != null && focus != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        RiskChecker.observeAutoScan(null);
        searchExecutor.shutdownNow();
    }
}

