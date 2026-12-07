package com.example.printfast.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.printfast.R;
import com.example.printfast.session.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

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
        RecyclerView recyclerActions = findViewById(R.id.recyclerDashboardActions);

        tvWelcomeName.setText(sessionManager.getFullName());
        tvUsernameSub.setText("@" + sessionManager.getUsername());

        List<DashboardActionAdapter.ActionItem> actions = new ArrayList<>();
        if (sessionManager.isPrintOperator()) {
            tvRoleBadge.setText(R.string.role_print_operator);
            actions.add(new DashboardActionAdapter.ActionItem(
                    R.drawable.ic_list_jobs,
                    getString(R.string.action_active_queue),
                    getString(R.string.action_active_queue_desc),
                    () -> openJobList(JobListActivity.MODE_OPERATOR_ACTIVE)
            ));
            actions.add(new DashboardActionAdapter.ActionItem(
                    R.drawable.ic_history,
                    getString(R.string.action_cancelled_history),
                    getString(R.string.action_cancelled_history_desc),
                    () -> openJobList(JobListActivity.MODE_OPERATOR_CANCELLED)
            ));
            actions.add(new DashboardActionAdapter.ActionItem(
                    R.drawable.ic_person_add,
                    getString(R.string.action_register_requester),
                    getString(R.string.action_register_requester_desc),
                    () -> startActivity(new Intent(this, RegisterRequesterActivity.class))
            ));
        } else {
            tvRoleBadge.setText(R.string.role_staff_requester);
            actions.add(new DashboardActionAdapter.ActionItem(
                    R.drawable.ic_add_job,
                    getString(R.string.action_submit_job),
                    getString(R.string.action_submit_job_desc),
                    () -> startActivity(new Intent(this, SubmitEditJobActivity.class))
            ));
            actions.add(new DashboardActionAdapter.ActionItem(
                    R.drawable.ic_list_jobs,
                    getString(R.string.action_my_jobs),
                    getString(R.string.action_my_jobs_desc),
                    () -> openJobList(JobListActivity.MODE_REQUESTER_ACTIVE)
            ));
        }

        int spanCount = UiUtils.isWideScreen(this) ? Math.min(3, actions.size()) : 2;
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, spanCount);
        gridLayoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                if (spanCount == 2 && actions.size() == 3 && position == 2) {
                    return 2;
                }
                return 1;
            }
        });

        recyclerActions.setLayoutManager(gridLayoutManager);
        recyclerActions.setAdapter(new DashboardActionAdapter(actions));

        btnLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            redirectToLogin();
        });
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
