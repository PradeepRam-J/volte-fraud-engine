package com.pradeep.fraudengine.service;

import com.pradeep.fraudengine.model.FraudEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

/**
 * Generates structured NOC incident reports from fraud events using Spring AI.
 *
 * The LLM is given structured context about the fraud event and asked to produce
 * a JSON incident report suitable for NOC triage — including severity assessment,
 * narrative summary, and recommended immediate actions.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IncidentReportService {

    private final ChatClient chatClient;

    public String generateIncidentReport(FraudEvent event) {
        String promptText = buildPrompt(event);
        log.debug("Generating incident report for FraudEvent id={}", event.getId());

        try {
            String response = chatClient.call(new Prompt(promptText))
                .getResult()
                .getOutput()
                .getContent();
            log.info("Incident report generated for node={}", event.getNodeId());
            return response;
        } catch (Exception e) {
            log.error("Failed to generate incident report: {}", e.getMessage());
            return fallbackReport(event);
        }
    }

    private String buildPrompt(FraudEvent event) {
        return """
            You are a telecom NOC (Network Operations Centre) analyst AI assistant.
            
            A fraud detection engine has flagged the following event on a VoLTE network node.
            Generate a structured JSON incident report for the NOC team.
            
            FRAUD EVENT:
            - Node ID: %s
            - IMSI: %s
            - Triggered Rules: %s
            - Severity: %s
            - Detection Summary: %s
            - Detected At: %s
            
            Respond ONLY with a valid JSON object in this exact structure:
            {
              "incidentId": "INC-<timestamp>",
              "severity": "<severity>",
              "node": "<nodeId>",
              "triggeredRules": [...],
              "summary": "<2-3 sentence narrative of what was detected and why it is suspicious>",
              "recommendedAction": "<concrete immediate action for the NOC engineer>",
              "generatedAt": "<ISO timestamp>"
            }
            
            Do not include any text outside the JSON object.
            """.formatted(
                event.getNodeId(),
                event.getImsi(),
                event.getTriggeredRules(),
                event.getSeverity(),
                event.getDescription(),
                event.getDetectedAt()
            );
    }

    /** Fallback report used when AI call fails — ensures NOC always gets an event */
    private String fallbackReport(FraudEvent event) {
        return """
            {
              "incidentId": "INC-FALLBACK-%d",
              "severity": "%s",
              "node": "%s",
              "triggeredRules": %s,
              "summary": "%s",
              "recommendedAction": "Manual review required. AI report generation unavailable.",
              "generatedAt": "%s"
            }
            """.formatted(
                System.currentTimeMillis(),
                event.getSeverity(),
                event.getNodeId(),
                event.getTriggeredRules(),
                event.getDescription(),
                event.getDetectedAt()
            );
    }
}
