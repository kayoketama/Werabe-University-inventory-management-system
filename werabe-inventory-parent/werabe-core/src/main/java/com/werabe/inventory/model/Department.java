package com.werabe.inventory.model;

public class Department {
    private int departmentId;
    private String departmentName;
    private String departmentCode;
    private String facultyCollege;
    private String headOfDepartment;
    private String contact;
    private String location;

    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getDepartmentCode() { return departmentCode; }
    public void setDepartmentCode(String departmentCode) { this.departmentCode = departmentCode; }
    public String getFacultyCollege() { return facultyCollege; }
    public void setFacultyCollege(String facultyCollege) { this.facultyCollege = facultyCollege; }
    public String getHeadOfDepartment() { return headOfDepartment; }
    public void setHeadOfDepartment(String headOfDepartment) { this.headOfDepartment = headOfDepartment; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    @Override
    public String toString() { return departmentName + " (" + departmentCode + ")"; }
}
