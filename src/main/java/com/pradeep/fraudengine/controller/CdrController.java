package com.pradeep.fraudengine.controller;

import com.pradeep.fraudengine.dto.CdrIngestRequest;
import com.pradeep.fraudengine.model.CallDetailRecord;
import com.pradeep.fraudengine.service.CdrIngestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cdr")
@RequiredArgsConstructor
public class CdrController {

    private final CdrIngestionService ingestionService;

    /**
     * Ingest a single VoLTE CDR.
     * Fraud detection runs asynchronously post-ingestion.
     */
    @PostMapping("/ingest")
    public ResponseEntity<Map<String, Object>> ingest(@Valid @RequestBody CdrIngestRequest request) {
        CallDetailRecord saved = ingestionService.ingest(request);
        return ResponseEntity.ok(Map.of(
            "status", "ingested",
            "cdrId", saved.getId(),
            "imsi", saved.getImsi(),
            "node", saved.getNodeId(),
            "resultCode", saved.getDiameterResultCode()
        ));
    }
}
