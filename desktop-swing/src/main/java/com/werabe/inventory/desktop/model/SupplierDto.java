package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

public class SupplierDto {
    @JsonAlias({"supplierId"})
    private Long id;
    @JsonAlias({"name"})
    private String companyName;
    private String contactPerson;
    private String phone;
    private String email;
    private String address;
    private String tin;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getTin() { return tin; }
    public void setTin(String tin) { this.tin = tin; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return companyName != null ? companyName : "Supplier";
    }
}
