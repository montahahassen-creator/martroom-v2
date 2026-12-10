package com.smartroom.service;

import com.smartroom.entity.Measurement;
import com.smartroom.repository.MeasurementRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class MeasurementService {
    private final MeasurementRepository measurements;
    private final AlertService alertService;
    private final AiService aiService;
    private final double temperatureThreshold;
    private final int smokeThreshold;

    private boolean previousTempDanger = false;
    private boolean previousSmokeDanger = false;
    private boolean previousDanger = false;

    public MeasurementService(
            MeasurementRepository measurements,
            AlertService alertService,
            AiService aiService,
            @Value("${smartroom.threshold.temperature:35}") double temperatureThreshold,
            @Value("${smartroom.threshold.smoke:400}") int smokeThreshold) {
        this.measurements = measurements;
        this.alertService = alertService;
        this.aiService = aiService;
        this.temperatureThreshold = temperatureThreshold;
        this.smokeThreshold = smokeThreshold;
    }

    @Transactional
    public Measurement save(Measurement m) {
        m.setAnomaly(aiService.predict(m.getTemperature(), m.getHumidity(), m.getSmoke()));
        m.setAiStatus(m.getAnomaly() == null ? "UNAVAILABLE" : (m.getAnomaly() ? "ANOMALY" : "NORMAL"));
        Measurement saved = measurements.save(m);

        boolean tempDanger = saved.getTemperature() >= temperatureThreshold;
        boolean smokeDanger = saved.getSmoke() >= smokeThreshold;
        boolean dangerNow = saved.isDanger() || tempDanger || smokeDanger;

        if (tempDanger && !previousTempDanger) {
            alertService.create("TEMPERATURE", "Température critique (>= 35°C) — Porte ouverte", "WARNING");
        }
        if (smokeDanger && !previousSmokeDanger) {
            alertService.create("SMOKE", "Gaz ou fumée détecté (MQ-2 >= 400) — Porte ouverte", "CRITICAL");
        }
        if (dangerNow && !previousDanger && !tempDanger && !smokeDanger) {
            alertService.create("DANGER", "Situation critique détectée — Porte ouverte", "CRITICAL");
        }

        previousTempDanger = tempDanger;
        previousSmokeDanger = smokeDanger;
        previousDanger = dangerNow;

        return saved;
    }

    public List<Measurement> findAll() {
        return measurements.findTop200ByOrderByCreatedAtDesc();
    }

    public Measurement latest() {
        List<Measurement> all = findAll();
        return all.isEmpty() ? null : all.get(0);
    }

    public long count() {
        return measurements.count();
    }
}
