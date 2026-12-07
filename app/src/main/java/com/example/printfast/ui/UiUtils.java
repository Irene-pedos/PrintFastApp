package com.example.printfast.ui;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public final class UiUtils {
    private UiUtils() {
    }

    public static void setupEdgeToEdge(AppCompatActivity activity, View rootView) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public static void setupFloatingHeader(AppCompatActivity activity, int backButtonId, int titleViewId, String title) {
        View backBtn = activity.findViewById(backButtonId);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> activity.finish());
        }
        TextView tvTitle = activity.findViewById(titleViewId);
        if (tvTitle != null && title != null) {
            tvTitle.setText(title);
        }
    }

    public static boolean isWideScreen(Context context) {
        return context.getResources().getConfiguration().screenWidthDp >= 600;
    }

    public static String formatPrintMode(String mode) {
        if ("colour".equalsIgnoreCase(mode)) {
            return "Colour";
        }
        return "B&W";
    }

    public static String formatStatusLabel(String status) {
        if (status == null) {
            return "Pending";
        }
        switch (status.toLowerCase()) {
            case "in_progress":
                return "In Progress";
            case "ready":
                return "Ready";
            case "cancelled":
                return "Cancelled";
            case "pending":
            default:
                return "Pending";
        }
    }
}
