package com.pradeep.fraudengine.repository;

import com.pradeep.fraudengine.model.CallDetailRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Repository
public interface CdrRepository extends JpaRepository<CallDetailRecord, Long> {

    long countByNodeIdAndSessionStartTimeAfter(String nodeId, Instant after);

    long countByImsiAndDiameterResultCodeAndSessionStartTimeAfter(
        String imsi, int resultCode, Instant after);

    @Query("SELECT COUNT(DISTINCT c.nodeId) FROM CallDetailRecord c " +
           "WHERE c.imsi = :imsi AND c.sessionStartTime > :after")
    long countDistinctNodesByImsiAndSessionStartTimeAfter(
        @Param("imsi") String imsi, @Param("after") Instant after);

    @Query(value = """
        SELECT 
            c.node_id AS nodeId,
            COUNT(*) AS totalSessions,
            SUM(CASE WHEN c.diameter_result_code = 2001 THEN 1 ELSE 0 END) AS successCount,
            SUM(CASE WHEN c.diameter_result_code != 2001 THEN 1 ELSE 0 END) AS failureCount,
            ROUND(SUM(CASE WHEN c.diameter_result_code = 2001 THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2) AS successRate
        FROM call_detail_records c
        WHERE c.session_start_time > :since
        GROUP BY c.node_id
        ORDER BY successRate ASC
        """, nativeQuery = true)
    List<Map<String, Object>> getNodeHealthSummary(@Param("since") Instant since);
}
