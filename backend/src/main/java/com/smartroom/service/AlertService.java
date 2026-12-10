package com.smartroom.service;

import com.smartroom.entity.Alert;
import com.smartroom.entity.Measurement;
import com.smartroom.repository.AlertRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AlertService {
    private final AlertRepository repository;
    private final double temperatureThreshold;
    private final int smokeThreshold;

    public AlertService(
            AlertRepository repository,
            @Value("${smartroom.threshold.temperature:20.0}") double temperatureThreshold,
            @Value("${smartroom.threshold.smoke:150}") int smokeThreshold) {
        this.repository = repository;
        this.temperatureThreshold = temperatureThreshold;
        this.smokeThreshold = smokeThreshold;
    }

    public List<Alert> findAll() {
        return repository.findTop100ByOrderByCreatedAtDesc();
    }

    public Alert create(String type, String message, String severity) {
        Alert alert = new Alert();
        alert.setType(type);
        alert.setMessage(message);
        alert.setSeverity(severity);
        return repository.save(alert);
    }

    public void checkMeasurement(Measurement m) {
        if (m.getTemperature() >= temperatureThreshold) {
            create("TEMPERATURE", "Température critique (>= 35°C) — Porte ouverte", "WARNING");
        }
        if (m.getSmoke() >= smokeThreshold) {
            create("SMOKE", "Gaz ou fumée détecté (MQ-2 >= 400) — Porte ouverte", "CRITICAL");
        }
    }

    public Alert markRead(Long id) {
        Alert alert = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Alerte introuvable"));
        alert.setReadStatus(true);
        return repository.save(alert);
    }

    public long unreadCount() {
        return repository.findTop100ByOrderByCreatedAtDesc().stream()
                .filter(a -> !a.isReadStatus())
                .count();
    }
}
