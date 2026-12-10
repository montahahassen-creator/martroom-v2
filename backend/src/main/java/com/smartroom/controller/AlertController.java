package com.smartroom.controller;

import com.smartroom.entity.Alert;
import com.smartroom.service.AlertService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {
    private final AlertService service;
    public AlertController(AlertService service) { this.service = service; }
    @GetMapping public List<Alert> all() { return service.findAll(); }
    @PatchMapping("/{id}/read") public Alert markRead(@PathVariable Long id) { return service.markRead(id); }
}
