package com.example.printfast.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.printfast.R;
import com.example.printfast.model.PrintRequest;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class JobAdapter extends RecyclerView.Adapter<JobAdapter.JobViewHolder> {

    public interface OnJobActionListener {
        void onEditJob(PrintRequest job);
        void onCancelJob(PrintRequest job);
        void onOpenPdf(PrintRequest job);
        void onAdvanceStatus(PrintRequest job, String nextStatus);
    }

    private final List<PrintRequest> jobs = new ArrayList<>();
    private final String mode;
    private final OnJobActionListener listener;

    public JobAdapter(String mode, OnJobActionListener listener) {
        this.mode = mode;
        this.listener = listener;
    }

    public void setJobs(List<PrintRequest> newJobs) {
        jobs.clear();
        if (newJobs != null) {
            jobs.addAll(newJobs);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public JobViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_print_job, parent, false);
        return new JobViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull JobViewHolder holder, int position) {
        PrintRequest job = jobs.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvJobTitle.setText(job.getDocumentTitle());
        holder.tvRequesterName.setText(job.getRequesterName());
        holder.layoutRequesterRow.setVisibility(
                JobListActivity.MODE_REQUESTER_ACTIVE.equals(mode) ? View.GONE : View.VISIBLE
        );

        holder.tvPagesValue.setText(String.valueOf(job.getPageCount()));
        holder.tvCopiesValue.setText(String.valueOf(job.getCopies()));
        holder.tvModeValue.setText(UiUtils.formatPrintMode(job.getPrintMode()));

        if (job.isCancelled() && job.getDeletedAt() != null) {
            holder.tvJobTimestamps.setText("Submitted: " + job.getCreatedAt() + "\nCancelled: " + job.getDeletedAt());
        } else {
            holder.tvJobTimestamps.setText("Submitted: " + job.getCreatedAt());
        }

        String displayStatus = job.getDisplayStatus();
        holder.tvJobStatus.setText(UiUtils.formatStatusLabel(displayStatus));
        applyStatusStyle(ctx, holder.tvJobStatus, displayStatus);

        holder.btnEditJob.setVisibility(View.GONE);
        holder.btnCancelJob.setVisibility(View.GONE);
        holder.btnOpenPdf.setVisibility(View.GONE);
        holder.btnAdvanceStatus.setVisibility(View.GONE);

        if (JobListActivity.MODE_REQUESTER_ACTIVE.equals(mode)) {
            if ("pending".equalsIgnoreCase(job.getStatus()) && !job.isCancelled()) {
                holder.btnEditJob.setVisibility(View.VISIBLE);
                holder.btnCancelJob.setVisibility(View.VISIBLE);
                holder.btnEditJob.setOnClickListener(v -> listener.onEditJob(job));
                holder.btnCancelJob.setOnClickListener(v -> listener.onCancelJob(job));
            }
        } else if (JobListActivity.MODE_OPERATOR_ACTIVE.equals(mode)) {
            holder.btnOpenPdf.setVisibility(View.VISIBLE);
            holder.btnOpenPdf.setOnClickListener(v -> listener.onOpenPdf(job));

            if ("pending".equalsIgnoreCase(job.getStatus())) {
                holder.btnAdvanceStatus.setVisibility(View.VISIBLE);
                holder.btnAdvanceStatus.setText("Start Printing");
                holder.btnAdvanceStatus.setOnClickListener(v -> listener.onAdvanceStatus(job, "in_progress"));
            } else if ("in_progress".equalsIgnoreCase(job.getStatus())) {
                holder.btnAdvanceStatus.setVisibility(View.VISIBLE);
                holder.btnAdvanceStatus.setText("Mark Ready");
                holder.btnAdvanceStatus.setOnClickListener(v -> listener.onAdvanceStatus(job, "ready"));
            }
        } else if (JobListActivity.MODE_OPERATOR_CANCELLED.equals(mode)) {
            holder.btnOpenPdf.setVisibility(View.VISIBLE);
            holder.btnOpenPdf.setOnClickListener(v -> listener.onOpenPdf(job));
        }

        boolean hasActions = holder.btnEditJob.getVisibility() == View.VISIBLE
                || holder.btnCancelJob.getVisibility() == View.VISIBLE
                || holder.btnOpenPdf.getVisibility() == View.VISIBLE
                || holder.btnAdvanceStatus.getVisibility() == View.VISIBLE;
        holder.layoutJobActions.setVisibility(hasActions ? View.VISIBLE : View.GONE);
    }

    private void applyStatusStyle(Context ctx, TextView tvStatus, String status) {
        int bgColor;
        int fgColor;
        String normalized = status != null ? status.toLowerCase() : "pending";
        switch (normalized) {
            case "in_progress":
                bgColor = ContextCompat.getColor(ctx, R.color.status_progress_bg);
                fgColor = ContextCompat.getColor(ctx, R.color.status_progress_fg);
                break;
            case "ready":
                bgColor = ContextCompat.getColor(ctx, R.color.status_ready_bg);
                fgColor = ContextCompat.getColor(ctx, R.color.status_ready_fg);
                break;
            case "cancelled":
                bgColor = ContextCompat.getColor(ctx, R.color.status_cancelled_bg);
                fgColor = ContextCompat.getColor(ctx, R.color.status_cancelled_fg);
                break;
            case "pending":
            default:
                bgColor = ContextCompat.getColor(ctx, R.color.status_pending_bg);
                fgColor = ContextCompat.getColor(ctx, R.color.status_pending_fg);
                break;
        }
        if (tvStatus.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) tvStatus.getBackground().mutate()).setColor(bgColor);
        } else {
            tvStatus.setBackgroundColor(bgColor);
        }
        tvStatus.setTextColor(fgColor);
    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }

    static class JobViewHolder extends RecyclerView.ViewHolder {
        final TextView tvJobTitle;
        final TextView tvJobStatus;
        final LinearLayout layoutRequesterRow;
        final TextView tvRequesterName;
        final TextView tvPagesValue;
        final TextView tvCopiesValue;
        final TextView tvModeValue;
        final TextView tvJobTimestamps;
        final LinearLayout layoutJobActions;
        final MaterialButton btnEditJob;
        final MaterialButton btnCancelJob;
        final MaterialButton btnOpenPdf;
        final MaterialButton btnAdvanceStatus;

        JobViewHolder(@NonNull View itemView) {
            super(itemView);
            tvJobTitle = itemView.findViewById(R.id.tvJobTitle);
            tvJobStatus = itemView.findViewById(R.id.tvJobStatus);
            layoutRequesterRow = itemView.findViewById(R.id.layoutRequesterRow);
            tvRequesterName = itemView.findViewById(R.id.tvRequesterName);
            tvPagesValue = itemView.findViewById(R.id.tvPagesValue);
            tvCopiesValue = itemView.findViewById(R.id.tvCopiesValue);
            tvModeValue = itemView.findViewById(R.id.tvModeValue);
            tvJobTimestamps = itemView.findViewById(R.id.tvJobTimestamps);
            layoutJobActions = itemView.findViewById(R.id.layoutJobActions);
            btnEditJob = itemView.findViewById(R.id.btnEditJob);
            btnCancelJob = itemView.findViewById(R.id.btnCancelJob);
            btnOpenPdf = itemView.findViewById(R.id.btnOpenPdf);
            btnAdvanceStatus = itemView.findViewById(R.id.btnAdvanceStatus);
        }
    }
}
