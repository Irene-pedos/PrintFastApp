package com.example.printfast.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.printfast.R;
import com.example.printfast.model.LoginResponse;
import com.example.printfast.network.ApiClient;
import com.example.printfast.network.NetworkErrorUtils;
import com.example.printfast.session.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilUsername;
    private TextInputLayout tilPassword;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private TextView tvLoginError;
    private MaterialButton btnSignIn;
    private ProgressBar progressLogin;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (sessionManager.isLoggedIn()) {
            openDashboard();
            return;
        }

        setContentView(R.layout.activity_login);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.main));

        tilUsername = findViewById(R.id.tilUsername);
        tilPassword = findViewById(R.id.tilPassword);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        tvLoginError = findViewById(R.id.tvLoginError);
        btnSignIn = findViewById(R.id.btnSignIn);
        progressLogin = findViewById(R.id.progressLogin);

        btnSignIn.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        tilUsername.setError(null);
        tilPassword.setError(null);
        tvLoginError.setVisibility(View.GONE);

        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        boolean valid = true;
        if (username.isEmpty()) {
            tilUsername.setError("Enter your username");
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError("Enter your password");
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        ApiClient.getService(this).login(username, password).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    LoginResponse body = response.body();
                    if (body.getUser() != null && body.getToken() != null) {
                        sessionManager.saveSession(body.getToken(), body.getUser());
                        Toast.makeText(LoginActivity.this, "Welcome, " + body.getUser().getFullName(), Toast.LENGTH_SHORT).show();
                        openDashboard();
                        return;
                    }
                }
                showError(NetworkErrorUtils.parseHttpError(response));
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                setLoading(false);
                showError(NetworkErrorUtils.parseFailure(t));
            }
        });
    }

    private void setLoading(boolean loading) {
        btnSignIn.setEnabled(!loading);
        progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        tvLoginError.setText(message);
        tvLoginError.setVisibility(View.VISIBLE);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void openDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
