package com.pradeep.fraudengine.service;

import com.pradeep.fraudengine.dto.CdrIngestRequest;
import com.pradeep.fraudengine.engine.FraudDetectionEngine;
import com.pradeep.fraudengine.model.CallDetailRecord;
import com.pradeep.fraudengine.model.DiameterResultCode;
import com.pradeep.fraudengine.model.FraudEvent;
import com.pradeep.fraudengine.repository.CdrRepository;
import com.pradeep.fraudengine.repository.FraudEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the CDR ingestion pipeline:
 * 1. Validate and parse the incoming CDR
 * 2. Classify the Diameter result code
 * 3. Persist to MySQL
 * 4. Run fraud detection rules
 * 5. If fraud detected — persist FraudEvent and trigger AI report generation
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CdrIngestionService {

    private final CdrRepository cdrRepository;
    private final FraudEventRepository fraudEventRepository;
    private final FraudDetectionEngine fraudDetectionEngine;
    private final IncidentReportService incidentReportService;

    @Transactional
    public CallDetailRecord ingest(CdrIngestRequest request) {
        // 1. Map DTO to entity
        CallDetailRecord cdr = new CallDetailRecord();
        cdr.setImsi(request.getImsi());
        cdr.setMsisdn(request.getMsisdn());
        cdr.setNodeId(request.getNodeId());
        cdr.setCallType(request.getCallType());
        cdr.setDurationSeconds(request.getDurationSeconds());
        cdr.setDiameterResultCode(request.getDiameterResultCode());
        cdr.setSessionStartTime(request.getSessionStartTime());
        cdr.setSessionEndTime(request.getSessionEndTime());

        // 2. Classify Diameter result code
        try {
            DiameterResultCode rc = DiameterResultCode.fromCode(request.getDiameterResultCode());
            cdr.setResultCodeEnum(rc);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown Diameter result code: {}", request.getDiameterResultCode());
        }

        // 3. Persist CDR
        CallDetailRecord saved = cdrRepository.save(cdr);
        log.debug("CDR ingested: id={} imsi={} node={}", saved.getId(), saved.getImsi(), saved.getNodeId());

        // 4. Run fraud detection (async to not block ingestion response)
        runFraudDetectionAsync(saved);

        return saved;
    }

    @Async
    public void runFraudDetectionAsync(CallDetailRecord cdr) {
        FraudEvent event = fraudDetectionEngine.evaluate(cdr);
        if (event != null) {
            FraudEvent saved = fraudEventRepository.save(event);
            // Generate AI incident report asynchronously
            generateIncidentReportAsync(saved);
        }
    }

    @Async
    public void generateIncidentReportAsync(FraudEvent event) {
        String report = incidentReportService.generateIncidentReport(event);
        event.setIncidentReport(report);
        event.setIncidentReportGenerated(true);
        fraudEventRepository.save(event);
    }
}
