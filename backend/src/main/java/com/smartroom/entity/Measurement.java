package com.smartroom.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "measurements")
public class Measurement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private double temperature;
    private double humidity;
    private int smoke;
    private boolean danger;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean doorOpen;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean alarmMuted;

    private Boolean anomaly;
    private String aiStatus;
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double v) { temperature = v; }
    public double getHumidity() { return humidity; }
    public void setHumidity(double v) { humidity = v; }
    public int getSmoke() { return smoke; }
    public void setSmoke(int v) { smoke = v; }
    public boolean isDanger() { return danger; }
    public void setDanger(boolean v) { danger = v; }
    public boolean isDoorOpen() { return doorOpen; }
    public void setDoorOpen(boolean v) { doorOpen = v; }
    public boolean isAlarmMuted() { return alarmMuted; }
    public void setAlarmMuted(boolean v) { alarmMuted = v; }
    public Boolean getAnomaly() { return anomaly; }
    public void setAnomaly(Boolean v) { anomaly = v; }
    public String getAiStatus() { return aiStatus; }
    public void setAiStatus(String v) { aiStatus = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
