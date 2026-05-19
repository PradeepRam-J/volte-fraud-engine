package com.pradeep.fraudengine.repository;

import com.pradeep.fraudengine.model.FraudEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface FraudEventRepository extends MongoRepository<FraudEvent, String> {
    List<FraudEvent> findByNodeId(String nodeId);
    List<FraudEvent> findByImsi(String imsi);
    List<FraudEvent> findByDetectedAtAfter(Instant after);
}
