package com.example.primer3.models;

public class Infraction {
    private String InfractionType;
    private String Lostminutes;
    private String Notes;
    private String InfractionDate;
    private String Employee_ID_Number;

    public Infraction() {
    }

    public Infraction(String infractionType, String lostminutes, String notes, String infractionDate, String employeeID) {
        this.InfractionType = infractionType;
        this.Lostminutes = lostminutes;
        this.Notes = notes;
        this.InfractionDate = infractionDate;
        this.Employee_ID_Number = employeeID;
    }

    public String getInfractionType() {
        return InfractionType;
    }

    public String getLostminutes() {
        return Lostminutes;
    }

    public String getNotes() {
        return Notes;
    }

    public String getInfractionDate() {
        return InfractionDate;
    }

    public String getEmployee_ID_Number() {
        return Employee_ID_Number;
    }
}