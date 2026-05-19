# VoLTE Fraud Detection Engine

A Spring Boot 3 application that ingests **VoLTE Call Detail Records (CDRs)**, processes **Diameter protocol signalling data**, and applies multi-rule fraud detection logic to identify anomalous patterns across telecom network nodes. Flagged fraud events trigger **AI-generated NOC incident reports** via Spring AI (LLM integration).

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                        REST API Layer                               │
│   /api/cdr/ingest   /api/fraud/query   /api/network/health          │
└──────────────┬──────────────────────────────────────────────────────┘
               │
┌──────────────▼──────────────────────────────────────────────────────┐
│                    CDR Ingestion Service                            │
│   - VoLTE session record parsing                                    │
│   - Diameter result code classification (2001/3002/4181/5xxx)       │
│   - Per-node session aggregation                                    │
└──────────────┬──────────────────────────────────────────────────────┘
               │
┌──────────────▼──────────────────────────────────────────────────────┐
│                   Fraud Detection Engine                            │
│   Rule 1: Call Pumping Detection   (high outbound volume / node)    │
│   Rule 2: SIM Cloning Signal       (concurrent sessions, same IMSI) │
│   Rule 3: Repeated Auth Failures   (Diameter 4181 threshold breach) │
│   Rule 4: Session Anomaly          (abnormal duration + result mix) │
└──────────────┬──────────────────────────────────────────────────────┘
               │
┌──────────────▼──────────────────────────────────────────────────────┐
│              Spring AI — Incident Report Generator                  │
│   - Formats flagged fraud events as structured prompt context       │
│   - Calls LLM API (OpenAI / Anthropic Claude)                       │
│   - Returns structured NOC incident report (JSON + narrative)       │
└─────────────────────────────────────────────────────────────────────┘
```

---

## Key Features

| Feature | Detail |
|---|---|
| **CDR Ingestion** | REST API accepting VoLTE session records with Diameter result codes |
| **Diameter Awareness** | Classifies result codes: `2001` (Success), `3002` (Unable to Deliver), `4181` (Authentication Failure), `5xxx` (Permanent Failures) |
| **Fraud Rules Engine** | 4 configurable detection rules — thresholds externalised in `application.yml` |
| **GenAI Integration** | Spring AI integration to auto-generate NOC incident reports from fraud signals |
| **Network Health API** | Per-node aggregation of session success/failure ratios |
| **Persistence** | MySQL for CDR storage, MongoDB for fraud event logs |
| **Containerised** | Docker + Docker Compose for local dev |
| **CI** | GitHub Actions pipeline — build, test, lint |

---

## Diameter Result Codes Handled

```
2001  → DIAMETER_SUCCESS            — Normal successful session
3002  → DIAMETER_UNABLE_TO_DELIVER  — Routing/delivery failure
4181  → DIAMETER_AUTHENTICATION_REJECTED — Auth failure (SIM cloning signal)
5001  → DIAMETER_AVP_UNSUPPORTED    — Protocol-level anomaly
5012  → DIAMETER_UNABLE_TO_COMPLY   — Node compliance failure
```

---

## Fraud Detection Rules

### Rule 1 — Call Pumping Detection
Flags a network node when outbound call volume exceeds a configurable threshold within a rolling time window.  
*Threshold: `fraud.rules.call-pumping.max-calls-per-hour` (default: 500)*

### Rule 2 — SIM Cloning Signal
Detects concurrent active sessions for the same IMSI across geographically distinct nodes — a strong indicator of SIM cloning.  
*Window: `fraud.rules.sim-cloning.concurrent-session-window-seconds` (default: 30)*

### Rule 3 — Repeated Authentication Failures
Triggers when Diameter `4181` result codes breach a threshold for the same IMSI within a time window — indicating brute-force or replay attacks.  
*Threshold: `fraud.rules.auth-failure.max-failures-per-window` (default: 5)*

### Rule 4 — Session Anomaly
Flags sessions with statistically abnormal duration combined with a mixed result code profile — surface-level indicator of traffic manipulation.

---

## Tech Stack

- **Java 17** + **Spring Boot 3.2**
- **Spring Data JPA** (MySQL) + **Spring Data MongoDB**
- **Spring AI** (`spring-ai-openai-spring-boot-starter`)
- **Docker** + **Docker Compose**
- **GitHub Actions** CI
- **Maven**

---

## Getting Started

### Prerequisites
- Java 17+
- Docker & Docker Compose
- OpenAI API key (or Anthropic Claude API key) — for incident report generation

### Run locally

```bash
git clone https://github.com/pradeepramj/volte-fraud-engine.git
cd volte-fraud-engine

# Start MySQL + MongoDB via Docker
docker-compose up -d

# Configure API key
export SPRING_AI_OPENAI_API_KEY=your_key_here

# Build and run
./mvnw spring-boot:run
```

### Ingest a sample CDR

```bash
curl -X POST http://localhost:8080/api/cdr/ingest \
  -H "Content-Type: application/json" \
  -d '{
    "imsi": "404101234567890",
    "msisdn": "+919876543210",
    "nodeId": "NODE-BLR-01",
    "callType": "VOLTE_MO",
    "durationSeconds": 45,
    "diameterResultCode": 2001,
    "sessionStartTime": "2025-01-15T10:30:00Z",
    "sessionEndTime": "2025-01-15T10:30:45Z"
  }'
```

### Query fraud events

```bash
curl http://localhost:8080/api/fraud/query?nodeId=NODE-BLR-01

curl http://localhost:8080/api/network/health
```

---

## Project Structure

```
src/main/java/com/pradeep/fraudengine/
├── controller/
│   ├── CdrController.java          # CDR ingestion endpoint
│   ├── FraudController.java        # Fraud query endpoints
│   └── NetworkHealthController.java
├── engine/
│   ├── FraudDetectionEngine.java   # Rule orchestrator
│   ├── rules/
│   │   ├── CallPumpingRule.java
│   │   ├── SimCloningRule.java
│   │   ├── AuthFailureRule.java
│   │   └── SessionAnomalyRule.java
├── service/
│   ├── CdrIngestionService.java
│   ├── FraudEventService.java
│   └── IncidentReportService.java  # Spring AI integration
├── model/
│   ├── CallDetailRecord.java       # MySQL entity
│   ├── FraudEvent.java             # MongoDB document
│   └── DiameterResultCode.java     # Enum with descriptions
├── repository/
│   ├── CdrRepository.java
│   └── FraudEventRepository.java
├── dto/
│   ├── CdrIngestRequest.java
│   ├── FraudEventResponse.java
│   └── IncidentReportResponse.java
└── config/
    ├── SpringAiConfig.java
    └── FraudRulesConfig.java
```

---

## Sample Incident Report (AI-generated)

```json
{
  "incidentId": "INC-2025-001847",
  "severity": "HIGH",
  "node": "NODE-BLR-01",
  "triggeredRules": ["CALL_PUMPING", "AUTH_FAILURE"],
  "summary": "Node NODE-BLR-01 recorded 847 outbound VoLTE calls in a 60-minute window (threshold: 500), accompanied by 12 Diameter 4181 authentication rejections for IMSI 404101234567890. Pattern is consistent with call pumping combined with SIM probing activity.",
  "recommendedAction": "Isolate node from outbound routing. Escalate IMSI to fraud team for blacklisting. Review peer node traffic for lateral spread.",
  "generatedAt": "2025-01-15T11:45:00Z"
}
```

---

## Roadmap

- [ ] Real-time streaming ingestion via Kafka
- [ ] gRPC endpoint for node-to-node CDR push
- [ ] SS7 MAP anomaly rules (Location Update flooding)
- [ ] Grafana dashboard for fraud event visualisation
- [ ] Rule weight tuning via feedback loop

---

## Why This Project

Mobileum's **Active Intelligence** platform serves 900+ telecom operators for roaming fraud and signalling security. This engine is a ground-up simulation of the core analytical pipeline — CDR ingestion → rule-based fraud detection → AI-assisted incident triage — built to develop hands-on familiarity with the domain before working on it at scale.

---

## License

MIT
