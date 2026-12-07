package com.example.printfast.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.printfast.R;
import com.example.printfast.session.SessionManager;
import com.google.android.material.button.MaterialButton;

public class DashboardActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }

        setContentView(R.layout.activity_dashboard);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.main));

        TextView tvWelcomeName = findViewById(R.id.tvWelcomeName);
        TextView tvUsernameSub = findViewById(R.id.tvUsernameSub);
        TextView tvRoleBadge = findViewById(R.id.tvRoleBadge);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        LinearLayout layoutRequesterActions = findViewById(R.id.layoutRequesterActions);
        LinearLayout layoutOperatorActions = findViewById(R.id.layoutOperatorActions);

        tvWelcomeName.setText(sessionManager.getFullName());
        tvUsernameSub.setText("@" + sessionManager.getUsername());

        if (sessionManager.isPrintOperator()) {
            tvRoleBadge.setText(R.string.role_print_operator);
            layoutOperatorActions.setVisibility(View.VISIBLE);
            layoutRequesterActions.setVisibility(View.GONE);
        } else {
            tvRoleBadge.setText(R.string.role_staff_requester);
            layoutRequesterActions.setVisibility(View.VISIBLE);
            layoutOperatorActions.setVisibility(View.GONE);
        }

        btnLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            redirectToLogin();
        });

        // Staff Requester navigation
        findViewById(R.id.cardSubmitJob).setOnClickListener(v ->
                startActivity(new Intent(this, SubmitEditJobActivity.class))
        );
        findViewById(R.id.cardMyJobs).setOnClickListener(v ->
                openJobList(JobListActivity.MODE_REQUESTER_ACTIVE)
        );

        // Print Operator navigation
        findViewById(R.id.cardActiveQueue).setOnClickListener(v ->
                openJobList(JobListActivity.MODE_OPERATOR_ACTIVE)
        );
        findViewById(R.id.cardCancelledHistory).setOnClickListener(v ->
                openJobList(JobListActivity.MODE_OPERATOR_CANCELLED)
        );
        findViewById(R.id.cardRegisterRequester).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterRequesterActivity.class))
        );
    }

    private void openJobList(String mode) {
        Intent intent = new Intent(this, JobListActivity.class);
        intent.putExtra(JobListActivity.EXTRA_MODE, mode);
        startActivity(intent);
    }

    private void redirectToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
