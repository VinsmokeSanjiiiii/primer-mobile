package com.example.primer3.agent;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.BaseActivity;
import com.example.primer3.InfractionAdapter;
import com.example.primer3.R;
import com.example.primer3.models.Infraction;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class InfractionsActivity extends BaseActivity {

    private InfractionAdapter adapter;
    private List<Infraction> infractionList;
    private DatabaseReference databaseReference;
    private String employeeID;
    private ProgressBar progressBar;
    private TextView noDataText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_infractions);

        RecyclerView recyclerView = findViewById(R.id.infractions_recycler);
        progressBar = findViewById(R.id.loading_progress);
        noDataText = findViewById(R.id.no_data_text);
        ImageView backBtn = findViewById(R.id.back_btn);

        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        infractionList = new ArrayList<>();
        adapter = new InfractionAdapter(this, infractionList);
        recyclerView.setAdapter(adapter);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        employeeID = prefs.getString("Employee_ID_Number", "");

        if (employeeID.isEmpty()) {
            Toast.makeText(this, "User session invalid", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseReference = FirebaseDatabase.getInstance().getReference("InfractionList");
        backBtn.setOnClickListener(v -> onBackPressed());
        fetchInfractions();
    }

    private void fetchInfractions() {
        progressBar.setVisibility(View.VISIBLE);
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                infractionList.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                        try {
                            String recordEmpID = dataSnapshot.child("Employee_ID_Number").getValue(String.class);
                            if (recordEmpID != null && recordEmpID.equals(employeeID)) {
                                Infraction infraction = dataSnapshot.getValue(Infraction.class);
                                if (infraction != null) {
                                    infractionList.add(infraction);
                                }
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);

                if (infractionList.isEmpty()) {
                    noDataText.setVisibility(View.VISIBLE);
                } else {
                    noDataText.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(InfractionsActivity.this, "Failed to load data", Toast.LENGTH_SHORT).show();
            }
        });
    }
}