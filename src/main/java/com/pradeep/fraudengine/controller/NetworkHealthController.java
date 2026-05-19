package com.pradeep.fraudengine.controller;

import com.pradeep.fraudengine.repository.CdrRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/network")
@RequiredArgsConstructor
public class NetworkHealthController {

    private final CdrRepository cdrRepository;

    /**
     * Returns per-node session success/failure ratio for the last hour.
     * Used to identify degraded nodes before fraud rules trigger.
     */
    @GetMapping("/health")
    public ResponseEntity<List<Map<String, Object>>> getNetworkHealth() {
        Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
        List<Map<String, Object>> health = cdrRepository.getNodeHealthSummary(since);
        return ResponseEntity.ok(health);
    }
}
