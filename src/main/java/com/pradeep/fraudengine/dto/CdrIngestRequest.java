package com.pradeep.fraudengine.dto;

import com.pradeep.fraudengine.model.CallDetailRecord.CallType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class CdrIngestRequest {

    @NotBlank(message = "IMSI is required")
    private String imsi;

    @NotBlank(message = "MSISDN is required")
    private String msisdn;

    @NotBlank(message = "Node ID is required")
    private String nodeId;

    @NotNull(message = "Call type is required")
    private CallType callType;

    private int durationSeconds;

    @NotNull(message = "Diameter result code is required")
    private Integer diameterResultCode;

    @NotNull(message = "Session start time is required")
    private Instant sessionStartTime;

    private Instant sessionEndTime;
}
