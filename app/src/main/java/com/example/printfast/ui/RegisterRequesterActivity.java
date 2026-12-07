package com.example.printfast.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.printfast.R;
import com.example.printfast.model.RegisterResponse;
import com.example.printfast.network.ApiClient;
import com.example.printfast.network.NetworkErrorUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterRequesterActivity extends AppCompatActivity {

    private TextInputLayout tilFullName;
    private TextInputLayout tilRegUsername;
    private TextInputLayout tilRegPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etFullName;
    private TextInputEditText etRegUsername;
    private TextInputEditText etRegPassword;
    private TextInputEditText etConfirmPassword;
    private TextView tvRegisterError;
    private MaterialButton btnCreateRequester;
    private ProgressBar progressRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register_requester);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        UiUtils.setupToolbar(this, toolbar, getString(R.string.action_register_requester), true);

        tilFullName = findViewById(R.id.tilFullName);
        tilRegUsername = findViewById(R.id.tilRegUsername);
        tilRegPassword = findViewById(R.id.tilRegPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etFullName = findViewById(R.id.etFullName);
        etRegUsername = findViewById(R.id.etRegUsername);
        etRegPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        tvRegisterError = findViewById(R.id.tvRegisterError);
        btnCreateRequester = findViewById(R.id.btnCreateRequester);
        progressRegister = findViewById(R.id.progressRegister);

        btnCreateRequester.setOnClickListener(v -> validateAndSubmit());
    }

    private void validateAndSubmit() {
        tilFullName.setError(null);
        tilRegUsername.setError(null);
        tilRegPassword.setError(null);
        tilConfirmPassword.setError(null);
        tvRegisterError.setVisibility(View.GONE);

        String fullName = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
        String username = etRegUsername.getText() != null ? etRegUsername.getText().toString().trim() : "";
        String password = etRegPassword.getText() != null ? etRegPassword.getText().toString() : "";
        String confirm = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        boolean valid = true;
        if (fullName.isEmpty()) {
            tilFullName.setError("Full name is required");
            valid = false;
        }
        if (!username.matches("^[a-zA-Z0-9_.-]{3,50}$")) {
            tilRegUsername.setError("3-50 chars (letters, numbers, _, ., -)");
            valid = false;
        }
        if (password.length() < 6) {
            tilRegPassword.setError("Password must be at least 6 characters");
            valid = false;
        }
        if (!password.equals(confirm)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        ApiClient.getService(this).registerRequester(fullName, username, password)
                .enqueue(new Callback<RegisterResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RegisterResponse> call, @NonNull Response<RegisterResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            Toast.makeText(
                                    RegisterRequesterActivity.this,
                                    "Registered staff requester: " + username,
                                    Toast.LENGTH_LONG
                            ).show();
                            finish();
                            return;
                        }
                        showError(NetworkErrorUtils.parseHttpError(response));
                    }

                    @Override
                    public void onFailure(@NonNull Call<RegisterResponse> call, @NonNull Throwable t) {
                        setLoading(false);
                        showError(NetworkErrorUtils.parseFailure(t));
                    }
                });
    }

    private void setLoading(boolean loading) {
        btnCreateRequester.setEnabled(!loading);
        progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        tvRegisterError.setText(message);
        tvRegisterError.setVisibility(View.VISIBLE);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
