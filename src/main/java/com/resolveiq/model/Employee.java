package com.resolveiq.model;

import java.time.LocalDateTime;

public class Employee {

    private Integer employeeId;
    private String name;
    private String email;
    private String department;
    private LocalDateTime createdAt;

    public Employee() {
    }

    public Employee(Integer employeeId,
                    String name,
                    String email,
                    String department,
                    LocalDateTime createdAt) {

        this.employeeId = employeeId;
        this.name = name;
        this.email = email;
        this.department = department;
        this.createdAt = createdAt;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}