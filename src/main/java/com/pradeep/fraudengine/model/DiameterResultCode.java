package com.pradeep.fraudengine.model;

/**
 * Diameter protocol result codes per RFC 6733.
 * Used to classify VoLTE session outcomes and detect anomalous patterns.
 */
public enum DiameterResultCode {

    // 2xxx — Success
    DIAMETER_SUCCESS(2001, "Success", ResultClass.SUCCESS),

    // 3xxx — Protocol Errors
    DIAMETER_UNABLE_TO_DELIVER(3002, "Unable to Deliver", ResultClass.PROTOCOL_ERROR),

    // 4xxx — Transient Failures
    DIAMETER_AUTHENTICATION_REJECTED(4181, "Authentication Rejected", ResultClass.TRANSIENT_FAILURE),

    // 5xxx — Permanent Failures
    DIAMETER_AVP_UNSUPPORTED(5001, "AVP Unsupported", ResultClass.PERMANENT_FAILURE),
    DIAMETER_UNABLE_TO_COMPLY(5012, "Unable to Comply", ResultClass.PERMANENT_FAILURE),
    DIAMETER_USER_UNKNOWN(5030, "User Unknown", ResultClass.PERMANENT_FAILURE),
    DIAMETER_RATING_FAILED(5031, "Rating Failed", ResultClass.PERMANENT_FAILURE);

    private final int code;
    private final String description;
    private final ResultClass resultClass;

    DiameterResultCode(int code, String description, ResultClass resultClass) {
        this.code = code;
        this.description = description;
        this.resultClass = resultClass;
    }

    public int getCode() { return code; }
    public String getDescription() { return description; }
    public ResultClass getResultClass() { return resultClass; }

    public boolean isSuccess() { return resultClass == ResultClass.SUCCESS; }
    public boolean isFailure() { return resultClass != ResultClass.SUCCESS; }

    public static DiameterResultCode fromCode(int code) {
        for (DiameterResultCode rc : values()) {
            if (rc.code == code) return rc;
        }
        throw new IllegalArgumentException("Unknown Diameter result code: " + code);
    }

    public enum ResultClass {
        SUCCESS, PROTOCOL_ERROR, TRANSIENT_FAILURE, PERMANENT_FAILURE
    }
}
