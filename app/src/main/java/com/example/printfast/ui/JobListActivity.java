package com.example.printfast.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.printfast.R;
import com.example.printfast.model.JobResponse;
import com.example.printfast.model.JobsResponse;
import com.example.printfast.model.PrintRequest;
import com.example.printfast.network.ApiClient;
import com.example.printfast.network.NetworkErrorUtils;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class JobListActivity extends AppCompatActivity implements JobAdapter.OnJobActionListener {

    public static final String EXTRA_MODE = "extra_mode";
    public static final String MODE_REQUESTER_ACTIVE = "requester_active";
    public static final String MODE_OPERATOR_ACTIVE = "operator_active";
    public static final String MODE_OPERATOR_CANCELLED = "operator_cancelled";

    private String mode;
    private JobAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressList;
    private MaterialCardView cardErrorBanner;
    private MaterialCardView cardEmptyState;
    private TextView tvListError;
    private TextView tvEmptyJobs;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_job_list);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.main));

        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) {
            mode = MODE_REQUESTER_ACTIVE;
        }

        UiUtils.setupFloatingHeader(this, R.id.btnBack, R.id.tvToolbarTitle, resolveTitle());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        progressList = findViewById(R.id.progressList);
        cardErrorBanner = findViewById(R.id.cardErrorBanner);
        cardEmptyState = findViewById(R.id.cardEmptyState);
        tvListError = findViewById(R.id.tvListError);
        tvEmptyJobs = findViewById(R.id.tvEmptyJobs);

        RecyclerView recyclerJobs = findViewById(R.id.recyclerJobs);
        int spanCount = UiUtils.isWideScreen(this) ? 2 : 1;
        recyclerJobs.setLayoutManager(new GridLayoutManager(this, spanCount));
        adapter = new JobAdapter(mode, this);
        recyclerJobs.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadJobs);
        findViewById(R.id.btnRefreshTop).setOnClickListener(v -> loadJobs());
        findViewById(R.id.btnRetryList).setOnClickListener(v -> loadJobs());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadJobs();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ioExecutor.shutdownNow();
    }

    private String resolveTitle() {
        if (MODE_OPERATOR_ACTIVE.equals(mode)) {
            return getString(R.string.action_active_queue);
        }
        if (MODE_OPERATOR_CANCELLED.equals(mode)) {
            return getString(R.string.action_cancelled_history);
        }
        return getString(R.string.action_my_jobs);
    }

    private void loadJobs() {
        cardErrorBanner.setVisibility(View.GONE);
        if (!swipeRefresh.isRefreshing()) {
            progressList.setVisibility(View.VISIBLE);
        }

        String viewParam = MODE_OPERATOR_CANCELLED.equals(mode) ? "cancelled" : "active";
        ApiClient.getService(this).listJobs(viewParam).enqueue(new Callback<JobsResponse>() {
            @Override
            public void onResponse(@NonNull Call<JobsResponse> call, @NonNull Response<JobsResponse> response) {
                progressList.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);

                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<PrintRequest> jobs = response.body().getJobs();
                    adapter.setJobs(jobs);
                    if (jobs == null || jobs.isEmpty()) {
                        tvEmptyJobs.setText(MODE_OPERATOR_CANCELLED.equals(mode)
                                ? "No cancelled print jobs in history."
                                : "No active print jobs right now.");
                        cardEmptyState.setVisibility(View.VISIBLE);
                    } else {
                        cardEmptyState.setVisibility(View.GONE);
                    }
                    return;
                }

                showBannerError(NetworkErrorUtils.parseHttpError(response));
            }

            @Override
            public void onFailure(@NonNull Call<JobsResponse> call, @NonNull Throwable t) {
                progressList.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                showBannerError(NetworkErrorUtils.parseFailure(t));
            }
        });
    }

    private void showBannerError(String message) {
        tvListError.setText(message);
        cardErrorBanner.setVisibility(View.VISIBLE);
    }

    @Override
    public void onEditJob(PrintRequest job) {
        Intent intent = new Intent(this, SubmitEditJobActivity.class);
        intent.putExtra(SubmitEditJobActivity.EXTRA_JOB, job);
        startActivity(intent);
    }

    @Override
    public void onCancelJob(PrintRequest job) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancel Print Job?")
                .setMessage("Are you sure you want to cancel \"" + job.getDocumentTitle()
                        + "\"? It will be removed from active lists and recorded as Cancelled in operator history.")
                .setNegativeButton("Keep Job", null)
                .setPositiveButton("Cancel Job", (dialog, which) -> performCancelJob(job.getRequestId()))
                .show();
    }

    private void performCancelJob(int requestId) {
        progressList.setVisibility(View.VISIBLE);
        ApiClient.getService(this).cancelJob(requestId).enqueue(new Callback<JobResponse>() {
            @Override
            public void onResponse(@NonNull Call<JobResponse> call, @NonNull Response<JobResponse> response) {
                progressList.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(JobListActivity.this, "Print job cancelled.", Toast.LENGTH_SHORT).show();
                    loadJobs();
                    return;
                }
                Toast.makeText(JobListActivity.this, NetworkErrorUtils.parseHttpError(response), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<JobResponse> call, @NonNull Throwable t) {
                progressList.setVisibility(View.GONE);
                Toast.makeText(JobListActivity.this, NetworkErrorUtils.parseFailure(t), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onAdvanceStatus(PrintRequest job, String nextStatus) {
        progressList.setVisibility(View.VISIBLE);
        ApiClient.getService(this).updateStatus(job.getRequestId(), nextStatus).enqueue(new Callback<JobResponse>() {
            @Override
            public void onResponse(@NonNull Call<JobResponse> call, @NonNull Response<JobResponse> response) {
                progressList.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(
                            JobListActivity.this,
                            "Job moved to " + UiUtils.formatStatusLabel(nextStatus),
                            Toast.LENGTH_SHORT
                    ).show();
                    loadJobs();
                    return;
                }
                Toast.makeText(JobListActivity.this, NetworkErrorUtils.parseHttpError(response), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<JobResponse> call, @NonNull Throwable t) {
                progressList.setVisibility(View.GONE);
                Toast.makeText(JobListActivity.this, NetworkErrorUtils.parseFailure(t), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onOpenPdf(PrintRequest job) {
        progressList.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Downloading PDF...", Toast.LENGTH_SHORT).show();

        ApiClient.getService(this).downloadPdf(job.getRequestId()).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    progressList.setVisibility(View.GONE);
                    Toast.makeText(JobListActivity.this, NetworkErrorUtils.parseHttpError(response), Toast.LENGTH_LONG).show();
                    return;
                }

                final ResponseBody body = response.body();
                ioExecutor.execute(() -> {
                    try {
                        File pdfDir = new File(getCacheDir(), "pdfs");
                        if (!pdfDir.exists() && !pdfDir.mkdirs()) {
                            throw new IllegalStateException("Cannot create cache directory");
                        }
                        File outFile = new File(pdfDir, "job_" + job.getRequestId() + ".pdf");
                        try (InputStream in = body.byteStream(); FileOutputStream out = new FileOutputStream(outFile)) {
                            byte[] buffer = new byte[8192];
                            int len;
                            while ((len = in.read(buffer)) != -1) {
                                out.write(buffer, 0, len);
                            }
                            out.flush();
                        }
                        runOnUiThread(() -> {
                            progressList.setVisibility(View.GONE);
                            Intent intent = new Intent(JobListActivity.this, PdfViewerActivity.class);
                            intent.putExtra(PdfViewerActivity.EXTRA_PDF_PATH, outFile.getAbsolutePath());
                            intent.putExtra(PdfViewerActivity.EXTRA_TITLE, job.getDocumentTitle());
                            startActivity(intent);
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            progressList.setVisibility(View.GONE);
                            Toast.makeText(JobListActivity.this, "Failed to read PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
                    }
                });
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                progressList.setVisibility(View.GONE);
                Toast.makeText(JobListActivity.this, NetworkErrorUtils.parseFailure(t), Toast.LENGTH_LONG).show();
            }
        });
    }
}
