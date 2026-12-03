package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

public class DepartmentDto {
    @JsonAlias({"departmentId"})
    private Long id;
    @JsonAlias({"departmentName"})
    private String name;
    @JsonAlias({"departmentCode"})
    private String code;
    @JsonAlias({"facultyCollege"})
    private String faculty;
    @JsonAlias({"headOfDepartment"})
    private String head;
    private String contact;
    private String location;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }
    public String getHead() { return head; }
    public void setHead(String head) { this.head = head; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    @Override
    public String toString() {
        return code != null && !code.isBlank() ? name + " (" + code + ")" : (name != null ? name : "Department");
    }
}
