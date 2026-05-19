package com.pradeep.fraudengine.controller;

import com.pradeep.fraudengine.model.FraudEvent;
import com.pradeep.fraudengine.repository.CdrRepository;
import com.pradeep.fraudengine.repository.FraudEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fraud")
@RequiredArgsConstructor
public class FraudController {

    private final FraudEventRepository fraudEventRepository;

    /** Query fraud events for a specific node */
    @GetMapping("/query")
    public ResponseEntity<List<FraudEvent>> queryByNode(
            @RequestParam(required = false) String nodeId,
            @RequestParam(required = false) String imsi) {
        if (nodeId != null) {
            return ResponseEntity.ok(fraudEventRepository.findByNodeId(nodeId));
        }
        if (imsi != null) {
            return ResponseEntity.ok(fraudEventRepository.findByImsi(imsi));
        }
        // Return last 24h events if no filter
        return ResponseEntity.ok(
            fraudEventRepository.findByDetectedAtAfter(Instant.now().minus(24, ChronoUnit.HOURS))
        );
    }

    /** Get a specific fraud event with its AI-generated incident report */
    @GetMapping("/{id}")
    public ResponseEntity<FraudEvent> getEvent(@PathVariable String id) {
        return fraudEventRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
}
