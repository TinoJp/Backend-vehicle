package com.vehiclecare.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    /**
     * Public lightweight endpoint for uptime pings (e.g. cron-job.org) to reduce Render free-tier sleep.
     */
    @GetMapping("/api/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("alive");
    }
}
