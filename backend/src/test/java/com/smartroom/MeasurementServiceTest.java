package com.smartroom;

import com.smartroom.entity.Alert;
import com.smartroom.entity.Measurement;
import com.smartroom.repository.AlertRepository;
import com.smartroom.repository.MeasurementRepository;
import com.smartroom.service.AiService;
import com.smartroom.service.AlertService;
import com.smartroom.service.MeasurementService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeasurementServiceTest {

    @Test
    void deduplicatesAlertsAcrossConsecutiveDangerReadingsAndResetsWhenNormal() {
        List<Measurement> savedMeasurements = new ArrayList<>();
        List<Alert> savedAlerts = new ArrayList<>();

        MeasurementRepository measurementRepo = (MeasurementRepository) Proxy.newProxyInstance(
                MeasurementRepository.class.getClassLoader(),
                new Class<?>[]{MeasurementRepository.class},
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        Measurement m = (Measurement) args[0];
                        savedMeasurements.add(m);
                        return m;
                    }
                    return null;
                });

        AlertRepository alertRepo = (AlertRepository) Proxy.newProxyInstance(
                AlertRepository.class.getClassLoader(),
                new Class<?>[]{AlertRepository.class},
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        Alert a = (Alert) args[0];
                        savedAlerts.add(a);
                        return a;
                    }
                    return null;
                });

        AiService aiService = new AiService("http://127.0.0.1:8001") {
            @Override
            public Boolean predict(double temperature, double humidity, int smoke) {
                return false;
            }
        };

        AlertService alertService = new AlertService(alertRepo, 35.0, 400);
        MeasurementService service = new MeasurementService(measurementRepo, alertService, aiService, 35.0, 400);

        // T1: Normal reading -> no alert
        Measurement t1 = new Measurement();
        t1.setTemperature(24.0);
        t1.setHumidity(50.0);
        t1.setSmoke(120);
        t1.setDanger(false);
        t1.setDoorOpen(false);
        t1.setAlarmMuted(false);
        service.save(t1);
        assertEquals(0, savedAlerts.size());

        // T2: Danger detected -> 1 alert created
        Measurement t2 = new Measurement();
        t2.setTemperature(36.5);
        t2.setHumidity(48.0);
        t2.setSmoke(200);
        t2.setDanger(true);
        t2.setDoorOpen(true);
        t2.setAlarmMuted(false);
        Measurement savedT2 = service.save(t2);
        assertTrue(savedT2.isDoorOpen());
        assertFalse(savedT2.isAlarmMuted());
        assertEquals(1, savedAlerts.size());

        // T3: Danger continues (muted) -> no duplicate TEMPERATURE alert
        Measurement t3 = new Measurement();
        t3.setTemperature(36.2);
        t3.setHumidity(48.0);
        t3.setSmoke(210);
        t3.setDanger(true);
        t3.setDoorOpen(true);
        t3.setAlarmMuted(true);
        Measurement savedT3 = service.save(t3);
        assertTrue(savedT3.isDoorOpen());
        assertTrue(savedT3.isAlarmMuted());
        assertEquals(1, savedAlerts.size());

        // T4: Return to normal -> resets state, then new danger triggers a new alert
        Measurement t4 = new Measurement();
        t4.setTemperature(23.0);
        t4.setHumidity(50.0);
        t4.setSmoke(110);
        t4.setDanger(false);
        t4.setDoorOpen(false);
        t4.setAlarmMuted(false);
        service.save(t4);

        Measurement nextDanger = new Measurement();
        nextDanger.setTemperature(25.0);
        nextDanger.setHumidity(50.0);
        nextDanger.setSmoke(450);
        nextDanger.setDanger(true);
        nextDanger.setDoorOpen(true);
        nextDanger.setAlarmMuted(false);
        service.save(nextDanger);
        assertEquals(2, savedAlerts.size());
        assertEquals("SMOKE", savedAlerts.get(1).getType());
    }
}
