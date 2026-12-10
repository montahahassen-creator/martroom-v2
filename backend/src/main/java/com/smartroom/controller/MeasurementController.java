package com.smartroom.controller;

import com.smartroom.entity.Measurement;
import com.smartroom.service.MeasurementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/measurements")
public class MeasurementController {
    private final MeasurementService service;

    public MeasurementController(MeasurementService service) {
        this.service = service;
    }

    public record MeasurementRequest(
            @NotNull @DecimalMin("-20.0") @DecimalMax("100.0") Double temperature,
            @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double humidity,
            @NotNull @Min(0) @Max(1023) Integer smoke,
            Boolean danger,
            Boolean doorOpen,
            Boolean alarmMuted) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Measurement receive(@Valid @RequestBody MeasurementRequest request) {
        Measurement m = new Measurement();
        boolean danger = Boolean.TRUE.equals(request.danger());
        m.setTemperature(request.temperature());
        m.setHumidity(request.humidity());
        m.setSmoke(request.smoke());
        m.setDanger(danger);
        m.setDoorOpen(request.doorOpen() != null ? request.doorOpen() : danger);
        m.setAlarmMuted(Boolean.TRUE.equals(request.alarmMuted()));
        return service.save(m);
    }

    @GetMapping
    public List<Measurement> all() {
        return service.findAll();
    }

    @GetMapping("/latest")
    public Measurement latest() {
        return service.latest();
    }
}
