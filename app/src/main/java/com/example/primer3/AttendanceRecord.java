package com.example.primer3;
public class AttendanceRecord {
    private final String dateIn;
    private final String timeIn;
    private final String dateOut;
    private final String timeOut;
    private final String totalHours;
    private String note;private long clockOutTs = 0L;
    private boolean noteLocked = false;

    public AttendanceRecord(
            String dateIn,
            String timeIn,
            String dateOut,
            String timeOut,
            String totalHours,
            String note
    ) {
        this.dateIn     = dateIn;
        this.timeIn     = timeIn;
        this.dateOut    = dateOut;
        this.timeOut    = timeOut;
        this.totalHours = totalHours;
        this.note = note;
    }
    public String getDateIn()     { return dateIn;     }
    public String getTimeIn()     { return timeIn;     }
    public String getDateOut()    { return dateOut;    }
    public String getTimeOut()    { return timeOut;    }
    public String getTotalHours() { return totalHours; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note;}
    public long getClockOutTs() { return clockOutTs; }
    public void setClockOutTs(long clockOutTs) { this.clockOutTs = clockOutTs; }
    public boolean isNoteLocked() { return noteLocked; }
    public void setNoteLocked(boolean noteLocked) { this.noteLocked = noteLocked; }
}
