package com.eventhub.cashier.repo;

import com.eventhub.cashier.entity.DailyCounter;
import com.eventhub.cashier.entity.DailyCounterId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface DailyCounterRepository extends JpaRepository<DailyCounter, DailyCounterId> {

    /**
     * Tăng bộ đếm trong một câu lệnh, tự tạo dòng cho phiếu đầu tiên của ngày. Dòng được giữ khóa đến khi
     * transaction kết thúc nên {@link #currentValue} đọc ngay sau đó luôn là số của chính giao dịch này.
     */
    @Modifying
    @Query(value = """
            INSERT INTO daily_counters (kind, day, `last_value`, created_at, updated_at)
            VALUES (:kind, :day, 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
            ON DUPLICATE KEY UPDATE `last_value` = `last_value` + 1, updated_at = UTC_TIMESTAMP(3)
            """, nativeQuery = true)
    void increment(@Param("kind") String kind, @Param("day") LocalDate day);

    @Query(value = "SELECT `last_value` FROM daily_counters WHERE kind = :kind AND day = :day FOR UPDATE",
            nativeQuery = true)
    int currentValue(@Param("kind") String kind, @Param("day") LocalDate day);
}
