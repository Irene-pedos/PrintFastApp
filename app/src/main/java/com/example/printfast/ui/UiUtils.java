package com.example.printfast.ui;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;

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

    public static void setupToolbar(AppCompatActivity activity, MaterialToolbar toolbar, String title, boolean showBack) {
        if (title != null) {
            toolbar.setTitle(title);
        }
        if (showBack) {
            toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
            toolbar.setNavigationOnClickListener(v -> activity.finish());
        }
    }

    public static String formatPrintMode(String mode) {
        if ("colour".equalsIgnoreCase(mode)) {
            return "Colour";
        }
        return "Black & White";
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
