package com.pradeep.fraudengine.engine;

import com.pradeep.fraudengine.model.CallDetailRecord;
import com.pradeep.fraudengine.model.FraudEvent;
import com.pradeep.fraudengine.model.FraudEvent.Severity;
import com.pradeep.fraudengine.repository.CdrRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates all fraud detection rules against a newly ingested CDR.
 *
 * Each rule is evaluated independently. If one or more rules trigger,
 * a FraudEvent is constructed with aggregated rule context and severity.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionEngine {

    private final CdrRepository cdrRepository;

    @Value("${fraud.rules.call-pumping.max-calls-per-hour:500}")
    private int callPumpingThreshold;

    @Value("${fraud.rules.auth-failure.max-failures-per-window:5}")
    private int authFailureThreshold;

    @Value("${fraud.rules.sim-cloning.concurrent-session-window-seconds:30}")
    private int simCloningWindowSeconds;

    /**
     * Evaluates all rules for the given CDR.
     * Returns a FraudEvent if any rule triggers, or empty if clean.
     */
    public FraudEvent evaluate(CallDetailRecord cdr) {
        List<String> triggeredRules = new ArrayList<>();
        StringBuilder description = new StringBuilder();

        // Rule 1: Call Pumping
        if (checkCallPumping(cdr)) {
            triggeredRules.add("CALL_PUMPING");
            description.append("Node ").append(cdr.getNodeId())
                .append(" exceeded outbound call threshold. ");
        }

        // Rule 2: SIM Cloning
        if (checkSimCloning(cdr)) {
            triggeredRules.add("SIM_CLONING");
            description.append("IMSI ").append(cdr.getImsi())
                .append(" has concurrent active sessions across multiple nodes. ");
        }

        // Rule 3: Repeated Auth Failures
        if (checkAuthFailures(cdr)) {
            triggeredRules.add("AUTH_FAILURE_BREACH");
            description.append("Diameter 4181 threshold breached for IMSI ")
                .append(cdr.getImsi()).append(". ");
        }

        if (triggeredRules.isEmpty()) {
            return null; // No fraud detected
        }

        log.warn("Fraud detected for IMSI={} Node={} Rules={}", cdr.getImsi(), cdr.getNodeId(), triggeredRules);

        FraudEvent event = new FraudEvent();
        event.setNodeId(cdr.getNodeId());
        event.setImsi(cdr.getImsi());
        event.setTriggeredRules(triggeredRules);
        event.setSeverity(deriveSeverity(triggeredRules));
        event.setDescription(description.toString().trim());
        return event;
    }

    // --- Rule Implementations ---

    private boolean checkCallPumping(CallDetailRecord cdr) {
        Instant windowStart = Instant.now().minus(1, ChronoUnit.HOURS);
        long count = cdrRepository.countByNodeIdAndSessionStartTimeAfter(cdr.getNodeId(), windowStart);
        return count > callPumpingThreshold;
    }

    private boolean checkSimCloning(CallDetailRecord cdr) {
        Instant windowStart = Instant.now().minus(simCloningWindowSeconds, ChronoUnit.SECONDS);
        long distinctNodes = cdrRepository.countDistinctNodesByImsiAndSessionStartTimeAfter(
            cdr.getImsi(), windowStart);
        return distinctNodes > 1;
    }

    private boolean checkAuthFailures(CallDetailRecord cdr) {
        // Only relevant for 4181 result codes
        if (cdr.getDiameterResultCode() != 4181) return false;

        Instant windowStart = Instant.now().minus(10, ChronoUnit.MINUTES);
        long failureCount = cdrRepository.countByImsiAndDiameterResultCodeAndSessionStartTimeAfter(
            cdr.getImsi(), 4181, windowStart);
        return failureCount >= authFailureThreshold;
    }

    private Severity deriveSeverity(List<String> triggeredRules) {
        if (triggeredRules.size() >= 3) return Severity.CRITICAL;
        if (triggeredRules.contains("SIM_CLONING")) return Severity.HIGH;
        if (triggeredRules.contains("CALL_PUMPING")) return Severity.HIGH;
        if (triggeredRules.contains("AUTH_FAILURE_BREACH")) return Severity.MEDIUM;
        return Severity.LOW;
    }
}
