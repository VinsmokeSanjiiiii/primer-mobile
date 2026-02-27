package com.example.primer3.models;

public class CoverageItem {
    private String coverageID;
    private String Employee_ID_Number;
    private String Phone_Name;
    private String CoverageDate;
    private String forCoverageHours;
    private String Reason;
    private String Status;
    private String Schedule;
    private String type;

    public CoverageItem() {
    }

    public CoverageItem(String coverageID, String employee_ID_Number, String phone_Name, String coverageDate, String forCoverageHours, String reason, String status, String schedule, String type) {
        this.coverageID = coverageID;
        this.Employee_ID_Number = employee_ID_Number;
        this.Phone_Name = phone_Name;
        this.CoverageDate = coverageDate;
        this.forCoverageHours = forCoverageHours;
        this.Reason = reason;
        this.Status = status;
        this.Schedule = schedule;
        this.type = type;
    }

    public String getCoverageID() { return coverageID; }
    public String getEmployee_ID_Number() { return Employee_ID_Number; }
    public String getPhone_Name() { return Phone_Name; }
    public String getCoverageDate() { return CoverageDate; }
    public String getForCoverageHours() { return forCoverageHours; }
    public String getReason() { return Reason; }
    public String getStatus() { return Status; }
    public String getSchedule() { return Schedule; }
    public String getType() { return type; }
}