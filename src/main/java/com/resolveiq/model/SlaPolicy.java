package com.resolveiq.model;

import com.resolveiq.enums.Priority;

public class SlaPolicy {

    private Integer slaPolicyId;
    private Priority priority;
    private Integer resolutionHours;

    public SlaPolicy() {
    }

    public SlaPolicy(Integer slaPolicyId,
                     Priority priority,
                     Integer resolutionHours) {

        this.slaPolicyId = slaPolicyId;
        this.priority = priority;
        this.resolutionHours = resolutionHours;
    }

    public Integer getSlaPolicyId() {
        return slaPolicyId;
    }

    public void setSlaPolicyId(Integer slaPolicyId) {
        this.slaPolicyId = slaPolicyId;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Integer getResolutionHours() {
        return resolutionHours;
    }

    public void setResolutionHours(Integer resolutionHours) {
        this.resolutionHours = resolutionHours;
    }
}