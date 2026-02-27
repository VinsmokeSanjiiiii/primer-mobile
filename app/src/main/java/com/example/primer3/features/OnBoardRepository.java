package com.example.primer3.features;

import com.google.firebase.database.*;

public class OnBoardRepository {

    private final DatabaseReference rootRef;

    public OnBoardRepository() {
        rootRef = FirebaseDatabase.getInstance().getReference();
    }

    public void fetchUser(String uid, ValueEventListener listener) {
        rootRef.child("Primer_Users")
                .child(uid)
                .addListenerForSingleValueEvent(listener);
    }

    public void observeAttendance(String uid, ValueEventListener listener) {
        rootRef.child("Attendance")
                .child(uid)
                .addValueEventListener(listener);
    }

    public void saveAttendance(String uid, String key, Object data) {
        rootRef.child("Attendance")
                .child(uid)
                .child(key)
                .setValue(data);
    }

    public void submitLeave(String uid, Object data) {
        rootRef.child("Leave_Requests")
                .child(uid)
                .push()
                .setValue(data);
    }

    public void submitCoverage(String uid, Object data) {
        rootRef.child("Coverage")
                .child(uid)
                .push()
                .setValue(data);
    }

    public void saveNotification(String uid, Object data) {
        rootRef.child("Notifications")
                .child(uid)
                .push()
                .setValue(data);
    }
}
