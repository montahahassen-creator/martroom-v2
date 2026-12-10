package com.smartroom.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
public class Alert {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String type;
    private String message;
    private String severity;
    private boolean readStatus = false;
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getType() { return type; }
    public void setType(String v) { type = v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { message = v; }
    public String getSeverity() { return severity; }
    public void setSeverity(String v) { severity = v; }
    public boolean isReadStatus() { return readStatus; }
    public void setReadStatus(boolean v) { readStatus = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
