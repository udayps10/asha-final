package com.aasha.web.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_sos")
public class UserSos {
    @Id
    @Column(length = 128)
    private String id;
    @Column(name = "user_uid", nullable = false, length = 128)
    private String userUid;
    @Column(nullable = false)
    private Double latitude;
    @Column(nullable = false)
    private Double longitude;
    @Column(nullable = false)
    private Double accuracy;
    @Column(columnDefinition = "TEXT")
    private String message;
    @Column(nullable = false, length = 32)
    private String status;
    @Column(name = "assigned_officer_uid", length = 128)
    private String assignedOfficerUid;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;
    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;
    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime value) { acknowledgedAt = value; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime value) { resolvedAt = value; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime value) { cancelledAt = value; }

    @PrePersist
    protected void onCreate() {
        if (status == null || status.isBlank()) status = "RECEIVED";
        if (createdAt == null) createdAt = LocalDateTime.now();
        receivedAt = LocalDateTime.now();
        updatedAt = receivedAt;
    }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserUid() { return userUid; }
    public void setUserUid(String userUid) { this.userUid = userUid; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Double getAccuracy() { return accuracy; }
    public void setAccuracy(Double accuracy) { this.accuracy = accuracy; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAssignedOfficerUid() { return assignedOfficerUid; }
    public void setAssignedOfficerUid(String assignedOfficerUid) {
        this.assignedOfficerUid = assignedOfficerUid;
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
