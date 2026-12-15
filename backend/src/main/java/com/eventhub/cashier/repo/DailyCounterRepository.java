package com.eventhub.cashier.repo;

import com.eventhub.cashier.entity.CounterKind;
import com.eventhub.cashier.entity.DailyCounter;
import com.eventhub.cashier.entity.DailyCounterId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyCounterRepository extends JpaRepository<DailyCounter, DailyCounterId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM DailyCounter c WHERE c.kind = :kind AND c.day = :day")
    Optional<DailyCounter> findForUpdate(@Param("kind") CounterKind kind, @Param("day") LocalDate day);
}
