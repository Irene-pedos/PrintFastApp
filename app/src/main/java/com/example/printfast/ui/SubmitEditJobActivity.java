package com.example.printfast.ui;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;

import com.example.printfast.R;
import com.example.printfast.model.JobResponse;
import com.example.printfast.model.PrintRequest;
import com.example.printfast.network.ApiClient;
import com.example.printfast.network.NetworkErrorUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SubmitEditJobActivity extends AppCompatActivity {

    public static final String EXTRA_JOB = "extra_job";
    private static final long MAX_PDF_BYTES = 10L * 1024L * 1024L;

    private TextInputLayout tilDocumentTitle;
    private TextInputLayout tilPageCount;
    private TextInputLayout tilCopies;
    private TextInputEditText etDocumentTitle;
    private TextInputEditText etPageCount;
    private TextInputEditText etCopies;
    private MaterialButtonToggleGroup togglePrintMode;
    private MaterialCardView cardPdfPicker;
    private TextView tvPickPdfLabel;
    private MaterialButton btnSaveJob;
    private TextView tvSelectedPdf;
    private TextView tvFormError;
    private ProgressBar progressSubmit;

    private PrintRequest editingJob;
    private Uri selectedPdfUri;
    private String selectedPdfName = "document.pdf";
    private long selectedPdfSize = -1;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String[]> pdfPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    selectedPdfUri = uri;
                    inspectSelectedPdf(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_edit_job);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.main));

        editingJob = IntentCompat.getSerializableExtra(getIntent(), EXTRA_JOB, PrintRequest.class);

        UiUtils.setupFloatingHeader(
                this,
                R.id.btnBack,
                R.id.tvToolbarTitle,
                editingJob != null ? getString(R.string.title_edit_job) : getString(R.string.title_submit_job)
        );

        tilDocumentTitle = findViewById(R.id.tilDocumentTitle);
        tilPageCount = findViewById(R.id.tilPageCount);
        tilCopies = findViewById(R.id.tilCopies);
        etDocumentTitle = findViewById(R.id.etDocumentTitle);
        etPageCount = findViewById(R.id.etPageCount);
        etCopies = findViewById(R.id.etCopies);
        togglePrintMode = findViewById(R.id.togglePrintMode);
        cardPdfPicker = findViewById(R.id.cardPdfPicker);
        tvPickPdfLabel = findViewById(R.id.tvPickPdfLabel);
        btnSaveJob = findViewById(R.id.btnSaveJob);
        tvSelectedPdf = findViewById(R.id.tvSelectedPdf);
        tvFormError = findViewById(R.id.tvFormError);
        progressSubmit = findViewById(R.id.progressSubmit);

        if (editingJob != null) {
            etDocumentTitle.setText(editingJob.getDocumentTitle());
            etPageCount.setText(String.valueOf(editingJob.getPageCount()));
            etCopies.setText(String.valueOf(editingJob.getCopies()));
            if ("colour".equalsIgnoreCase(editingJob.getPrintMode())) {
                togglePrintMode.check(R.id.btnModeColour);
            } else {
                togglePrintMode.check(R.id.btnModeBlackWhite);
            }
            tvPickPdfLabel.setText(R.string.btn_replace_pdf);
            btnSaveJob.setText(R.string.btn_update_job);
            tvSelectedPdf.setText("Current PDF kept (" + editingJob.getFilePath() + ")");
        }

        cardPdfPicker.setOnClickListener(v -> pdfPickerLauncher.launch(new String[]{"application/pdf"}));
        btnSaveJob.setOnClickListener(v -> validateAndSubmit());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ioExecutor.shutdownNow();
    }

    private void inspectSelectedPdf(Uri uri) {
        String name = "document.pdf";
        long size = -1;
        ContentResolver resolver = getContentResolver();
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIndex >= 0 && cursor.getString(nameIndex) != null) {
                    name = cursor.getString(nameIndex);
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception ignored) {
        }

        if (!name.toLowerCase().endsWith(".pdf")) {
            name = name + ".pdf";
        }
        selectedPdfName = name;
        selectedPdfSize = size;

        String label = "Selected: " + name;
        if (size > 0) {
            label += " (" + Math.max(1, size / 1024) + " KB)";
        }
        tvSelectedPdf.setText(label);
        tvFormError.setVisibility(View.GONE);
    }

    private void validateAndSubmit() {
        tilDocumentTitle.setError(null);
        tilPageCount.setError(null);
        tilCopies.setError(null);
        tvFormError.setVisibility(View.GONE);

        String title = etDocumentTitle.getText() != null ? etDocumentTitle.getText().toString().trim() : "";
        String pageStr = etPageCount.getText() != null ? etPageCount.getText().toString().trim() : "";
        String copiesStr = etCopies.getText() != null ? etCopies.getText().toString().trim() : "";
        String printMode = (togglePrintMode.getCheckedButtonId() == R.id.btnModeColour) ? "colour" : "black_and_white";

        boolean valid = true;
        if (title.isEmpty()) {
            tilDocumentTitle.setError("Document title is required");
            valid = false;
        }

        int pageCount = 0;
        try {
            pageCount = Integer.parseInt(pageStr);
            if (pageCount <= 0) {
                tilPageCount.setError("Must be at least 1");
                valid = false;
            }
        } catch (NumberFormatException e) {
            tilPageCount.setError("Enter a valid page count");
            valid = false;
        }

        int copies = 0;
        try {
            copies = Integer.parseInt(copiesStr);
            if (copies <= 0) {
                tilCopies.setError("Must be at least 1");
                valid = false;
            }
        } catch (NumberFormatException e) {
            tilCopies.setError("Enter a valid number of copies");
            valid = false;
        }

        if (editingJob == null && selectedPdfUri == null) {
            showFormError("Please select a PDF document to upload.");
            valid = false;
        }

        if (selectedPdfUri != null && selectedPdfSize > MAX_PDF_BYTES) {
            showFormError("Selected PDF exceeds the 10 MB upload limit.");
            valid = false;
        }

        if (!valid) {
            return;
        }

        setLoading(true);
        final int finalPageCount = pageCount;
        final int finalCopies = copies;

        ioExecutor.execute(() -> {
            File tempFile = null;
            try {
                MultipartBody.Part pdfPart = null;
                if (selectedPdfUri != null) {
                    tempFile = copyUriToTempFile(selectedPdfUri);
                    if (tempFile.length() == 0) {
                        throw new IllegalArgumentException("Selected PDF file is empty.");
                    }
                    if (tempFile.length() > MAX_PDF_BYTES) {
                        throw new IllegalArgumentException("Selected PDF exceeds the 10 MB limit.");
                    }
                    RequestBody fileBody = RequestBody.create(tempFile, MediaType.parse("application/pdf"));
                    pdfPart = MultipartBody.Part.createFormData("pdf_file", selectedPdfName, fileBody);
                }

                final File uploadTemp = tempFile;
                final MultipartBody.Part finalPdfPart = pdfPart;

                runOnUiThread(() -> sendRequest(title, finalPageCount, finalCopies, printMode, finalPdfPart, uploadTemp));
            } catch (Exception e) {
                if (tempFile != null && tempFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tempFile.delete();
                }
                runOnUiThread(() -> {
                    setLoading(false);
                    showFormError("Could not read selected PDF: " + e.getMessage());
                });
            }
        });
    }

    private File copyUriToTempFile(Uri uri) throws Exception {
        File tempFile = File.createTempFile("upload_", ".pdf", getCacheDir());
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(tempFile)) {
            if (in == null) {
                throw new IllegalStateException("Unable to open selected file stream.");
            }
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
            }
            out.flush();
        }
        return tempFile;
    }

    private void sendRequest(
            String title,
            int pageCount,
            int copies,
            String printMode,
            MultipartBody.Part pdfPart,
            File uploadTemp
    ) {
        MediaType textType = MediaType.parse("text/plain");
        RequestBody titleBody = RequestBody.create(title, textType);
        RequestBody pageBody = RequestBody.create(String.valueOf(pageCount), textType);
        RequestBody copiesBody = RequestBody.create(String.valueOf(copies), textType);
        RequestBody modeBody = RequestBody.create(printMode, textType);

        Call<JobResponse> call;
        if (editingJob == null) {
            call = ApiClient.getService(this).submitJob(titleBody, pageBody, copiesBody, modeBody, pdfPart);
        } else {
            RequestBody idBody = RequestBody.create(String.valueOf(editingJob.getRequestId()), textType);
            call = ApiClient.getService(this).editJob(idBody, titleBody, pageBody, copiesBody, modeBody, pdfPart);
        }

        call.enqueue(new Callback<JobResponse>() {
            @Override
            public void onResponse(@NonNull Call<JobResponse> call, @NonNull Response<JobResponse> response) {
                cleanupTemp(uploadTemp);
                setLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(
                            SubmitEditJobActivity.this,
                            editingJob == null ? "Print request submitted!" : "Print request updated!",
                            Toast.LENGTH_SHORT
                    ).show();
                    setResult(RESULT_OK);
                    finish();
                    return;
                }
                showFormError(NetworkErrorUtils.parseHttpError(response));
            }

            @Override
            public void onFailure(@NonNull Call<JobResponse> call, @NonNull Throwable t) {
                cleanupTemp(uploadTemp);
                setLoading(false);
                showFormError(NetworkErrorUtils.parseFailure(t));
            }
        });
    }

    private void cleanupTemp(File temp) {
        if (temp != null && temp.exists()) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
        }
    }

    private void setLoading(boolean loading) {
        btnSaveJob.setEnabled(!loading);
        cardPdfPicker.setEnabled(!loading);
        progressSubmit.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showFormError(String message) {
        tvFormError.setText(message);
        tvFormError.setVisibility(View.VISIBLE);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
