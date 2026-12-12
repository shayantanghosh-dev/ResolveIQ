package com.resolveiq.model;

import com.resolveiq.enums.TicketStatus;
import java.time.LocalDateTime;

public class TicketHistory {

    private Long historyId;
    private Long changedByUserId;
    public Long getChangedByUserId(){return changedByUserId;}
    public void setChangedByUserId(Long id){changedByUserId=id;}
    private Long ticketId;

    private TicketStatus oldStatus;
    private TicketStatus newStatus;

    private LocalDateTime changedAt;
    private String remarks;

    public TicketHistory() {
    }

    public Long getHistoryId() {
        return historyId;
    }

    public void setHistoryId(Long historyId) {
        this.historyId = historyId;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public void setTicketId(Long ticketId) {
        this.ticketId = ticketId;
    }

    public TicketStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(TicketStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public TicketStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(TicketStatus newStatus) {
        this.newStatus = newStatus;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}