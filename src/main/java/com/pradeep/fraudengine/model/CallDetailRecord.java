package com.pradeep.fraudengine.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Represents a VoLTE Call Detail Record (CDR) — the fundamental unit of
 * session data ingested from network nodes.
 *
 * Each CDR captures one VoLTE session including Diameter result code
 * (used for fraud signal classification) and node identification
 * (used for per-node health aggregation).
 */
@Entity
@Table(name = "call_detail_records", indexes = {
    @Index(name = "idx_cdr_imsi", columnList = "imsi"),
    @Index(name = "idx_cdr_node_time", columnList = "nodeId, sessionStartTime"),
    @Index(name = "idx_cdr_result_code", columnList = "diameterResultCode")
})
@Data
@NoArgsConstructor
public class CallDetailRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** International Mobile Subscriber Identity */
    @Column(nullable = false, length = 15)
    private String imsi;

    /** Mobile Station International Subscriber Directory Number */
    @Column(nullable = false, length = 20)
    private String msisdn;

    /** Network node identifier (e.g. NODE-BLR-01) */
    @Column(nullable = false, length = 50)
    private String nodeId;

    /** VoLTE call type: VOLTE_MO (mobile-originated) or VOLTE_MT (mobile-terminated) */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CallType callType;

    /** Session duration in seconds */
    private int durationSeconds;

    /** Raw Diameter result code from session signalling */
    @Column(nullable = false)
    private int diameterResultCode;

    /** Classified result code enum — derived on ingestion */
    @Enumerated(EnumType.STRING)
    private DiameterResultCode resultCodeEnum;

    @Column(nullable = false)
    private Instant sessionStartTime;

    private Instant sessionEndTime;

    /** Timestamp of ingestion into this system */
    @Column(nullable = false, updatable = false)
    private Instant ingestedAt = Instant.now();

    public enum CallType {
        VOLTE_MO, VOLTE_MT, VOLTE_FORWARDED
    }
}
