package com.resolveiq.model;

import java.time.LocalDateTime;

public class Technician {

    private Integer technicianId;
    private String name;
    private String email;
    private String specialization;
    private Boolean isActive;
    private LocalDateTime createdAt;

    public Technician() {
    }

    public Technician(Integer technicianId,
                      String name,
                      String email,
                      String specialization,
                      Boolean isActive,
                      LocalDateTime createdAt) {

        this.technicianId = technicianId;
        this.name = name;
        this.email = email;
        this.specialization = specialization;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    public Integer getTechnicianId() {
        return technicianId;
    }

    public void setTechnicianId(Integer technicianId) {
        this.technicianId = technicianId;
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

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}