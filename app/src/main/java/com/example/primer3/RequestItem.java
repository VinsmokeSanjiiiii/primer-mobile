package com.example.primer3;

public class RequestItem {
    private String leaveType;
    private String leaveDate;
    private String status;
    private String cancellationReason;
    private boolean isExpanded;
    private String key;

    public RequestItem(String key, String leaveType, String leaveDate, String status, String cancellationReason) {
        this.key = key;
        this.leaveType = leaveType;
        this.leaveDate = leaveDate;
        this.status = status;
        this.cancellationReason = cancellationReason;
        this.isExpanded = false;
    }

    public String getKey() {
        return key;
    }

    public String getLeaveType() {
        return leaveType;
    }

    public String getLeaveDate() {
        return leaveDate;
    }

    public String getStatus() {
        return status;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public boolean isExpanded() {
        return isExpanded;
    }

    public void setExpanded(boolean expanded) {
        isExpanded = expanded;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }
}
