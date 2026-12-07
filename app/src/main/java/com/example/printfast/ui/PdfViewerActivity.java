package com.example.printfast.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.printfast.R;
import com.google.android.material.appbar.MaterialToolbar;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PdfViewerActivity extends AppCompatActivity {

    public static final String EXTRA_PDF_PATH = "extra_pdf_path";
    public static final String EXTRA_TITLE = "extra_title";

    private final ExecutorService renderExecutor = Executors.newSingleThreadExecutor();
    private final List<Bitmap> renderedPages = new ArrayList<>();
    private File pdfFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_viewer);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.main));

        String pdfPath = getIntent().getStringExtra(EXTRA_PDF_PATH);
        String title = getIntent().getStringExtra(EXTRA_TITLE);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        UiUtils.setupToolbar(this, toolbar, title != null ? title : "PDF Document", true);

        TextView tvPdfPageCount = findViewById(R.id.tvPdfPageCount);
        RecyclerView recyclerPdfPages = findViewById(R.id.recyclerPdfPages);
        recyclerPdfPages.setLayoutManager(new LinearLayoutManager(this));
        PdfPageAdapter adapter = new PdfPageAdapter(renderedPages);
        recyclerPdfPages.setAdapter(adapter);

        if (pdfPath == null) {
            Toast.makeText(this, "Missing PDF file path.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        pdfFile = new File(pdfPath);
        if (!pdfFile.exists()) {
            Toast.makeText(this, "PDF file could not be found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        findViewById(R.id.btnOpenExternal).setOnClickListener(v -> openExternally());

        tvPdfPageCount.setText("Rendering PDF...");
        final int targetWidth = Math.max(720, getResources().getDisplayMetrics().widthPixels - 64);

        renderExecutor.execute(() -> {
            List<Bitmap> pages = new ArrayList<>();
            try (ParcelFileDescriptor pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
                 PdfRenderer renderer = new PdfRenderer(pfd)) {
                int count = renderer.getPageCount();
                for (int i = 0; i < count; i++) {
                    try (PdfRenderer.Page page = renderer.openPage(i)) {
                        int height = Math.max(1, (int) ((float) targetWidth * page.getHeight() / page.getWidth()));
                        Bitmap bmp = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888);
                        Canvas canvas = new Canvas(bmp);
                        canvas.drawColor(Color.WHITE);
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        pages.add(bmp);
                    }
                }
                runOnUiThread(() -> {
                    renderedPages.clear();
                    renderedPages.addAll(pages);
                    adapter.notifyDataSetChanged();
                    tvPdfPageCount.setText(pages.size() + (pages.size() == 1 ? " page" : " pages"));
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    tvPdfPageCount.setText("Unable to render PDF inside app: " + e.getMessage());
                    Toast.makeText(this, "Try 'Open External' or verify the uploaded PDF.", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void openExternally() {
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", pdfFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No external PDF viewer installed on this device.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        renderExecutor.shutdownNow();
        for (Bitmap bmp : renderedPages) {
            if (bmp != null && !bmp.isRecycled()) {
                bmp.recycle();
            }
        }
        renderedPages.clear();
    }

    private static class PdfPageAdapter extends RecyclerView.Adapter<PdfPageAdapter.PageViewHolder> {
        private final List<Bitmap> pages;

        PdfPageAdapter(List<Bitmap> pages) {
            this.pages = pages;
        }

        @NonNull
        @Override
        public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pdf_page, parent, false);
            return new PageViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
            holder.ivPdfPage.setImageBitmap(pages.get(position));
            holder.tvPageLabel.setText("Page " + (position + 1) + " of " + pages.size());
        }

        @Override
        public int getItemCount() {
            return pages.size();
        }

        static class PageViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivPdfPage;
            final TextView tvPageLabel;

            PageViewHolder(@NonNull View itemView) {
                super(itemView);
                ivPdfPage = itemView.findViewById(R.id.ivPdfPage);
                tvPageLabel = itemView.findViewById(R.id.tvPageLabel);
            }
        }
    }
}
