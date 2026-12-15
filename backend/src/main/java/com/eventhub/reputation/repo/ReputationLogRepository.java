package com.eventhub.reputation.repo;

import com.eventhub.reputation.entity.ReputationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface ReputationLogRepository extends JpaRepository<ReputationLog, Long> {

    @Query("""
            SELECT COUNT(r) FROM ReputationLog r
            WHERE r.userId = :userId AND r.pointChange < 0 AND r.createdAt >= :since
              AND r.reason LIKE 'NOSHOW%'
            """)
    long countNoShowPenaltiesSince(@Param("userId") Long userId, @Param("since") Instant since);
}
