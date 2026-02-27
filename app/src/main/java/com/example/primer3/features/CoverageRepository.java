package com.example.primer3.features;

import androidx.annotation.NonNull;
import com.example.primer3.models.CoverageItem;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class CoverageRepository {
    private final DatabaseReference coverageRef;

    public CoverageRepository() {
        this.coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
    }

    public interface CoverageCallback {
        void onSuccess(List<CoverageItem> items);
        void onError(String error);
    }

    public void fetchUserCoverage(String employeeId, CoverageCallback callback) {
        coverageRef.orderByChild("Employee_ID_Number").equalTo(employeeId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<CoverageItem> items = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            CoverageItem item = child.getValue(CoverageItem.class);
                            if (item != null) {
                                items.add(item);
                            }
                        }
                        callback.onSuccess(items);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.getMessage());
                    }
                });
    }
}