package com.pradeep.fraudengine.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

/**
 * Fraud event logged when one or more detection rules trigger.
 * Stored in MongoDB for flexible schema evolution and fast append.
 */
@Document(collection = "fraud_events")
@Data
@NoArgsConstructor
public class FraudEvent {

    @Id
    private String id;

    private String nodeId;
    private String imsi;

    private List<String> triggeredRules;

    private Severity severity;

    /** Human-readable summary of the fraud signal */
    private String description;

    /** AI-generated NOC incident report (populated asynchronously) */
    private String incidentReport;

    private Instant detectedAt = Instant.now();

    private boolean incidentReportGenerated = false;

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}
