package com.example.printfast.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.printfast.R;

import java.util.List;

public class DashboardActionAdapter extends RecyclerView.Adapter<DashboardActionAdapter.ActionViewHolder> {

    public static final class ActionItem {
        @DrawableRes
        public final int iconRes;
        public final String title;
        public final String subtitle;
        public final Runnable onClick;

        public ActionItem(@DrawableRes int iconRes, String title, String subtitle, Runnable onClick) {
            this.iconRes = iconRes;
            this.title = title;
            this.subtitle = subtitle;
            this.onClick = onClick;
        }
    }

    private final List<ActionItem> items;

    public DashboardActionAdapter(List<ActionItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ActionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dashboard_action, parent, false);
        return new ActionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActionViewHolder holder, int position) {
        ActionItem item = items.get(position);
        holder.ivActionIcon.setImageResource(item.iconRes);
        holder.tvActionTitle.setText(item.title);
        holder.tvActionSubtitle.setText(item.subtitle);
        holder.itemView.setOnClickListener(v -> item.onClick.run());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ActionViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivActionIcon;
        final TextView tvActionTitle;
        final TextView tvActionSubtitle;

        ActionViewHolder(@NonNull View itemView) {
            super(itemView);
            ivActionIcon = itemView.findViewById(R.id.ivActionIcon);
            tvActionTitle = itemView.findViewById(R.id.tvActionTitle);
            tvActionSubtitle = itemView.findViewById(R.id.tvActionSubtitle);
        }
    }
}
