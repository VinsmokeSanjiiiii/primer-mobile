package com.example.primer3.models;

public class OTRequest {
    private String OT_ID;
    private String OT_Date;
    private String OT_Status;
    private String OT_Time;
    private String Employee_ID_Number;
    private String Phone_Name;
    private String Position;
    private String Team;
    private String Schedule;
    private String month;
    private String year;

    public OTRequest() {
    }

    public OTRequest(String OT_ID, String OT_Date, String OT_Status, String OT_Time,
                     String employee_ID_Number, String phone_Name, String position,
                     String team, String schedule, String month, String year) {
        this.OT_ID = OT_ID;
        this.OT_Date = OT_Date;
        this.OT_Status = OT_Status;
        this.OT_Time = OT_Time;
        this.Employee_ID_Number = employee_ID_Number;
        this.Phone_Name = phone_Name;
        this.Position = position;
        this.Team = team;
        this.Schedule = schedule;
        this.month = month;
        this.year = year;
    }

    public String getOT_ID() { return OT_ID; }
    public void setOT_ID(String OT_ID) { this.OT_ID = OT_ID; }
    public String getOT_Date() { return OT_Date; }
    public void setOT_Date(String OT_Date) { this.OT_Date = OT_Date; }
    public String getOT_Status() { return OT_Status; }
    public void setOT_Status(String OT_Status) { this.OT_Status = OT_Status; }
    public String getOT_Time() { return OT_Time; }
    public void setOT_Time(String OT_Time) { this.OT_Time = OT_Time; }
    public String getEmployee_ID_Number() { return Employee_ID_Number; }
    public void setEmployee_ID_Number(String employee_ID_Number) { this.Employee_ID_Number = employee_ID_Number; }
    public String getPhone_Name() { return Phone_Name; }
    public void setPhone_Name(String phone_Name) { this.Phone_Name = phone_Name; }
    public String getPosition() { return Position; }
    public void setPosition(String position) { this.Position = position; }
    public String getTeam() { return Team; }
    public void setTeam(String team) { this.Team = team; }
    public String getSchedule() { return Schedule; }
    public void setSchedule(String schedule) { this.Schedule = schedule; }
    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }
    public String getYear() { return year; }
    public void setYear(String year) { this.year = year; }
}