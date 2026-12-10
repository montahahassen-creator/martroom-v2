package com.smartroom.controller;

import com.smartroom.entity.Measurement;
import com.smartroom.service.AiService;
import com.smartroom.service.AlertService;
import com.smartroom.service.MeasurementService;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final MeasurementService measurements;
    private final AlertService alerts;
    private final AiService aiService;

    public DashboardController(MeasurementService measurements, AlertService alerts, AiService aiService) {
        this.measurements = measurements;
        this.alerts = alerts;
        this.aiService = aiService;
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> summary() {
        Measurement latest = measurements.latest();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("measurementCount", measurements.count());
        body.put("unreadAlerts", alerts.unreadCount());
        body.put("danger", latest != null && latest.isDanger());
        body.put("doorOpen", latest != null && latest.isDoorOpen());
        body.put("alarmMuted", latest != null && latest.isAlarmMuted());
        body.put("aiStatus", latest != null ? latest.getAiStatus() : "UNAVAILABLE");
        return body;
    }

    @GetMapping("/ai/status")
    public Map<String, Object> aiStatus() {
        return Map.of(
                "service", "Python FastAPI",
                "url", "http://127.0.0.1:8001",
                "docs", "http://127.0.0.1:8001/docs",
                "online", aiService.isHealthy()
        );
    }
}
