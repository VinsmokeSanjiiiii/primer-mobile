package com.example.primer3.agent;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.BaseActivity;
import com.example.primer3.CoverageHistoryAdapter;
import com.example.primer3.R;
import com.example.primer3.features.CoverageRepository;
import com.example.primer3.models.CoverageItem;
import com.example.primer3.utils.CoverageUtils;
import java.util.ArrayList;
import java.util.List;

public class CoverageRecordsActivity extends BaseActivity {

    private CoverageHistoryAdapter adapter;
    private ProgressBar progressBar;
    private CoverageRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_requests);

        RecyclerView recyclerView = findViewById(R.id.recordsRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        TextView backButton = findViewById(R.id.back);

        View toggleContainer = findViewById(R.id.btn_show_leaves).getParent() instanceof View ? (View) findViewById(R.id.btn_show_leaves).getParent() : null;
        if (toggleContainer != null) toggleContainer.setVisibility(View.GONE);

        backButton.setText("Coverage Records");

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CoverageHistoryAdapter(this, new ArrayList<>());
        recyclerView.setAdapter(adapter);

        repository = new CoverageRepository();

        loadCoverageData();

        backButton.setOnClickListener(v -> finish());
    }

    private void loadCoverageData() {
        String employeeId = getSharedPreferences("UserPrefs", MODE_PRIVATE)
                .getString("Employee_ID_Number", "");

        if (employeeId.isEmpty()) {
            Toast.makeText(this, "Session Error: No Employee ID", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        repository.fetchUserCoverage(employeeId, new CoverageRepository.CoverageCallback() {
            @Override
            public void onSuccess(List<CoverageItem> items) {
                progressBar.setVisibility(View.GONE);

                if (items.isEmpty()) {
                    handleEmptyState();
                } else {
                    CoverageUtils.sortCoverageByDateDesc(items);
                    adapter.updateList(items);
                }
            }

            @Override
            public void onError(String error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(CoverageRecordsActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleEmptyState() {
        Toast.makeText(this, "No coverage records found.", Toast.LENGTH_SHORT).show();

    }
}