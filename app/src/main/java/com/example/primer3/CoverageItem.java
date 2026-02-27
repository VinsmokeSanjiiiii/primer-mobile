package com.example.primer3;

public class CoverageItem {
    private String CoverageID;
    private String CoverageDate;
    private String CoverageTime;
    private String CoveragePosition;
    private String month;
    private String year;
    private String CoverageType;
    private String forCoverageHours;
    private String CoverageStatus;
    private String CoveredbyID;
    private String TakenBy;
    private String Days_Off;
    private String Position;
    private String Employee_ID_Number;
    private String CoveredHours;
    private String Phone_Name;
    private String Schedule;
    private String Team;
    private String requesterId;
    private String Full_Name;
    private String Reason;
    public CoverageItem() {
    }
    public String getEmployee_ID_Number() {
        return Employee_ID_Number;
    }
    public void setEmployee_ID_Number(String employeeIdNumber) {
        Employee_ID_Number = employeeIdNumber;
    }
    public String getDays_Off() {
        return Days_Off;
    }
    public void setDays_Off(String days_Off) {
        Days_Off = days_Off;
    }
    public String getPosition() {
        return Position;
    }
    public void setPosition(String position) {
        Position = position;
    }
    public String getCoverageID() {
        return CoverageID;
    }
    public void setCoverageID(String coverageID) {
        CoverageID = coverageID;
    }
    public String getCoverageDate() {
        return CoverageDate;
    }
    public void setCoverageDate(String coverageDate) {
        CoverageDate = coverageDate;
    }
    public String getMonth() {
        return month;
    }
    public void setMonth(String coverageMonth) {
        month = coverageMonth;
    }
    public String getYear() {
        return year;
    }
    public void setYear(String year) {
        this.year = year;
    }
    public String getCoverageTime() {
        return CoverageTime;
    }
    public void setCoverageTime(String coverageTime) {
        CoverageTime = coverageTime;
    }
    public String getCoverageType() {
        return CoverageType;
    }
    public void setCoverageType(String coverageType) {
        CoverageType = coverageType;
    }
    public String getCoveragePosition() {
        return CoveragePosition;
    }
    public void setCoveragePosition(String coveragePosition) {
        CoveragePosition = coveragePosition;
    }
    public String getForCoverageHours() {
        return forCoverageHours;
    }
    public void setForCoverageHours(String forCoverageHours) {
        this.forCoverageHours = forCoverageHours;
    }
    public String getCoverageStatus() {
        return CoverageStatus;
    }
    public void setCoverageStatus(String coverageStatus) {
        CoverageStatus = coverageStatus;
    }
    public String getCoveredbyID() {
        return CoveredbyID;
    }
    public void setCoveredbyID(String coveredbyID) {
        CoveredbyID = coveredbyID;
    }
    public String getTakenBy() {
        return TakenBy;
    }
    public void setTakenBy(String takenBy) {
        TakenBy = takenBy;
    }
    public long getYearAsLong() {
        try {
            return Long.parseLong(year);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    public String getCoveredHours() {
        return CoveredHours;
    }
    public void setCoveredHours(String coveredHours) {
        CoveredHours = coveredHours;
    }
    public String getPhone_Name() {
        return Phone_Name;
    }
    public void setPhone_Name(String phone_Name) {
        Phone_Name = phone_Name;
    }
    public String getSchedule() {
        return Schedule;
    }
    public void setSchedule(String schedule) {
        Schedule = schedule;
    }
    public String getTeam() {
        return Team;
    }
    public void setTeam(String team) {
        Team = team;
    }
    public String getRequesterId() {
        return requesterId;
    }
    public void setRequesterId(String requesterId) {
        this.requesterId = requesterId;
    }
    public String getRequesterName() {
        return Full_Name;
    }
    public void setRequesterName(String full_Name) {
        this.Full_Name = full_Name;
    }
    public String getReason() {
        return Reason;
    }
    public void setReason(String reason) {
        this.Reason = reason;
    }
}